import { Router } from "express";
import { ImportSource, MembershipRole, Prisma, MovementStatus } from "@prisma/client";
import { z } from "zod";
import { prisma } from "../db.js";
import { requireAuth, requireRole } from "../auth/middleware.js";

const router = Router();
const movementSchema = z.object({
  bookingDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  description: z.string().trim().min(1).max(255),
  counterparty: z.string().trim().max(191).optional(),
  reference: z.string().trim().max(191).optional(),
  amount: z.number().finite().max(999999999999999),
  currency: z.string().trim().regex(/^[A-Za-z]{3}$/).default("CLP"),
  category: z.string().trim().max(80).optional(),
});
const importSchema = z.object({
  source: z.nativeEnum(ImportSource),
  fileName: z.string().trim().min(1).max(255),
  bankAccount: z.object({
    bankName: z.string().trim().min(1).max(120),
    displayName: z.string().trim().min(1).max(160),
  }).optional(),
  rows: z.array(movementSchema).min(1).max(500),
}).superRefine((input, context) => {
  if (input.source === ImportSource.BANK_STATEMENT && !input.bankAccount) {
    context.addIssue({ code: "custom", path: ["bankAccount"], message: "Indica la cuenta bancaria de la cartola." });
  }
  input.rows.forEach((row, index) => {
    const date = new Date(`${row.bookingDate}T00:00:00.000Z`);
    if (!Number.isFinite(date.getTime()) || date.toISOString().slice(0, 10) !== row.bookingDate) {
      context.addIssue({ code: "custom", path: ["rows", index, "bookingDate"], message: "La fecha no es válida." });
    }
  });
});
const createMatchSchema = z.object({
  bankMovementId: z.uuid(),
  accountingMovementId: z.uuid(),
  note: z.string().trim().max(500).optional(),
});

router.get("/", requireAuth, async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const organizationId = request.auth.organizationId;
  const [bankMovements, accountingMovements, matches] = await Promise.all([
    prisma.bankMovement.findMany({
      where: { organizationId },
      orderBy: [{ bookingDate: "desc" }, { createdAt: "desc" }],
      take: 500,
    }),
    prisma.accountingMovement.findMany({
      where: { organizationId },
      orderBy: [{ bookingDate: "desc" }, { createdAt: "desc" }],
      take: 500,
    }),
    prisma.reconciliationMatch.findMany({
      where: { organizationId },
      orderBy: { createdAt: "desc" },
      take: 500,
      select: {
        id: true,
        bankMovementId: true,
        accountingMovementId: true,
        status: true,
        note: true,
        createdAt: true,
        approvedAt: true,
      },
    }),
  ]);
  response.json({ bankMovements, accountingMovements, matches });
});

router.post("/imports", requireAuth, requireRole(MembershipRole.ANALYST), async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const input = importSchema.safeParse(request.body);
  if (!input.success) {
    response.status(400).json({
      error: { code: "INVALID_IMPORT", message: "Revisa las columnas, fechas y montos del CSV." },
      issues: input.error.issues.map(({ path, message }) => ({ path, message })),
    });
    return;
  }

  const { organizationId, userId } = request.auth;
  const fileName = input.data.fileName.split(/[\\/]/).pop() || "importacion.csv";
  const result = await prisma.$transaction(async (transaction) => {
    let bankAccountId: string | null = null;
    if (input.data.source === ImportSource.BANK_STATEMENT && input.data.bankAccount) {
      const bankAccount = await transaction.bankAccount.findFirst({
        where: {
          organizationId,
          bankName: input.data.bankAccount.bankName,
          displayName: input.data.bankAccount.displayName,
          isActive: true,
        },
        select: { id: true },
      });
      bankAccountId = bankAccount?.id ?? (await transaction.bankAccount.create({
        data: {
          organizationId,
          bankName: input.data.bankAccount.bankName,
          displayName: input.data.bankAccount.displayName,
        },
        select: { id: true },
      })).id;
    }

    const batch = await transaction.importBatch.create({
      data: {
        organizationId,
        bankAccountId,
        uploadedById: userId,
        fileName,
        format: "CSV",
        source: input.data.source,
        status: "PROCESSING",
      },
    });
    if (input.data.source === ImportSource.BANK_STATEMENT && bankAccountId) {
      await transaction.bankMovement.createMany({
        data: input.data.rows.map((row) => ({
          organizationId,
          bankAccountId: bankAccountId!,
          importBatchId: batch.id,
          bookingDate: new Date(`${row.bookingDate}T00:00:00.000Z`),
          description: row.description,
          counterparty: row.counterparty || null,
          reference: row.reference || null,
          amount: row.amount,
          currency: row.currency.toUpperCase(),
          category: row.category || null,
        })),
      });
    } else {
      await transaction.accountingMovement.createMany({
        data: input.data.rows.map((row) => ({
          organizationId,
          importBatchId: batch.id,
          bookingDate: new Date(`${row.bookingDate}T00:00:00.000Z`),
          description: row.description,
          counterparty: row.counterparty || null,
          reference: row.reference || null,
          amount: row.amount,
          currency: row.currency.toUpperCase(),
          category: row.category || null,
        })),
      });
    }
    await transaction.importBatch.update({
      where: { id: batch.id },
      data: { status: "COMPLETED", rowsImported: input.data.rows.length, completedAt: new Date() },
    });
    return { importBatchId: batch.id, imported: input.data.rows.length };
  });

  response.status(201).json(result);
});

router.post("/matches", requireAuth, requireRole(MembershipRole.ANALYST), async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const input = createMatchSchema.safeParse(request.body);
  if (!input.success) {
    response.status(400).json({ error: { code: "INVALID_MATCH", message: "Selecciona un movimiento de cada fuente." } });
    return;
  }
  const organizationId = request.auth.organizationId;
  const [bankMovement, accountingMovement] = await Promise.all([
    prisma.bankMovement.findFirst({ where: { id: input.data.bankMovementId, organizationId }, select: { id: true } }),
    prisma.accountingMovement.findFirst({ where: { id: input.data.accountingMovementId, organizationId }, select: { id: true } }),
  ]);
  if (!bankMovement || !accountingMovement) {
    response.status(404).json({ error: { code: "MOVEMENT_NOT_FOUND", message: "Uno de los movimientos no pertenece a esta empresa." } });
    return;
  }

  try {
    const match = await prisma.reconciliationMatch.create({
      data: {
        organizationId,
        bankMovementId: bankMovement.id,
        accountingMovementId: accountingMovement.id,
        proposedById: request.auth.userId,
        note: input.data.note || null,
      },
      select: {
        id: true,
        bankMovementId: true,
        accountingMovementId: true,
        status: true,
        note: true,
        createdAt: true,
        approvedAt: true,
      },
    });
    response.status(201).json({ match });
  } catch (error) {
    if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2002") {
      response.status(409).json({ error: { code: "MOVEMENT_ALREADY_LINKED", message: "Uno de los movimientos ya tiene una propuesta de conciliación." } });
      return;
    }
    throw error;
  }
});

router.patch("/matches/:matchId/approve", requireAuth, requireRole(MembershipRole.ADMIN), async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const matchId = z.uuid().safeParse(request.params.matchId);
  if (!matchId.success) {
    response.status(400).json({ error: { code: "INVALID_MATCH", message: "La propuesta no es válida." } });
    return;
  }
  const match = await prisma.reconciliationMatch.findFirst({
    where: { id: matchId.data, organizationId: request.auth.organizationId },
    include: { bankMovement: { select: { status: true } } },
  });
  if (!match) {
    response.status(404).json({ error: { code: "MATCH_NOT_FOUND", message: "No se encontró la propuesta." } });
    return;
  }
  if (match.status !== "PENDING_APPROVAL") {
    response.status(409).json({ error: { code: "MATCH_ALREADY_REVIEWED", message: "La propuesta ya fue revisada." } });
    return;
  }

  const approvedAt = new Date();
  const updated = await prisma.$transaction(async (transaction) => {
    const result = await transaction.reconciliationMatch.updateMany({
      where: { id: match.id, organizationId: request.auth!.organizationId, status: "PENDING_APPROVAL" },
      data: { status: "APPROVED", approvedById: request.auth!.userId, approvedAt },
    });
    if (result.count !== 1) return false;

    await transaction.bankMovement.update({
      where: { id: match.bankMovementId },
      data: { status: MovementStatus.RECONCILED, reconciledAt: approvedAt },
    });
    await transaction.accountingMovement.update({
      where: { id: match.accountingMovementId },
      data: { status: MovementStatus.RECONCILED },
    });
    await transaction.reconciliationEvent.create({
      data: {
        organizationId: request.auth!.organizationId,
        bankMovementId: match.bankMovementId,
        actorUserId: request.auth!.userId,
        previousStatus: match.bankMovement.status,
        status: MovementStatus.RECONCILED,
        note: match.note || "Propuesta de conciliación aprobada.",
      },
    });
    return true;
  });
  if (!updated) {
    response.status(409).json({ error: { code: "MATCH_ALREADY_REVIEWED", message: "La propuesta ya fue revisada." } });
    return;
  }
  response.json({ id: match.id, status: "APPROVED", approvedAt });
});

export default router;

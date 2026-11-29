import { Router } from "express";
import { MembershipRole } from "@prisma/client";
import bcrypt from "bcryptjs";
import { z } from "zod";
import { prisma } from "../db.js";
import { requireAuth, requireRole } from "./middleware.js";

const router = Router();
const createMemberSchema = z.object({
  email: z.email().max(191).transform((email) => email.trim().toLowerCase()),
  name: z.string().trim().min(1).max(120),
  role: z.enum(["ADMIN", "ANALYST", "VIEWER"]),
  password: z.string().min(12).max(72).optional(),
});
const updateRoleSchema = z.object({ role: z.enum(["ADMIN", "ANALYST", "VIEWER"]) });

router.get("/", requireAuth, requireRole(MembershipRole.ADMIN), async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const members = await prisma.membership.findMany({
    where: { organizationId: request.auth.organizationId },
    include: { user: { select: { id: true, email: true, name: true, isActive: true, createdAt: true } } },
    orderBy: { createdAt: "asc" },
  });
  response.json({ members: members.map(({ role, createdAt, user }) => ({ ...user, role, createdAt })) });
});

router.post("/", requireAuth, requireRole(MembershipRole.ADMIN), async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const input = createMemberSchema.safeParse(request.body);
  if (!input.success) {
    response.status(400).json({ error: { code: "INVALID_INPUT", message: "Revisa los datos del usuario y su rol." } });
    return;
  }

  const existingUser = await prisma.user.findUnique({ where: { email: input.data.email } });
  if (existingUser) {
    if (input.data.password) {
      response.status(400).json({ error: { code: "PASSWORD_NOT_ALLOWED", message: "No se puede cambiar la contraseña de una cuenta existente desde esta operación." } });
      return;
    }
    const existingMembership = await prisma.membership.findUnique({
      where: { organizationId_userId: { organizationId: request.auth.organizationId, userId: existingUser.id } },
    });
    if (existingMembership) {
      response.status(409).json({ error: { code: "MEMBERSHIP_EXISTS", message: "Este usuario ya pertenece a la empresa." } });
      return;
    }
    const membership = await prisma.membership.create({
      data: { organizationId: request.auth.organizationId, userId: existingUser.id, role: input.data.role },
    });
    response.status(201).json({ member: { id: existingUser.id, email: existingUser.email, name: existingUser.name, role: membership.role } });
    return;
  }

  if (!input.data.password) {
    response.status(400).json({ error: { code: "PASSWORD_REQUIRED", message: "Define una contraseña temporal de al menos 12 caracteres." } });
    return;
  }

  const passwordHash = await bcrypt.hash(input.data.password, 12);
  const member = await prisma.$transaction(async (transaction) => {
    const user = await transaction.user.create({
      data: { email: input.data.email, name: input.data.name, passwordHash },
    });
    const membership = await transaction.membership.create({
      data: { organizationId: request.auth!.organizationId, userId: user.id, role: input.data.role },
    });
    return { id: user.id, email: user.email, name: user.name, role: membership.role };
  });
  response.status(201).json({ member });
});

router.patch("/:userId/role", requireAuth, requireRole(MembershipRole.ADMIN), async (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  const userId = z.string().uuid().safeParse(request.params.userId);
  const input = updateRoleSchema.safeParse(request.body);
  if (!userId.success || !input.success) {
    response.status(400).json({ error: { code: "INVALID_INPUT", message: "Revisa el usuario y el rol solicitado." } });
    return;
  }

  const membership = await prisma.membership.findUnique({
    where: { organizationId_userId: { organizationId: request.auth.organizationId, userId: userId.data } },
  });
  if (!membership) {
    response.status(404).json({ error: { code: "MEMBER_NOT_FOUND", message: "El usuario no pertenece a esta empresa." } });
    return;
  }

  if (membership.role === MembershipRole.ADMIN && input.data.role !== MembershipRole.ADMIN) {
    const admins = await prisma.membership.count({
      where: { organizationId: request.auth.organizationId, role: MembershipRole.ADMIN },
    });
    if (admins <= 1) {
      response.status(409).json({ error: { code: "LAST_ADMIN", message: "La empresa debe conservar al menos una persona administradora." } });
      return;
    }
  }

  const updated = await prisma.membership.update({
    where: { organizationId_userId: { organizationId: request.auth.organizationId, userId: userId.data } },
    data: { role: input.data.role },
  });
  response.json({ userId: updated.userId, organizationId: updated.organizationId, role: updated.role });
});

export default router;

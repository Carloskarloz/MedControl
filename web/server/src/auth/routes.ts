import { Router } from "express";
import { MembershipRole } from "@prisma/client";
import bcrypt from "bcryptjs";
import { rateLimit } from "express-rate-limit";
import { z } from "zod";
import { env } from "../config.js";
import { prisma } from "../db.js";
import { requireAuth } from "./middleware.js";
import {
  clearSessionCookies,
  createRefreshToken,
  hashRefreshToken,
  setSessionCookies,
  signAccessToken,
  REFRESH_COOKIE,
} from "./tokens.js";

const router = Router();
const loginLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 10,
  standardHeaders: "draft-8",
  legacyHeaders: false,
});
const loginSchema = z.object({
  email: z.email().max(191).transform((email) => email.trim().toLowerCase()),
  password: z.string().min(1).max(128),
  organizationId: z.string().uuid().optional(),
});

function publicSession(user: { id: string; email: string; name: string }, membership: {
  organizationId: string;
  role: MembershipRole;
  organization: { id: string; name: string };
}) {
  return {
    id: user.id,
    email: user.email,
    name: user.name,
    organizationId: membership.organizationId,
    organizationName: membership.organization.name,
    role: membership.role,
  };
}

async function persistRefreshToken(userId: string, organizationId: string, token: string) {
  await prisma.refreshToken.create({
    data: {
      userId,
      organizationId,
      tokenHash: hashRefreshToken(token),
      expiresAt: new Date(Date.now() + env.REFRESH_TOKEN_TTL_DAYS * 24 * 60 * 60 * 1000),
    },
  });
}

router.post("/login", loginLimiter, async (request, response) => {
  const input = loginSchema.safeParse(request.body);
  if (!input.success) {
    response.status(400).json({ error: { code: "INVALID_INPUT", message: "Revisa el correo y la contraseña." } });
    return;
  }

  const user = await prisma.user.findUnique({
    where: { email: input.data.email },
    include: { memberships: { include: { organization: true } } },
  });
  const passwordMatches = user ? await bcrypt.compare(input.data.password, user.passwordHash) : false;
  if (!user?.isActive || !passwordMatches || user.memberships.length === 0) {
    response.status(401).json({ error: { code: "INVALID_CREDENTIALS", message: "Correo o contraseña incorrectos." } });
    return;
  }

  if (user.memberships.length > 1 && !input.data.organizationId) {
    response.status(409).json({
      error: { code: "ORGANIZATION_REQUIRED", message: "Selecciona la empresa para continuar." },
      organizations: user.memberships.map(({ organization }) => ({ id: organization.id, name: organization.name })),
    });
    return;
  }

  const membership = input.data.organizationId
    ? user.memberships.find((item) => item.organizationId === input.data.organizationId)
    : user.memberships[0];
  if (!membership) {
    response.status(403).json({ error: { code: "ORGANIZATION_FORBIDDEN", message: "No tienes acceso a esa empresa." } });
    return;
  }

  const refreshToken = createRefreshToken();
  const accessToken = await signAccessToken({ userId: user.id, organizationId: membership.organizationId, role: membership.role });
  await persistRefreshToken(user.id, membership.organizationId, refreshToken);
  setSessionCookies(response, accessToken, refreshToken);
  response.json({ user: publicSession(user, membership) });
});

router.post("/refresh", async (request, response) => {
  const currentToken = request.cookies?.[REFRESH_COOKIE];
  if (typeof currentToken !== "string") {
    clearSessionCookies(response);
    response.status(401).json({ error: { code: "REFRESH_REQUIRED", message: "La sesión expiró. Inicia sesión nuevamente." } });
    return;
  }

  const currentHash = hashRefreshToken(currentToken);
  const record = await prisma.refreshToken.findUnique({
    where: { tokenHash: currentHash },
    include: { user: true, membership: { include: { organization: true } } },
  });
  const now = new Date();
  if (!record || record.revokedAt || record.expiresAt <= now || !record.user.isActive) {
    clearSessionCookies(response);
    response.status(401).json({ error: { code: "REFRESH_INVALID", message: "La sesión expiró. Inicia sesión nuevamente." } });
    return;
  }

  const nextToken = createRefreshToken();
  const rotated = await prisma.$transaction(async (transaction) => {
    const result = await transaction.refreshToken.updateMany({
      where: { id: record.id, revokedAt: null, expiresAt: { gt: now } },
      data: { revokedAt: now },
    });
    if (result.count !== 1) return false;
    await transaction.refreshToken.create({
      data: {
        userId: record.userId,
        organizationId: record.organizationId,
        tokenHash: hashRefreshToken(nextToken),
        expiresAt: new Date(Date.now() + env.REFRESH_TOKEN_TTL_DAYS * 24 * 60 * 60 * 1000),
      },
    });
    return true;
  });

  if (!rotated) {
    clearSessionCookies(response);
    response.status(401).json({ error: { code: "REFRESH_REUSED", message: "La sesión debe iniciarse nuevamente." } });
    return;
  }

  const accessToken = await signAccessToken({
    userId: record.userId,
    organizationId: record.organizationId,
    role: record.membership.role,
  });
  setSessionCookies(response, accessToken, nextToken);
  response.json({ user: publicSession(record.user, record.membership) });
});

router.post("/logout", async (request, response) => {
  const refreshToken = request.cookies?.[REFRESH_COOKIE];
  if (typeof refreshToken === "string") {
    await prisma.refreshToken.updateMany({
      where: { tokenHash: hashRefreshToken(refreshToken), revokedAt: null },
      data: { revokedAt: new Date() },
    });
  }
  clearSessionCookies(response);
  response.status(204).end();
});

router.get("/me", requireAuth, (request, response) => {
  if (!request.auth) {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }
  response.json({ user: request.auth });
});

export default router;

import type { RequestHandler } from "express";
import { MembershipRole } from "@prisma/client";
import { prisma } from "../db.js";
import { ACCESS_COOKIE, verifyAccessToken } from "./tokens.js";

export const requireAuth: RequestHandler = async (request, response, next) => {
  const token = request.cookies?.[ACCESS_COOKIE];
  if (typeof token !== "string") {
    response.status(401).json({ error: { code: "AUTH_REQUIRED", message: "Inicia sesión para continuar." } });
    return;
  }

  let identity: Awaited<ReturnType<typeof verifyAccessToken>>;
  try {
    identity = await verifyAccessToken(token);
  } catch {
    response.status(401).json({ error: { code: "SESSION_INVALID", message: "La sesión expiró o no es válida." } });
    return;
  }

  const user = await prisma.user.findUnique({
    where: { id: identity.userId },
    select: {
      id: true,
      email: true,
      name: true,
      isActive: true,
      memberships: {
        where: { organizationId: identity.organizationId },
        select: { role: true, organization: { select: { id: true, name: true } } },
      },
    },
  });
  const membership = user?.memberships[0];

  if (!user?.isActive || !membership) {
      response.status(401).json({ error: { code: "SESSION_INVALID", message: "La sesión ya no es válida." } });
      return;
  }

  request.auth = {
    userId: user.id,
    email: user.email,
    name: user.name,
    organizationId: membership.organization.id,
    organizationName: membership.organization.name,
    role: membership.role,
  };
  next();
};

export function requireRole(...roles: MembershipRole[]): RequestHandler {
  return (request, response, next) => {
    if (!request.auth || !roles.includes(request.auth.role)) {
      response.status(403).json({ error: { code: "FORBIDDEN", message: "No tienes permisos para esta acción." } });
      return;
    }
    next();
  };
}

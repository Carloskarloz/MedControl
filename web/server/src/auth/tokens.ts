import { createHash, randomBytes } from "node:crypto";
import type { Response } from "express";
import { SignJWT, jwtVerify } from "jose";
import { env, isProduction } from "../config.js";

export const ACCESS_COOKIE = "conb_access";
export const REFRESH_COOKIE = "conb_refresh";
const accessPath = "/api/v1";
const refreshPath = "/api/v1/auth";
const secret = new TextEncoder().encode(env.AUTH_SECRET);

export type TokenIdentity = {
  userId: string;
  organizationId: string;
  role: string;
};

export async function signAccessToken(identity: TokenIdentity) {
  return new SignJWT({ organizationId: identity.organizationId, role: identity.role })
    .setProtectedHeader({ alg: "HS256", typ: "JWT" })
    .setSubject(identity.userId)
    .setIssuer("conb-api")
    .setAudience("conb-web")
    .setIssuedAt()
    .setExpirationTime(`${env.ACCESS_TOKEN_TTL_SECONDS}s`)
    .sign(secret);
}

export async function verifyAccessToken(token: string): Promise<TokenIdentity> {
  const { payload } = await jwtVerify(token, secret, {
    algorithms: ["HS256"],
    issuer: "conb-api",
    audience: "conb-web",
  });
  if (
    typeof payload.sub !== "string" ||
    typeof payload.organizationId !== "string" ||
    typeof payload.role !== "string"
  ) {
    throw new Error("Invalid access token claims");
  }
  return { userId: payload.sub, organizationId: payload.organizationId, role: payload.role };
}

export function createRefreshToken() {
  return randomBytes(48).toString("base64url");
}

export function hashRefreshToken(token: string) {
  return createHash("sha256").update(token).digest("hex");
}

export function setSessionCookies(response: Response, accessToken: string, refreshToken: string) {
  response.cookie(ACCESS_COOKIE, accessToken, {
    httpOnly: true,
    secure: isProduction,
    sameSite: "lax",
    path: accessPath,
    maxAge: env.ACCESS_TOKEN_TTL_SECONDS * 1000,
  });
  response.cookie(REFRESH_COOKIE, refreshToken, {
    httpOnly: true,
    secure: isProduction,
    sameSite: "lax",
    path: refreshPath,
    maxAge: env.REFRESH_TOKEN_TTL_DAYS * 24 * 60 * 60 * 1000,
  });
}

export function clearSessionCookies(response: Response) {
  const options = { httpOnly: true, secure: isProduction, sameSite: "lax" as const };
  response.clearCookie(ACCESS_COOKIE, { ...options, path: accessPath });
  response.clearCookie(REFRESH_COOKIE, { ...options, path: refreshPath });
}

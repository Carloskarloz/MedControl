import cookieParser from "cookie-parser";
import cors from "cors";
import express from "express";
import helmet from "helmet";
import { env } from "./config.js";
import authRoutes from "./auth/routes.js";
import memberRoutes from "./auth/members.js";
import reconciliationRoutes from "./reconciliation/routes.js";

export const app = express();

app.disable("x-powered-by");
app.use(helmet());
app.use(cors({ origin: env.WEB_ORIGIN, credentials: true }));
app.use(express.json({ limit: "2mb" }));
app.use(cookieParser());
app.use((request, response, next) => {
  const origin = request.get("origin");
  const isMutation = !["GET", "HEAD", "OPTIONS"].includes(request.method);
  if (isMutation && origin && origin !== env.WEB_ORIGIN) {
    response.status(403).json({ error: { code: "ORIGIN_FORBIDDEN", message: "Origen no permitido." } });
    return;
  }
  next();
});

app.get("/api/v1/health", (_request, response) => response.json({ status: "ok" }));
app.use("/api/v1/auth", authRoutes);
app.use("/api/v1/members", memberRoutes);
app.use("/api/v1/reconciliation", reconciliationRoutes);
app.use((_request, response) => {
  response.status(404).json({ error: { code: "NOT_FOUND", message: "Ruta no encontrada." } });
});
app.use((error: unknown, _request: express.Request, response: express.Response, _next: express.NextFunction) => {
  console.error(error);
  response.status(500).json({ error: { code: "INTERNAL_ERROR", message: "Ocurrió un error interno." } });
});

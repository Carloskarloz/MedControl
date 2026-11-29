import "dotenv/config";
import { app } from "./app.js";
import { env } from "./config.js";
import { prisma } from "./db.js";

const server = app.listen(env.API_PORT, () => {
  console.log(`ConB API listening on http://localhost:${env.API_PORT}`);
});

for (const signal of ["SIGINT", "SIGTERM"] as const) {
  process.on(signal, () => {
    server.close(() => {
      void prisma.$disconnect().finally(() => process.exit(0));
    });
  });
}

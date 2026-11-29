import "dotenv/config";
import bcrypt from "bcryptjs";
import { env } from "./config.js";
import { prisma } from "./db.js";

async function main() {
  const email = env.SEED_ADMIN_EMAIL?.trim().toLowerCase();
  const password = env.SEED_ADMIN_PASSWORD;
  if (!email || !password) {
    throw new Error("Set SEED_ADMIN_EMAIL and SEED_ADMIN_PASSWORD in server/.env before running the seed.");
  }

  const passwordHash = await bcrypt.hash(password, 12);
  const user = await prisma.user.upsert({
    where: { email },
    update: {},
    create: { email, passwordHash, name: "Administradora" },
  });
  const organization = await prisma.organization.findFirst({ where: { name: env.SEED_ORGANIZATION } })
    ?? await prisma.organization.create({ data: { name: env.SEED_ORGANIZATION } });

  await prisma.membership.upsert({
    where: { organizationId_userId: { organizationId: organization.id, userId: user.id } },
    update: { role: "ADMIN" },
    create: { organizationId: organization.id, userId: user.id, role: "ADMIN" },
  });

  console.log(`Administrador inicial preparado: ${email} (${organization.name}).`);
}

main()
  .catch((error: unknown) => {
    console.error(error);
    process.exitCode = 1;
  })
  .finally(async () => prisma.$disconnect());

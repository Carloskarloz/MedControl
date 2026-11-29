import type { MembershipRole } from "@prisma/client";

declare global {
  namespace Express {
    interface Request {
      auth?: {
        userId: string;
        email: string;
        name: string;
        organizationId: string;
        organizationName: string;
        role: MembershipRole;
      };
    }
  }
}

export {};

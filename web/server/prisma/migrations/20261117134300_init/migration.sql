-- CreateTable
CREATE TABLE `Organization` (
    `id` CHAR(36) NOT NULL,
    `name` VARCHAR(160) NOT NULL,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updatedAt` DATETIME(3) NOT NULL,

    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `User` (
    `id` CHAR(36) NOT NULL,
    `email` VARCHAR(191) NOT NULL,
    `passwordHash` VARCHAR(255) NOT NULL,
    `name` VARCHAR(120) NOT NULL,
    `isActive` BOOLEAN NOT NULL DEFAULT true,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updatedAt` DATETIME(3) NOT NULL,

    UNIQUE INDEX `User_email_key`(`email`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `Membership` (
    `organizationId` CHAR(36) NOT NULL,
    `userId` CHAR(36) NOT NULL,
    `role` ENUM('ADMIN', 'ANALYST', 'VIEWER') NOT NULL DEFAULT 'VIEWER',
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX `Membership_userId_idx`(`userId`),
    PRIMARY KEY (`organizationId`, `userId`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `RefreshToken` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `userId` CHAR(36) NOT NULL,
    `tokenHash` CHAR(64) NOT NULL,
    `expiresAt` DATETIME(3) NOT NULL,
    `revokedAt` DATETIME(3) NULL,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    UNIQUE INDEX `RefreshToken_tokenHash_key`(`tokenHash`),
    INDEX `RefreshToken_userId_organizationId_revokedAt_idx`(`userId`, `organizationId`, `revokedAt`),
    INDEX `RefreshToken_expiresAt_idx`(`expiresAt`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `BankAccount` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `bankName` VARCHAR(120) NOT NULL,
    `displayName` VARCHAR(160) NOT NULL,
    `accountType` ENUM('CHECKING', 'SAVINGS', 'CREDIT', 'OTHER') NOT NULL DEFAULT 'CHECKING',
    `accountNumberLast4` CHAR(4) NULL,
    `currency` CHAR(3) NOT NULL DEFAULT 'CLP',
    `balance` DECIMAL(19, 4) NULL,
    `balanceUpdatedAt` DATETIME(3) NULL,
    `lastSyncedAt` DATETIME(3) NULL,
    `isActive` BOOLEAN NOT NULL DEFAULT true,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updatedAt` DATETIME(3) NOT NULL,

    INDEX `BankAccount_organizationId_isActive_idx`(`organizationId`, `isActive`),
    UNIQUE INDEX `BankAccount_organizationId_id_key`(`organizationId`, `id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `ImportBatch` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `bankAccountId` CHAR(36) NOT NULL,
    `uploadedById` CHAR(36) NOT NULL,
    `fileName` VARCHAR(255) NOT NULL,
    `format` ENUM('CSV', 'XLS', 'XLSX', 'OFX', 'PDF', 'OTHER') NOT NULL,
    `status` ENUM('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    `rowsImported` INTEGER NOT NULL DEFAULT 0,
    `rowsRejected` INTEGER NOT NULL DEFAULT 0,
    `failureReason` VARCHAR(500) NULL,
    `startedAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `completedAt` DATETIME(3) NULL,

    INDEX `ImportBatch_organizationId_bankAccountId_startedAt_idx`(`organizationId`, `bankAccountId`, `startedAt`),
    INDEX `ImportBatch_uploadedById_idx`(`uploadedById`),
    UNIQUE INDEX `ImportBatch_organizationId_id_key`(`organizationId`, `id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `BankMovement` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `bankAccountId` CHAR(36) NOT NULL,
    `importBatchId` CHAR(36) NULL,
    `bookingDate` DATE NOT NULL,
    `valueDate` DATE NULL,
    `description` VARCHAR(255) NOT NULL,
    `counterparty` VARCHAR(191) NULL,
    `reference` VARCHAR(191) NULL,
    `amount` DECIMAL(19, 4) NOT NULL,
    `currency` CHAR(3) NOT NULL DEFAULT 'CLP',
    `category` VARCHAR(80) NULL,
    `status` ENUM('PENDING', 'REVIEW', 'RECONCILED') NOT NULL DEFAULT 'PENDING',
    `reconciledAt` DATETIME(3) NULL,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updatedAt` DATETIME(3) NOT NULL,

    INDEX `BankMovement_organizationId_bankAccountId_bookingDate_idx`(`organizationId`, `bankAccountId`, `bookingDate`),
    INDEX `BankMovement_organizationId_status_bookingDate_idx`(`organizationId`, `status`, `bookingDate`),
    INDEX `BankMovement_importBatchId_idx`(`importBatchId`),
    INDEX `BankMovement_reference_idx`(`reference`),
    UNIQUE INDEX `BankMovement_organizationId_id_key`(`organizationId`, `id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `ReconciliationEvent` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `bankMovementId` CHAR(36) NOT NULL,
    `actorUserId` CHAR(36) NOT NULL,
    `previousStatus` ENUM('PENDING', 'REVIEW', 'RECONCILED') NULL,
    `status` ENUM('PENDING', 'REVIEW', 'RECONCILED') NOT NULL,
    `note` VARCHAR(500) NULL,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX `ReconciliationEvent_organizationId_bankMovementId_createdAt_idx`(`organizationId`, `bankMovementId`, `createdAt`),
    INDEX `ReconciliationEvent_actorUserId_idx`(`actorUserId`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- AddForeignKey
ALTER TABLE `Membership` ADD CONSTRAINT `Membership_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Membership` ADD CONSTRAINT `Membership_userId_fkey` FOREIGN KEY (`userId`) REFERENCES `User`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `RefreshToken` ADD CONSTRAINT `RefreshToken_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `RefreshToken` ADD CONSTRAINT `RefreshToken_userId_fkey` FOREIGN KEY (`userId`) REFERENCES `User`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `RefreshToken` ADD CONSTRAINT `RefreshToken_organizationId_userId_fkey` FOREIGN KEY (`organizationId`, `userId`) REFERENCES `Membership`(`organizationId`, `userId`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `BankAccount` ADD CONSTRAINT `BankAccount_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ImportBatch` ADD CONSTRAINT `ImportBatch_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ImportBatch` ADD CONSTRAINT `ImportBatch_organizationId_bankAccountId_fkey` FOREIGN KEY (`organizationId`, `bankAccountId`) REFERENCES `BankAccount`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ImportBatch` ADD CONSTRAINT `ImportBatch_organizationId_uploadedById_fkey` FOREIGN KEY (`organizationId`, `uploadedById`) REFERENCES `Membership`(`organizationId`, `userId`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `BankMovement` ADD CONSTRAINT `BankMovement_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `BankMovement` ADD CONSTRAINT `BankMovement_organizationId_bankAccountId_fkey` FOREIGN KEY (`organizationId`, `bankAccountId`) REFERENCES `BankAccount`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `BankMovement` ADD CONSTRAINT `BankMovement_organizationId_importBatchId_fkey` FOREIGN KEY (`organizationId`, `importBatchId`) REFERENCES `ImportBatch`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationEvent` ADD CONSTRAINT `ReconciliationEvent_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationEvent` ADD CONSTRAINT `ReconciliationEvent_organizationId_bankMovementId_fkey` FOREIGN KEY (`organizationId`, `bankMovementId`) REFERENCES `BankMovement`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationEvent` ADD CONSTRAINT `ReconciliationEvent_organizationId_actorUserId_fkey` FOREIGN KEY (`organizationId`, `actorUserId`) REFERENCES `Membership`(`organizationId`, `userId`) ON DELETE RESTRICT ON UPDATE CASCADE;


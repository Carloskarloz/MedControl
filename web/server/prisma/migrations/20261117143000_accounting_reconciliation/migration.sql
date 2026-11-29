-- AlterTable
ALTER TABLE `ImportBatch`
    ADD COLUMN `source` ENUM('BANK_STATEMENT', 'ACCOUNTING_RECORDS') NOT NULL DEFAULT 'BANK_STATEMENT',
    MODIFY `bankAccountId` CHAR(36) NULL;
CREATE INDEX `ImportBatch_organizationId_source_startedAt_idx` ON `ImportBatch`(`organizationId`, `source`, `startedAt`);

-- CreateTable
CREATE TABLE `AccountingMovement` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `importBatchId` CHAR(36) NULL,
    `bookingDate` DATE NOT NULL,
    `description` VARCHAR(255) NOT NULL,
    `counterparty` VARCHAR(191) NULL,
    `reference` VARCHAR(191) NULL,
    `amount` DECIMAL(19, 4) NOT NULL,
    `currency` CHAR(3) NOT NULL DEFAULT 'CLP',
    `category` VARCHAR(80) NULL,
    `status` ENUM('PENDING', 'REVIEW', 'RECONCILED') NOT NULL DEFAULT 'PENDING',
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updatedAt` DATETIME(3) NOT NULL,

    INDEX `AccountingMovement_organizationId_bookingDate_idx`(`organizationId`, `bookingDate`),
    INDEX `AccountingMovement_organizationId_status_bookingDate_idx`(`organizationId`, `status`, `bookingDate`),
    INDEX `AccountingMovement_reference_idx`(`reference`),
    UNIQUE INDEX `AccountingMovement_organizationId_id_key`(`organizationId`, `id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `ReconciliationMatch` (
    `id` CHAR(36) NOT NULL,
    `organizationId` CHAR(36) NOT NULL,
    `bankMovementId` CHAR(36) NOT NULL,
    `accountingMovementId` CHAR(36) NOT NULL,
    `proposedById` CHAR(36) NOT NULL,
    `approvedById` CHAR(36) NULL,
    `status` ENUM('PENDING_APPROVAL', 'APPROVED') NOT NULL DEFAULT 'PENDING_APPROVAL',
    `note` VARCHAR(500) NULL,
    `createdAt` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `approvedAt` DATETIME(3) NULL,

    INDEX `ReconciliationMatch_organizationId_status_createdAt_idx`(`organizationId`, `status`, `createdAt`),
    INDEX `ReconciliationMatch_approvedById_idx`(`approvedById`),
    UNIQUE INDEX `ReconciliationMatch_organizationId_bankMovementId_key`(`organizationId`, `bankMovementId`),
    UNIQUE INDEX `ReconciliationMatch_organizationId_accountingMovementId_key`(`organizationId`, `accountingMovementId`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- AddForeignKey
ALTER TABLE `AccountingMovement` ADD CONSTRAINT `AccountingMovement_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `AccountingMovement` ADD CONSTRAINT `AccountingMovement_organizationId_importBatchId_fkey` FOREIGN KEY (`organizationId`, `importBatchId`) REFERENCES `ImportBatch`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationMatch` ADD CONSTRAINT `ReconciliationMatch_organizationId_fkey` FOREIGN KEY (`organizationId`) REFERENCES `Organization`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationMatch` ADD CONSTRAINT `ReconciliationMatch_organizationId_bankMovementId_fkey` FOREIGN KEY (`organizationId`, `bankMovementId`) REFERENCES `BankMovement`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationMatch` ADD CONSTRAINT `ReconciliationMatch_organizationId_accountingMovementId_fkey` FOREIGN KEY (`organizationId`, `accountingMovementId`) REFERENCES `AccountingMovement`(`organizationId`, `id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationMatch` ADD CONSTRAINT `ReconciliationMatch_organizationId_proposedById_fkey` FOREIGN KEY (`organizationId`, `proposedById`) REFERENCES `Membership`(`organizationId`, `userId`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `ReconciliationMatch` ADD CONSTRAINT `ReconciliationMatch_approvedById_fkey` FOREIGN KEY (`approvedById`) REFERENCES `User`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

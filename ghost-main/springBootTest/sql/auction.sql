-- ============================================================
-- 沧元图 · 万宝阁拍卖行（MySQL）
-- 后端启动时会通过 AuctionSchemaInitializer 自动建表；
-- 此脚本供手动导入 / 归档使用，可重复执行。
-- ============================================================

CREATE TABLE IF NOT EXISTS `auction_listing` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '拍品ID',
  `seller_id` INT UNSIGNED NOT NULL COMMENT '卖家 avatar_foundation.id',
  `seller_name` VARCHAR(64) NOT NULL COMMENT '卖家名号快照',
  `category` VARCHAR(16) NOT NULL DEFAULT '其他' COMMENT '分类：神兵/功法/灵丹/材料/秘宝/其他',
  `quality` VARCHAR(16) NOT NULL DEFAULT '凡品' COMMENT '品阶：凡品/灵品/玄品/仙品/神品',
  `item_name` VARCHAR(120) NOT NULL COMMENT '拍品名',
  `description` VARCHAR(500) NULL DEFAULT '' COMMENT '拍品描述',
  `start_price` INT NOT NULL DEFAULT 1 COMMENT '起拍价(铜币)',
  `buy_now_price` INT NULL DEFAULT NULL COMMENT '一口价(铜币)，NULL 为不设',
  `min_increment` INT NOT NULL DEFAULT 10 COMMENT '最小加价(铜币)',
  `current_price` INT NOT NULL DEFAULT 1 COMMENT '当前价(铜币)',
  `highest_bidder_id` INT UNSIGNED NULL DEFAULT NULL COMMENT '当前最高出价者ID',
  `highest_bidder_name` VARCHAR(64) NULL DEFAULT NULL COMMENT '当前最高出价者名号',
  `bid_count` INT NOT NULL DEFAULT 0 COMMENT '出价次数',
  `status` VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT 'active/sold/ended/cancelled',
  `ends_at` DATETIME NOT NULL COMMENT '结束时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上架时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_auction_status_ends` (`status`, `ends_at`),
  KEY `idx_auction_seller` (`seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='万宝阁拍品';

CREATE TABLE IF NOT EXISTS `auction_bid` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '出价ID',
  `listing_id` BIGINT UNSIGNED NOT NULL COMMENT '拍品ID',
  `bidder_id` INT UNSIGNED NOT NULL COMMENT '出价者 avatar_foundation.id',
  `bidder_name` VARCHAR(64) NOT NULL COMMENT '出价者名号快照',
  `amount` INT NOT NULL COMMENT '出价金额(铜币)',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '出价时间',
  PRIMARY KEY (`id`),
  KEY `idx_auction_bid_listing` (`listing_id`, `amount`),
  KEY `idx_auction_bid_bidder` (`bidder_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='万宝阁出价记录';

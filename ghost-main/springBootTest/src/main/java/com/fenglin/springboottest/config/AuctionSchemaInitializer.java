package com.fenglin.springboottest.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 万宝阁拍卖行建表自举：启动即确保 auction_listing / auction_bid 存在，
 * 免去手动导入 sql/auction.sql 的步骤（可重复执行，失败只记日志）。
 */
@Component
public class AuctionSchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(AuctionSchemaInitializer.class);

    private final JdbcTemplate jdbcTemplate;

    public AuctionSchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void ensureTables() {
        try {
            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS auction_listing (\n"
                    + "  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '拍品ID',\n"
                    + "  seller_id INT UNSIGNED NOT NULL COMMENT '卖家 avatar_foundation.id',\n"
                    + "  seller_name VARCHAR(64) NOT NULL COMMENT '卖家名号快照',\n"
                    + "  category VARCHAR(16) NOT NULL DEFAULT '其他' COMMENT '分类',\n"
                    + "  quality VARCHAR(16) NOT NULL DEFAULT '凡品' COMMENT '品阶',\n"
                    + "  item_name VARCHAR(120) NOT NULL COMMENT '拍品名',\n"
                    + "  description VARCHAR(500) NULL DEFAULT '' COMMENT '拍品描述',\n"
                    + "  start_price INT NOT NULL DEFAULT 1 COMMENT '起拍价(铜币)',\n"
                    + "  buy_now_price INT NULL DEFAULT NULL COMMENT '一口价(铜币)',\n"
                    + "  min_increment INT NOT NULL DEFAULT 10 COMMENT '最小加价',\n"
                    + "  current_price INT NOT NULL DEFAULT 1 COMMENT '当前价',\n"
                    + "  highest_bidder_id INT UNSIGNED NULL DEFAULT NULL COMMENT '最高出价者ID',\n"
                    + "  highest_bidder_name VARCHAR(64) NULL DEFAULT NULL COMMENT '最高出价者名号',\n"
                    + "  bid_count INT NOT NULL DEFAULT 0 COMMENT '出价次数',\n"
                    + "  status VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT 'active/sold/ended/cancelled',\n"
                    + "  ends_at DATETIME NOT NULL COMMENT '结束时间',\n"
                    + "  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上架时间',\n"
                    + "  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',\n"
                    + "  PRIMARY KEY (id),\n"
                    + "  KEY idx_auction_status_ends (status, ends_at),\n"
                    + "  KEY idx_auction_seller (seller_id)\n"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='万宝阁拍品'");

            jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS auction_bid (\n"
                    + "  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '出价ID',\n"
                    + "  listing_id BIGINT UNSIGNED NOT NULL COMMENT '拍品ID',\n"
                    + "  bidder_id INT UNSIGNED NOT NULL COMMENT '出价者 avatar_foundation.id',\n"
                    + "  bidder_name VARCHAR(64) NOT NULL COMMENT '出价者名号快照',\n"
                    + "  amount INT NOT NULL COMMENT '出价金额(铜币)',\n"
                    + "  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '出价时间',\n"
                    + "  PRIMARY KEY (id),\n"
                    + "  KEY idx_auction_bid_listing (listing_id, amount),\n"
                    + "  KEY idx_auction_bid_bidder (bidder_id)\n"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='万宝阁出价记录'");

            log.info("万宝阁拍卖行数据表已就绪");
        } catch (Exception e) {
            log.warn("万宝阁拍卖行建表失败（可手动执行 sql/auction.sql）：{}", e.getMessage());
        }
    }
}

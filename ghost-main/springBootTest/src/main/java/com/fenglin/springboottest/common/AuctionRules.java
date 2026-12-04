package com.fenglin.springboottest.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 万宝阁拍卖行规则常量（价格均以铜币计） */
public final class AuctionRules {

    private AuctionRules() {}

    /** 上架费：防止无限刷拍品 */
    public static final int LISTING_FEE = 20;

    /** 拍卖行佣金比例：成交价的 5% 归拍卖行，其余归卖家 */
    public static final int COMMISSION_PERCENT = 5;

    /** 起拍价下限与价格上限（防止 int 溢出绕过出价下限） */
    public static final int MIN_START_PRICE = 1;
    public static final int MAX_PRICE = 10_000_000;

    /** 最小加价默认值 */
    public static final int DEFAULT_INCREMENT = 10;

    /** 最短 / 最长拍卖时长（小时） */
    public static final int MIN_DURATION_HOURS = 1;
    public static final int MAX_DURATION_HOURS = 168;

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_SOLD = "sold";
    public static final String STATUS_ENDED = "ended";
    public static final String STATUS_CANCELLED = "cancelled";

    public static final List<String> CATEGORIES = List.of("神兵", "功法", "灵丹", "材料", "秘宝", "其他");
    public static final List<String> QUALITIES = List.of("凡品", "灵品", "玄品", "仙品", "神品");

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 成交后卖家实收（扣除佣金，向下取整） */
    public static int sellerIncome(int price) {
        return price * (100 - COMMISSION_PERCENT) / 100;
    }

    /** 统一时间格式，避免 LocalDateTime 在 JSON 中变成数组 */
    public static String fmt(LocalDateTime t) {
        return t == null ? "" : t.format(FMT);
    }
}

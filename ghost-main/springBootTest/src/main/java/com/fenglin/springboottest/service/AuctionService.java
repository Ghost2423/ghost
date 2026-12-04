package com.fenglin.springboottest.service;

import com.fenglin.springboottest.dto.AuctionRequest;
import com.fenglin.springboottest.entity.AvatarFoundation;

import java.util.Map;

/**
 * 沧元图 · 万宝阁拍卖行服务
 * 铜币流转全部由服务端事务处理：上架费 / 出价锁定 / 超越退回 / 成交结算。
 */
public interface AuctionService {

    /** 拍品列表（含统计与当前浏览者标记） */
    Map<String, Object> list(String category, String keyword, String sort, String viewer);

    /** 拍品详情与出价记录 */
    Map<String, Object> detail(Long listingId, String viewer);

    /** 我的拍卖：上架记录 + 参与出价记录 */
    Map<String, Object> mine(AvatarFoundation af);

    /** 上架拍品 */
    Map<String, Object> create(AvatarFoundation af, AuctionRequest req);

    /** 出价 */
    Map<String, Object> bid(AvatarFoundation af, Long listingId, Integer amount);

    /** 一口价成交 */
    Map<String, Object> buyNow(AvatarFoundation af, Long listingId);

    /** 撤拍 */
    Map<String, Object> cancel(AvatarFoundation af, Long listingId);
}

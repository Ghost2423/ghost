package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 沧元图 · 万宝阁拍卖行拍品（表 auction_listing）
 * 卖家上架时支付上架费；买家出价即锁定铜币，被超越时原路退回；
 * 成交时由卖家收取成交价（扣除拍卖行佣金）。
 */
@TableName("auction_listing")
public class AuctionListing {

    /** 拍品 ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 卖家 avatar_foundation.id */
    private Long sellerId;

    /** 卖家名号（快照，账号改名不影响历史记录） */
    private String sellerName;

    /** 分类：神兵 / 功法 / 灵丹 / 材料 / 秘宝 / 其他 */
    private String category;

    /** 品阶：凡品 / 灵品 / 玄品 / 仙品 / 神品 */
    private String quality;

    /** 拍品名 */
    private String itemName;

    /** 拍品描述 */
    private String description;

    /** 起始价（铜币） */
    private Integer startPrice;

    /** 一口价（铜币），null 表示不设一口价 */
    private Integer buyNowPrice;

    /** 每次最小加价（铜币） */
    private Integer minIncrement;

    /** 当前价（铜币） */
    private Integer currentPrice;

    /** 当前最高出价者 avatar_foundation.id */
    private Long highestBidderId;

    /** 当前最高出价者名号 */
    private String highestBidderName;

    /** 出价次数 */
    private Integer bidCount;

    /** 状态：active 拍卖中 / sold 已成交 / ended 流拍 / cancelled 已撤拍 */
    private String status;

    /** 拍卖结束时间 */
    private LocalDateTime endsAt;

    /** 上架时间 */
    private LocalDateTime createdAt;

    /** 最近变更时间 */
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public String getSellerName() { return sellerName; }
    public void setSellerName(String sellerName) { this.sellerName = sellerName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getQuality() { return quality; }
    public void setQuality(String quality) { this.quality = quality; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStartPrice() { return startPrice; }
    public void setStartPrice(Integer startPrice) { this.startPrice = startPrice; }
    public Integer getBuyNowPrice() { return buyNowPrice; }
    public void setBuyNowPrice(Integer buyNowPrice) { this.buyNowPrice = buyNowPrice; }
    public Integer getMinIncrement() { return minIncrement; }
    public void setMinIncrement(Integer minIncrement) { this.minIncrement = minIncrement; }
    public Integer getCurrentPrice() { return currentPrice; }
    public void setCurrentPrice(Integer currentPrice) { this.currentPrice = currentPrice; }
    public Long getHighestBidderId() { return highestBidderId; }
    public void setHighestBidderId(Long highestBidderId) { this.highestBidderId = highestBidderId; }
    public String getHighestBidderName() { return highestBidderName; }
    public void setHighestBidderName(String highestBidderName) { this.highestBidderName = highestBidderName; }
    public Integer getBidCount() { return bidCount; }
    public void setBidCount(Integer bidCount) { this.bidCount = bidCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getEndsAt() { return endsAt; }
    public void setEndsAt(LocalDateTime endsAt) { this.endsAt = endsAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

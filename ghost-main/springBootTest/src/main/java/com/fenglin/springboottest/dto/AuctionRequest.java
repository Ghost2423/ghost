package com.fenglin.springboottest.dto;

/**
 * 万宝阁拍卖行请求体。
 * name + spell 为当前操作者凭证；全局 Jackson 为 SNAKE_CASE 策略。
 */
public class AuctionRequest {

    /** 操作者账号（即 deity_name） */
    private String name;
    /** 操作者口令（即 spell，明文比对） */
    private String spell;
    /** 拍品 ID */
    private Long listingId;
    /** 出价金额（铜币） */
    private Integer amount;
    /** 分类 */
    private String category;
    /** 品阶 */
    private String quality;
    /** 拍品名 */
    private String itemName;
    /** 拍品描述 */
    private String description;
    /** 起拍价 */
    private Integer startPrice;
    /** 一口价，null 表示不设 */
    private Integer buyNowPrice;
    /** 最小加价 */
    private Integer minIncrement;
    /** 拍卖时长（小时） */
    private Integer durationHours;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpell() { return spell; }
    public void setSpell(String spell) { this.spell = spell; }
    public Long getListingId() { return listingId; }
    public void setListingId(Long listingId) { this.listingId = listingId; }
    public Integer getAmount() { return amount; }
    public void setAmount(Integer amount) { this.amount = amount; }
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
    public Integer getDurationHours() { return durationHours; }
    public void setDurationHours(Integer durationHours) { this.durationHours = durationHours; }
}

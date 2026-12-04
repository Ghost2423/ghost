package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fenglin.springboottest.common.AuctionRules;
import com.fenglin.springboottest.dto.AuctionRequest;
import com.fenglin.springboottest.entity.AuctionBid;
import com.fenglin.springboottest.entity.AuctionListing;
import com.fenglin.springboottest.entity.AvatarFoundation;
import com.fenglin.springboottest.entity.UserCultivation;
import com.fenglin.springboottest.mapper.AuctionBidMapper;
import com.fenglin.springboottest.mapper.AuctionListingMapper;
import com.fenglin.springboottest.mapper.UserCultivationMapper;
import com.fenglin.springboottest.service.AuctionService;
import com.fenglin.springboottest.service.CultivationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 万宝阁拍卖行服务实现。
 * 所有涉及铜币的操作均在同一事务内完成，并对拍品行加 FOR UPDATE 锁防并发超卖。
 */
@Service
public class AuctionServiceImpl implements AuctionService {

    @Autowired
    private AuctionListingMapper listingMapper;

    @Autowired
    private AuctionBidMapper bidMapper;

    @Autowired
    private UserCultivationMapper cultivationMapper;

    @Autowired
    private CultivationService cultivationService;

    /* ============================================================
     * 读接口
     * ============================================================ */

    @Override
    @Transactional
    public Map<String, Object> list(String category, String keyword, String sort, String viewer) {
        settleExpired();

        QueryWrapper<AuctionListing> w = new QueryWrapper<>();
        w.eq("status", AuctionRules.STATUS_ACTIVE);
        if (has(category) && !"全部".equals(category.trim())) {
            w.eq("category", category.trim());
        }
        if (has(keyword)) {
            String kw = keyword.trim();
            w.and(q -> q.like("item_name", kw).or().like("description", kw)
                    .or().like("seller_name", kw).or().like("quality", kw));
        }
        String s = sort == null ? "" : sort.trim();
        if ("ending".equals(s)) {
            w.orderByAsc("ends_at").orderByDesc("id");
        } else if ("hot".equals(s)) {
            w.orderByDesc("bid_count").orderByDesc("current_price");
        } else if ("high".equals(s)) {
            w.orderByDesc("current_price");
        } else if ("low".equals(s)) {
            w.orderByAsc("current_price");
        } else {
            w.orderByDesc("created_at");
        }
        w.last("LIMIT 300");

        List<Map<String, Object>> items = new ArrayList<>();
        for (AuctionListing l : listingMapper.selectList(w)) items.add(toMap(l, viewer));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("active", listingMapper.selectCount(new QueryWrapper<AuctionListing>()
                .eq("status", AuctionRules.STATUS_ACTIVE)));
        stats.put("sold", listingMapper.selectCount(new QueryWrapper<AuctionListing>()
                .eq("status", AuctionRules.STATUS_SOLD)));
        stats.put("bids", bidMapper.selectCount(null));
        stats.put("today", listingMapper.selectCount(new QueryWrapper<AuctionListing>()
                .ge("created_at", LocalDate.now().atStartOfDay())));
        stats.put("listing_fee", AuctionRules.LISTING_FEE);

        Map<String, Object> r = ok();
        r.put("items", items);
        r.put("stats", stats);
        r.put("categories", AuctionRules.CATEGORIES);
        r.put("qualities", AuctionRules.QUALITIES);
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> detail(Long listingId, String viewer) {
        settleExpired();
        AuctionListing l = listingId == null ? null : listingMapper.selectById(listingId);
        if (l == null) return fail("未寻得此拍品");

        List<Map<String, Object>> bids = new ArrayList<>();
        for (AuctionBid b : bidMapper.selectList(new QueryWrapper<AuctionBid>()
                .eq("listing_id", l.getId()).orderByDesc("amount").orderByAsc("created_at").last("LIMIT 100"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("bidder_name", b.getBidderName());
            m.put("amount", nvl(b.getAmount()));
            m.put("created_at", AuctionRules.fmt(b.getCreatedAt()));
            m.put("is_mine", viewer != null && viewer.equals(b.getBidderName()));
            bids.add(m);
        }

        Map<String, Object> r = ok();
        r.put("item", toMap(l, viewer));
        r.put("bids", bids);
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> mine(AvatarFoundation af) {
        settleExpired();
        cultivationService.ensureInitialized(af.getId());

        List<Map<String, Object>> listings = new ArrayList<>();
        for (AuctionListing l : listingMapper.selectList(new QueryWrapper<AuctionListing>()
                .eq("seller_id", af.getId()).orderByDesc("created_at").last("LIMIT 100"))) {
            listings.add(toMap(l, af.getDeityName()));
        }

        List<Map<String, Object>> bids = new ArrayList<>();
        for (AuctionBid b : bidMapper.selectList(new QueryWrapper<AuctionBid>()
                .eq("bidder_id", af.getId()).orderByDesc("created_at").last("LIMIT 100"))) {
            AuctionListing l = listingMapper.selectById(b.getListingId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("listing_id", b.getListingId());
            m.put("item_name", l == null ? "已消失的拍品" : l.getItemName());
            m.put("status", l == null ? AuctionRules.STATUS_ENDED : l.getStatus());
            m.put("amount", nvl(b.getAmount()));
            m.put("created_at", AuctionRules.fmt(b.getCreatedAt()));
            bids.add(m);
        }

        UserCultivation uc = cultivationMapper.selectOne(
                new QueryWrapper<UserCultivation>().eq("user_id", af.getId()));
        Map<String, Object> r = ok();
        r.put("listings", listings);
        r.put("bids", bids);
        r.put("copper", uc == null ? 0 : nvl(uc.getCopper()));
        return r;
    }

    /* ============================================================
     * 写接口
     * ============================================================ */

    @Override
    @Transactional
    public Map<String, Object> create(AvatarFoundation af, AuctionRequest req) {
        cultivationService.ensureInitialized(af.getId());

        String itemName = text(req.getItemName());
        if (itemName.isEmpty() || itemName.length() > 60) return fail("拍品名号需为 1～60 字");
        String description = req.getDescription() == null ? "" : req.getDescription().trim();
        if (description.length() > 300) return fail("拍品描述不得超过 300 字");

        String category = text(req.getCategory());
        if (category.isEmpty()) category = "其他";
        if (!AuctionRules.CATEGORIES.contains(category)) return fail("拍品分类不合法");
        String quality = text(req.getQuality());
        if (quality.isEmpty()) quality = "凡品";
        if (!AuctionRules.QUALITIES.contains(quality)) return fail("拍品品阶不合法");

        int start = nvl(req.getStartPrice());
        if (start < AuctionRules.MIN_START_PRICE || start > AuctionRules.MAX_PRICE) return fail("起拍价需在 1～10000000 铜币之间");
        Integer buyNow = req.getBuyNowPrice();
        if (buyNow != null && buyNow <= start) return fail("一口价须高于起拍价");
        int increment = req.getMinIncrement() == null ? AuctionRules.DEFAULT_INCREMENT : req.getMinIncrement();
        if (increment < 1 || increment > 1_000_000) return fail("最小加价需在 1～1000000 铜币之间");
        int hours = req.getDurationHours() == null ? 24 : req.getDurationHours();
        if (hours < AuctionRules.MIN_DURATION_HOURS || hours > AuctionRules.MAX_DURATION_HOURS) {
            return fail("拍卖时长需在 1～168 小时之间");
        }

        if (!debit(af.getId(), AuctionRules.LISTING_FEE)) {
            return fail("铜币不足，上架需 " + AuctionRules.LISTING_FEE + " 铜币");
        }

        LocalDateTime now = LocalDateTime.now();
        AuctionListing l = new AuctionListing();
        l.setSellerId(af.getId());
        l.setSellerName(af.getDeityName());
        l.setCategory(category);
        l.setQuality(quality);
        l.setItemName(itemName);
        l.setDescription(description);
        l.setStartPrice(start);
        l.setBuyNowPrice(buyNow);
        l.setMinIncrement(increment);
        l.setCurrentPrice(start);
        l.setBidCount(0);
        l.setStatus(AuctionRules.STATUS_ACTIVE);
        l.setEndsAt(now.plusHours(hours));
        l.setCreatedAt(now);
        l.setUpdatedAt(now);
        listingMapper.insert(l);

        Map<String, Object> r = ok();
        r.put("item", toMap(l, af.getDeityName()));
        r.put("msg", "拍品已入万宝阁，扣除上架费 " + AuctionRules.LISTING_FEE + " 铜币");
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> bid(AvatarFoundation af, Long listingId, Integer amount) {
        cultivationService.ensureInitialized(af.getId());
        AuctionListing l = lockListing(listingId);
        if (l == null) return fail("未寻得此拍品");
        if (isExpired(l)) {
            settleOne(l);
            return fail("此拍品拍卖已结束");
        }
        if (!AuctionRules.STATUS_ACTIVE.equals(l.getStatus())) return fail("此拍品已不在拍卖中");
        if (af.getId().equals(l.getSellerId())) return fail("不可为自己的拍品出价");
        if (l.getHighestBidderId() != null && l.getHighestBidderId().equals(af.getId())) {
            return fail("你已是当前最高出价者");
        }

        long minNext = l.getHighestBidderId() == null
                ? nvl(l.getStartPrice())
                : (long) nvl(l.getCurrentPrice()) + nvl(l.getMinIncrement());
        int offer = nvl(amount);
        if (offer <= 0 || offer > AuctionRules.MAX_PRICE) return fail("出价需在 1～10000000 铜币之间");
        if (offer < minNext) return fail("出价不得低于 " + minNext + " 铜币");

        int refund = l.getHighestBidderId() == null ? 0 : nvl(l.getCurrentPrice());
        if (!debit(af.getId(), offer)) return fail("铜币不足，无法出价 " + offer + " 铜币");
        if (refund > 0) credit(l.getHighestBidderId(), refund);

        l.setHighestBidderId(af.getId());
        l.setHighestBidderName(af.getDeityName());
        l.setCurrentPrice(offer);
        l.setBidCount(nvl(l.getBidCount()) + 1);
        l.setUpdatedAt(LocalDateTime.now());
        listingMapper.updateById(l);
        insertBid(l, af.getId(), af.getDeityName(), offer);

        // 结算信息仅在成交时写入，此处只返回提示
        Map<String, Object> r = ok();
        r.put("item", toMap(l, af.getDeityName()));
        r.put("previous_highest_refunded", refund);
        r.put("msg", "出价成功，当前最高 " + offer + " 铜币（已暂存）");
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> buyNow(AvatarFoundation af, Long listingId) {
        cultivationService.ensureInitialized(af.getId());
        AuctionListing l = lockListing(listingId);
        if (l == null) return fail("未寻得此拍品");
        if (isExpired(l)) {
            settleOne(l);
            return fail("此拍品拍卖已结束");
        }
        if (!AuctionRules.STATUS_ACTIVE.equals(l.getStatus())) return fail("此拍品已不在拍卖中");
        if (af.getId().equals(l.getSellerId())) return fail("不可买下自己的拍品");
        if (l.getBuyNowPrice() == null || l.getBuyNowPrice() <= 0) return fail("此拍品未设一口价");

        int price = l.getBuyNowPrice();
        if (!debit(af.getId(), price)) return fail("铜币不足，一口价需 " + price + " 铜币");
        if (l.getHighestBidderId() != null) credit(l.getHighestBidderId(), nvl(l.getCurrentPrice()));

        credit(l.getSellerId(), AuctionRules.sellerIncome(price));
        l.setHighestBidderId(af.getId());
        l.setHighestBidderName(af.getDeityName());
        l.setCurrentPrice(price);
        l.setBidCount(nvl(l.getBidCount()) + 1);
        l.setStatus(AuctionRules.STATUS_SOLD);
        l.setUpdatedAt(LocalDateTime.now());
        listingMapper.updateById(l);
        insertBid(l, af.getId(), af.getDeityName(), price);

        Map<String, Object> r = ok();
        r.put("item", toMap(l, af.getDeityName()));
        r.put("msg", "一口价成交！卖家入账 " + AuctionRules.sellerIncome(price) + " 铜币");
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> cancel(AvatarFoundation af, Long listingId) {
        AuctionListing l = lockListing(listingId);
        if (l == null) return fail("未寻得此拍品");
        if (!af.getId().equals(l.getSellerId())) return fail("仅卖家可撤下此拍品");
        if (!AuctionRules.STATUS_ACTIVE.equals(l.getStatus())) return fail("此拍品已结束，无法撤拍");

        // 已有出价：把当前最高出价者的暂存铜币原路退回；无人出价则退还上架费
        if (l.getHighestBidderId() != null) credit(l.getHighestBidderId(), nvl(l.getCurrentPrice()));
        else credit(af.getId(), AuctionRules.LISTING_FEE);

        l.setStatus(AuctionRules.STATUS_CANCELLED);
        l.setUpdatedAt(LocalDateTime.now());
        listingMapper.updateById(l);

        Map<String, Object> r = ok();
        r.put("item", toMap(l, af.getDeityName()));
        r.put("msg", "拍品已撤下，相关铜币已退回");
        return r;
    }

    /* ============================================================
     * 内部工具
     * ============================================================ */

    /** 到期拍品结算：有最高价则成交（卖家收扣除佣金后的铜币），否则流拍 */
    @Transactional
    public void settleExpired() {
        List<AuctionListing> expired = listingMapper.selectList(new QueryWrapper<AuctionListing>()
                .eq("status", AuctionRules.STATUS_ACTIVE)
                .le("ends_at", LocalDateTime.now())
                .last("LIMIT 100"));
        for (AuctionListing l : expired) settleOne(l);
    }

    private void settleOne(AuctionListing candidate) {
        AuctionListing l = lockListing(candidate.getId());
        if (l == null || !AuctionRules.STATUS_ACTIVE.equals(l.getStatus()) || !isExpired(l)) return;

        if (l.getHighestBidderId() != null) {
            credit(l.getSellerId(), AuctionRules.sellerIncome(nvl(l.getCurrentPrice())));
            l.setStatus(AuctionRules.STATUS_SOLD);
        } else {
            l.setStatus(AuctionRules.STATUS_ENDED);
        }
        l.setUpdatedAt(LocalDateTime.now());
        listingMapper.updateById(l);
    }

    /** 行锁读取拍品，避免并发出价互相覆盖 */
    private AuctionListing lockListing(Long id) {
        if (id == null) return null;
        return listingMapper.selectOne(new QueryWrapper<AuctionListing>()
                .eq("id", id).last("FOR UPDATE"));
    }

    private boolean isExpired(AuctionListing l) {
        return l.getEndsAt() != null && !l.getEndsAt().isAfter(LocalDateTime.now());
    }

    private void insertBid(AuctionListing l, Long bidderId, String bidderName, int amount) {
        AuctionBid b = new AuctionBid();
        b.setListingId(l.getId());
        b.setBidderId(bidderId);
        b.setBidderName(bidderName);
        b.setAmount(amount);
        b.setCreatedAt(LocalDateTime.now());
        bidMapper.insert(b);
    }

    /** 原子扣款：余额不足时返回 false，不产生任何修改 */
    private boolean debit(Long userId, int amount) {
        if (amount <= 0) return true;
        UpdateWrapper<UserCultivation> w = new UpdateWrapper<>();
        w.eq("user_id", userId).ge("copper", amount).setSql("copper = copper - " + amount);
        return cultivationMapper.update(null, w) == 1;
    }

    /** 原子退款 / 入账 */
    private void credit(Long userId, int amount) {
        if (amount <= 0 || userId == null) return;
        cultivationService.ensureInitialized(userId);
        UpdateWrapper<UserCultivation> w = new UpdateWrapper<>();
        w.eq("user_id", userId).setSql("copper = copper + " + amount);
        cultivationMapper.update(null, w);
    }

    /** 拍品实体 → 前端字段（统一下划线命名，时间统一字符串） */
    private Map<String, Object> toMap(AuctionListing l, String viewer) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("seller_id", l.getSellerId());
        m.put("seller_name", l.getSellerName());
        m.put("category", l.getCategory());
        m.put("quality", l.getQuality());
        m.put("item_name", l.getItemName());
        m.put("description", l.getDescription());
        m.put("start_price", nvl(l.getStartPrice()));
        m.put("buy_now_price", l.getBuyNowPrice());
        m.put("min_increment", nvl(l.getMinIncrement()));
        m.put("current_price", nvl(l.getCurrentPrice()));
        m.put("highest_bidder_name", l.getHighestBidderName());
        m.put("bid_count", nvl(l.getBidCount()));
        m.put("status", l.getStatus());
        m.put("ends_at", AuctionRules.fmt(l.getEndsAt()));
        m.put("ends_at_ts", l.getEndsAt() == null ? 0
                : l.getEndsAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        m.put("created_at", AuctionRules.fmt(l.getCreatedAt()));
        m.put("is_mine", viewer != null && viewer.equals(l.getSellerName()));
        m.put("is_highest", viewer != null && viewer.equals(l.getHighestBidderName()));
        m.put("next_bid", l.getHighestBidderId() == null
                ? nvl(l.getStartPrice()) : nvl(l.getCurrentPrice()) + nvl(l.getMinIncrement()));
        return m;
    }

    private static Map<String, Object> ok() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        return m;
    }

    private static Map<String, Object> fail(String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("msg", msg);
        return m;
    }

    private static boolean has(String s) { return s != null && !s.trim().isEmpty(); }
    private static String text(String s) { return s == null ? "" : s.trim(); }
    private static int nvl(Integer v) { return v == null ? 0 : v; }
}

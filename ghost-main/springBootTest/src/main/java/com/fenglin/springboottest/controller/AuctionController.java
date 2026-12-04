package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.ApiResult;
import com.fenglin.springboottest.dto.AuctionRequest;
import com.fenglin.springboottest.entity.AvatarFoundation;
import com.fenglin.springboottest.service.AuctionService;
import com.fenglin.springboottest.service.AvatarFoundationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 沧元图 · 万宝阁拍卖行 API
 *
 * - GET  /api/auction/items?category=&keyword=&sort=&viewer=  拍品列表 + 统计
 * - GET  /api/auction/item?id=&viewer=                       拍品详情 + 出价记录
 * - POST /api/auction/my      {name, spell}                       我的上架 / 我的出价 / 铜币
 * - POST /api/auction/create   {name, spell, item...}         上架拍品（扣 20 铜币）
 * - POST /api/auction/bid      {name, spell, listing_id, amount} 出价（暂存铜币）
 * - POST /api/auction/buy      {name, spell, listing_id}       一口价成交
 * - POST /api/auction/cancel   {name, spell, listing_id}       撤拍（退回暂存铜币）
 *
 * 写操作均以 name+spell 为凭证（与登录/修炼/桌游一致，明文比对）。
 */
@RestController
@RequestMapping("/api/auction")
public class AuctionController {

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private AvatarFoundationService avatarService;

    /** 凭证校验：账号存在且口令相符，返回用户实体，否则 null */
    private AvatarFoundation requireUser(String name, String spell) {
        if (name == null || name.isBlank() || spell == null) return null;
        AvatarFoundation af = avatarService.getByDeityName(name.trim());
        if (af == null || !spell.equals(af.getSpell())) return null;
        return af;
    }

    @GetMapping("/items")
    public ResponseEntity<Map<String, Object>> items(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "viewer", required = false) String viewer) {
        return ResponseEntity.ok(wrap(auctionService.list(category, keyword, sort, viewer)));
    }

    @GetMapping("/item")
    public ResponseEntity<Map<String, Object>> item(
            @RequestParam("id") Long id,
            @RequestParam(value = "viewer", required = false) String viewer) {
        return ResponseEntity.ok(wrap(auctionService.detail(id, viewer)));
    }

    /** 我的拍卖：POST /api/auction/my {name, spell}（个人数据，需凭证） */
    @PostMapping("/my")
    public ResponseEntity<Map<String, Object>> my(@RequestBody AuctionRequest req) {
        AvatarFoundation af = requireUser(req.getName(), req.getSpell());
        if (af == null) return ResponseEntity.status(401).body(ApiResult.fail("凭证不符，神尊未应"));
        return ResponseEntity.ok(wrap(auctionService.mine(af)));
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> create(@RequestBody AuctionRequest req) {
        AvatarFoundation af = requireUser(req.getName(), req.getSpell());
        if (af == null) return ResponseEntity.status(401).body(ApiResult.fail("凭证不符，神尊未应"));
        return ResponseEntity.ok(wrap(auctionService.create(af, req)));
    }

    @PostMapping("/bid")
    public ResponseEntity<Map<String, Object>> bid(@RequestBody AuctionRequest req) {
        AvatarFoundation af = requireUser(req.getName(), req.getSpell());
        if (af == null) return ResponseEntity.status(401).body(ApiResult.fail("凭证不符，神尊未应"));
        return ResponseEntity.ok(wrap(auctionService.bid(af, req.getListingId(), req.getAmount())));
    }

    @PostMapping("/buy")
    public ResponseEntity<Map<String, Object>> buy(@RequestBody AuctionRequest req) {
        AvatarFoundation af = requireUser(req.getName(), req.getSpell());
        if (af == null) return ResponseEntity.status(401).body(ApiResult.fail("凭证不符，神尊未应"));
        return ResponseEntity.ok(wrap(auctionService.buyNow(af, req.getListingId())));
    }

    @PostMapping("/cancel")
    public ResponseEntity<Map<String, Object>> cancel(@RequestBody AuctionRequest req) {
        AvatarFoundation af = requireUser(req.getName(), req.getSpell());
        if (af == null) return ResponseEntity.status(401).body(ApiResult.fail("凭证不符，神尊未应"));
        return ResponseEntity.ok(wrap(auctionService.cancel(af, req.getListingId())));
    }

    /** 服务结果之上补 ok:true；业务失败时服务返回的 ok:false 会覆盖 */
    private static Map<String, Object> wrap(Map<String, Object> result) {
        Map<String, Object> r = ApiResult.ok();
        r.putAll(result);
        return r;
    }
}

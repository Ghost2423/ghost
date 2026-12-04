// 沧元界 API 封装（经 Vite 代理转发到 Spring Boot 后端 http://127.0.0.1:8125）
// 后端返回结构与旧版一致：{ok:true,...} / {ok:false,msg:'...'}

const NET_FAIL = { ok: false, msg: '无法连接元界数据库（后端未启动？）' }

async function request(url, options) {
  try {
    const res = await fetch(url, options)
    // 非 2xx 也尝试解析 JSON（后端错误同样返回 {ok:false,msg}）
    const text = await res.text()
    let data
    try {
      data = JSON.parse(text)
    } catch (e) {
      return { ok: false, msg: '后端返回异常（HTTP ' + res.status + '）' }
    }
    // 后台接口 403 = 管理员凭证失效（权限被撤销 / 密码被改）→ 通知控制台退回登录
    if (res.status === 403 && url.indexOf('/api/admin') === 0) {
      window.dispatchEvent(new CustomEvent('cy-admin-auth-fail', { detail: data.msg || '管理员权限已失效' }))
    }
    // 后台写操作成功 → 广播「数据库已变更」，首页/其它视图据此重新拉数据，
    // 保证后台改完的东西不只是存进库，界面上也立刻是最新值
    if (data && data.ok === true && url.indexOf('/api/admin/') === 0
        && options && options.method === 'POST'
        && /\/(save|update|edit|delete|status|permission)(\/|$)/.test(url)) {
      window.dispatchEvent(new CustomEvent('cy-admin-data-changed', { detail: url }))
    }
    return data
  } catch (e) {
    return NET_FAIL
  }
}

/** 觉醒（登录）：POST /api/login {name, spell} -> {ok, avatar} */
export function loginAvatar(name, spell) {
  return request('/api/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, spell })
  })
}

/** 查询神尊根基：GET /api/avatar?name=xx -> {ok, avatar} */
export function fetchAvatar(name) {
  return request('/api/avatar?name=' + encodeURIComponent(name))
}

/** 锻造神尊根基（注册）：POST /api/forge */
export function forgeAvatar(payload) {
  return request('/api/forge', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  })
}

/** 元界检索（预留后端接口）：POST /api/search {keyword} -> {ok, results:[...]} */
export function searchCangyuan(keyword) {
  return request('/api/search', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ keyword })
  })
}

/** 首页图鉴全量（神尊/功法/妖魔/秘境）：GET /api/codex -> {ok, items:[...]} */
export function fetchCodex() {
  return request('/api/codex')
}

/** 首页展示配置（展示框/元界动态/站点文案/热门标签）：GET /api/home/config */
export function fetchHomeConfig() {
  return request('/api/home/config')
}

/* =============================================================
 * 后台管理系统 API（仅 permission=0 管理员可用）
 * cred 为当前管理员凭证 {name, spell}，每个接口均由后端校验
 * ============================================================= */

/** 管理员登录：POST /api/admin/login {name, spell} -> {ok, admin} */
export function adminLogin(name, spell) {
  return request('/api/admin/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, spell })
  })
}

/** 用户列表：POST /api/admin/users -> {ok, users:[...]} */
export function fetchAdminUsers(cred) {
  return request('/api/admin/users', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(cred)
  })
}

/** 注册账号记录：POST /api/admin/register/records -> {ok, records:[...]}（每次注册一条，删用户仍保留） */
export function fetchRegisterRecords(cred) {
  return request('/api/admin/register/records', jsonPost(cred))
}

/** 变更用户权限：POST /api/admin/permission {name, spell, target_id, permission} */
export function updatePermission(cred, targetId, permission) {
  return request('/api/admin/permission', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...cred, target_id: targetId, permission })
  })
}

/** 删除用户：POST /api/admin/delete {name, spell, target_id} */
export function deleteAdminUser(cred, targetId) {
  return request('/api/admin/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...cred, target_id: targetId })
  })
}

/* =============================================================
 * 后台管理系统 · 首页数据管理 API
 * 覆盖首页展示的全部内容：图鉴 / 核心界域展示框 / 元界动态 / 站点文案
 * ============================================================= */

/** 概览统计：POST /api/admin/overview */
export function fetchAdminOverview(cred) {
  return request('/api/admin/overview', jsonPost(cred))
}

/** 操作日志：POST /api/admin/logs */
export function fetchAdminLogs(cred) {
  return request('/api/admin/logs', jsonPost(cred))
}

/**
 * 图鉴列表（分页）：POST /api/admin/codex/list
 * @param {object} opts {category, keyword, status, page, pageSize}
 *   status: null=不限，1=仅上架，0=仅下架
 * @returns {ok, items, total, page, page_size, pages, counts, counts_all}
 */
export function fetchAdminCodex(cred, opts = {}) {
  const { category = '', keyword = '', status = null, page = 1, pageSize = 20 } = opts
  // 后端 Jackson 全局 SNAKE_CASE，分页字段需以 page_size 传
  return request('/api/admin/codex/list',
    jsonPost({ ...cred, category, keyword, status, page, page_size: pageSize }))
}

/** 图鉴新增/修改：POST /api/admin/codex/save {name, spell, item} */
export function saveAdminCodex(cred, item) {
  return request('/api/admin/codex/save', jsonPost({ ...cred, item }))
}

/** 图鉴上架/下架：POST /api/admin/codex/status {name, spell, id, status} */
export function toggleAdminCodex(cred, id, status) {
  return request('/api/admin/codex/status', jsonPost({ ...cred, id, status }))
}

/** 图鉴批量上架/下架：POST /api/admin/codex/status/batch {name, spell, ids, status} */
export function batchAdminCodexStatus(cred, ids, status) {
  return request('/api/admin/codex/status/batch', jsonPost({ ...cred, ids, status }))
}

/** 图鉴删除：POST /api/admin/codex/delete {name, spell, id} */
export function deleteAdminCodex(cred, id) {
  return request('/api/admin/codex/delete', jsonPost({ ...cred, id }))
}

/** 核心界域展示框列表：POST /api/admin/section/list */
export function fetchAdminSections(cred) {
  return request('/api/admin/section/list', jsonPost(cred))
}

/** 展示框保存：POST /api/admin/section/save {name, spell, item} */
export function saveAdminSection(cred, item) {
  return request('/api/admin/section/save', jsonPost({ ...cred, item }))
}

/** 展示框删除：POST /api/admin/section/delete */
export function deleteAdminSection(cred, id) {
  return request('/api/admin/section/delete', jsonPost({ ...cred, id }))
}

/** 元界动态列表：POST /api/admin/news/list */
export function fetchAdminNews(cred) {
  return request('/api/admin/news/list', jsonPost(cred))
}

/** 元界动态保存：POST /api/admin/news/save {name, spell, item} */
export function saveAdminNews(cred, item) {
  return request('/api/admin/news/save', jsonPost({ ...cred, item }))
}

/** 元界动态删除：POST /api/admin/news/delete */
export function deleteAdminNews(cred, id) {
  return request('/api/admin/news/delete', jsonPost({ ...cred, id }))
}

/** 站点文案列表：POST /api/admin/setting/list */
export function fetchAdminSettings(cred) {
  return request('/api/admin/setting/list', jsonPost(cred))
}

/** 站点文案保存：POST /api/admin/setting/save {name, spell, settings:{k:v}} */
export function saveAdminSettings(cred, settings) {
  return request('/api/admin/setting/save', jsonPost({ ...cred, settings }))
}

/* =============================================================
 * 论道论坛 API（读接口游客可用；写接口以 {name, spell} 校验身份）
 * ============================================================= */

/** 帖子列表：POST /api/forum/posts {category, keyword, sort, page, page_size, name} */
export function fetchForumPosts(opts = {}) {
  return request('/api/forum/posts', jsonPost({
    category: opts.category || '',
    keyword: opts.keyword || '',
    sort: opts.sort || 'latest',
    page: opts.page || 1,
    page_size: opts.pageSize || 8,
    name: opts.viewer || ''
  }))
}

/** 帖子详情（含回帖，阅卷数 +1）：GET /api/forum/post?id=&viewer= */
export function fetchForumPost(id, viewer = '') {
  return request('/api/forum/post?id=' + id + '&viewer=' + encodeURIComponent(viewer || ''))
}

/** 论坛总览统计：GET /api/forum/stats */
export function fetchForumStats() {
  return request('/api/forum/stats')
}

/** 开坛立论：POST /api/forum/post/create */
export function createForumPost(cred, item) {
  return request('/api/forum/post/create', jsonPost({ ...cred, ...item }))
}

/** 回帖：POST /api/forum/reply/create */
export function createForumReply(cred, postId, content) {
  return request('/api/forum/reply/create', jsonPost({ ...cred, post_id: postId, content }))
}

/** 共鸣（点赞）切换：POST /api/forum/like/toggle */
export function toggleForumLike(cred, postId) {
  return request('/api/forum/like/toggle', jsonPost({ ...cred, post_id: postId }))
}

/** 撤下论题（作者或管理员）：POST /api/forum/post/delete */
export function deleteForumPost(cred, postId) {
  return request('/api/forum/post/delete', jsonPost({ ...cred, post_id: postId }))
}

/** 后台 · 论道帖列表（含已隐藏）：POST /api/admin/forum/list */
export function fetchAdminForum(cred, opts = {}) {
  return request('/api/admin/forum/list', jsonPost({
    ...cred, keyword: opts.keyword || '', page: opts.page || 1, page_size: opts.pageSize || 20
  }))
}

/** 后台 · 置顶 / 屏蔽 / 恢复：POST /api/admin/forum/update */
export function updateAdminForum(cred, id, patch) {
  return request('/api/admin/forum/update', jsonPost({ ...cred, id, ...patch }))
}

/** 后台 · 查看某帖全部回帖：POST /api/admin/forum/replies */
export function fetchAdminForumReplies(cred, postId) {
  return request('/api/admin/forum/replies', jsonPost({ ...cred, post_id: postId }))
}

/** 后台 · 隐藏回帖：POST /api/admin/forum/reply/delete */
export function deleteAdminForumReply(cred, replyId) {
  return request('/api/admin/forum/reply/delete', jsonPost({ ...cred, reply_id: replyId }))
}

/* =============================================================
 * 后台 · 数据编辑（所有改动真实写入 MySQL，并同步其它关联表）
 * ============================================================= */

/** 编辑用户资料：POST /api/admin/user/update {name, spell, target_id, item} */
export function updateAdminUser(cred, targetId, item) {
  return request('/api/admin/user/update', jsonPost({ ...cred, target_id: targetId, item }))
}

/** 修炼数据列表：POST /api/admin/cultivation/list -> {ok, list:[{user_id,deity_name,realm,power,copper,title,initialized}]} */
export function fetchAdminCultivations(cred) {
  return request('/api/admin/cultivation/list', jsonPost(cred))
}

/**
 * 编辑修炼数据：POST /api/admin/cultivation/update
 * targetAll=true 作用于全部账号；否则用 targetId 指定单个账号。
 * item 可含 realm / power / copper / title（只传要改的字段）。
 */
export function updateAdminCultivation(cred, targetId, targetAll, item) {
  return request('/api/admin/cultivation/update', jsonPost({
    ...cred, target_id: targetId, target_all: !!targetAll, item
  }))
}

/** 批量编辑全部账号资料：POST /api/admin/user/batch-update {name, spell, item}（仅地域/权限/心魔誓约/简介） */
export function batchUpdateAdminUsers(cred, item) {
  return request('/api/admin/user/batch-update', jsonPost({ ...cred, item }))
}

/** 编辑注册记录：POST /api/admin/register/update {name, spell, id, item}（同步用户主表与论坛作者） */
export function updateRegisterRecord(cred, id, item) {
  return request('/api/admin/register/update', jsonPost({ ...cred, id, item }))
}

/** 编辑论题：POST /api/admin/forum/edit {name, spell, id, item} */
export function editAdminForumPost(cred, id, item) {
  return request('/api/admin/forum/edit', jsonPost({ ...cred, id, item }))
}

/** 编辑回帖：POST /api/admin/forum/reply/edit {name, spell, reply_id, item} */
export function editAdminForumReply(cred, replyId, item) {
  return request('/api/admin/forum/reply/edit', jsonPost({ ...cred, reply_id: replyId, item }))
}

/** 统一 JSON POST 构造 */
function jsonPost(body) {
  return {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }
}

/* =============================================================
 * 修炼系统 API（神尊力 / 铜币 / 境界突破 / 秘境 / 切磋 / 功法阁）
 * cred 为当前用户凭证 {name, spell}，写操作均由后端校验
 * ============================================================= */

/** 修炼状态总览：GET /api/cultivation/status?name=xx -> {ok, cultivation} */
export function fetchCultivation(name) {
  return request('/api/cultivation/status?name=' + encodeURIComponent(name))
}

/** 进入秘境修炼：POST /api/cultivation/secret {name, spell} */
export function secretTraining(cred) {
  return request('/api/cultivation/secret', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...cred })
  })
}

/** 切磋：POST /api/cultivation/spar {name, spell, target}（双方各得神尊力与铜币） */
export function sparWith(cred, target) {
  return request('/api/cultivation/spar', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...cred, target })
  })
}

/** 购买功法：POST /api/cultivation/buy {name, spell, gongfa} */
export function buyGongfa(cred, gongfa) {
  return request('/api/cultivation/buy', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...cred, gongfa })
  })
}

/** 突破境界：POST /api/cultivation/break {name, spell} */
export function breakthroughRealm(cred) {
  return request('/api/cultivation/break', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ...cred })
  })
}

/** 已浏览卡片标识列表：GET /api/cultivation/viewed-cards?name=xx -> {ok, card_keys} */
export function fetchViewedCards(name) {
  return request('/api/cultivation/viewed-cards?name=' + encodeURIComponent(name))
}

/** 首页卡片首阅奖励：POST /api/cultivation/view-card {name, spell, card_key, card_name} */
export function viewCard(cred, cardKey, cardName) {
  return request('/api/cultivation/view-card', jsonPost({
    ...cred, card_key: cardKey, card_name: cardName
  }))
}

/** 每日签到：POST /api/cultivation/check-in {name, spell}（每天一次，基础 +50 铜币） */
export function dailyCheckIn(cred) {
  return request('/api/cultivation/check-in', jsonPost({ ...cred }))
}

/* =============================================================
 * 太虚弈局（桌游）API（掷骰走格，获得铜币与神尊力）
 * ============================================================= */

/** 桌游状态总览：GET /api/boardgame/status?name=xx -> {ok, boardgame} */
export function fetchBoardGame(name) {
  return request('/api/boardgame/status?name=' + encodeURIComponent(name))
}

/** 历史战绩：GET /api/boardgame/history?name=xx -> {ok, history} */
export function fetchBoardGameHistory(name) {
  return request('/api/boardgame/history?name=' + encodeURIComponent(name))
}

/** 开局：POST /api/boardgame/start {name, spell}（扣报名费） */
export function startBoardGame(cred) {
  return request('/api/boardgame/start', jsonPost({ ...cred }))
}

/** 飞行棋行棋：POST /api/boardgame/roll {name, spell, plane_index}（结算收益入库） */
export function rollBoardGame(cred, planeIndex) {
  return request('/api/boardgame/roll', jsonPost({ ...cred, plane_index: planeIndex }))
}

/** 排行榜：GET /api/boardgame/rank -> {ok, by_wins, by_copper, by_pvp} */
export function fetchBoardGameRank() {
  return request('/api/boardgame/rank')
}

/* =============================================================
 * 万宝阁拍卖行 API（上架费 / 出价 / 一口价 / 撤拍均校验 name+spell）
 * ============================================================= */

/** 拍品列表：GET /api/auction/items?category=&keyword=&sort=&viewer= */
export function fetchAuctionItems(opts = {}) {
  const q = new URLSearchParams()
  if (opts.category) q.set('category', opts.category)
  if (opts.keyword) q.set('keyword', opts.keyword)
  if (opts.sort) q.set('sort', opts.sort)
  if (opts.viewer) q.set('viewer', opts.viewer)
  return request('/api/auction/items' + (q.toString() ? '?' + q.toString() : ''))
}

/** 拍品详情（含出价记录）：GET /api/auction/item?id=&viewer= */
export function fetchAuctionItem(id, viewer = '') {
  return request('/api/auction/item?id=' + encodeURIComponent(id) + '&viewer=' + encodeURIComponent(viewer || ''))
}

/** 我的拍卖：POST /api/auction/my {name, spell}（个人数据需凭证） */
export function fetchAuctionMine(cred) {
  return request('/api/auction/my', jsonPost({ ...cred }))
}

/** 上架拍品：POST /api/auction/create */
export function createAuctionListing(cred, item) {
  return request('/api/auction/create', jsonPost({ ...cred, ...item }))
}

/** 出价：POST /api/auction/bid */
export function bidAuctionListing(cred, listingId, amount) {
  return request('/api/auction/bid', jsonPost({ ...cred, listing_id: listingId, amount }))
}

/** 一口价成交：POST /api/auction/buy */
export function buyAuctionListing(cred, listingId) {
  return request('/api/auction/buy', jsonPost({ ...cred, listing_id: listingId }))
}

/** 撤拍：POST /api/auction/cancel */
export function cancelAuctionListing(cred, listingId) {
  return request('/api/auction/cancel', jsonPost({ ...cred, listing_id: listingId }))
}

/* ===== 道具 ===== */
/** 道具背包与图鉴：GET /api/boardgame/items?name=xx */
export function fetchBoardItems(name) {
  return request('/api/boardgame/items?name=' + encodeURIComponent(name))
}
/** 使用道具：POST /api/boardgame/use-item {name, spell, item_key, match_id?} */
export function useBoardItem(payload) {
  return request('/api/boardgame/use-item', jsonPost(payload))
}

/* ===== PVP 擂台 ===== */
/** PVP 状态总览：GET /api/boardgame/pvp/status?name=xx */
export function fetchPvpStatus(name) {
  return request('/api/boardgame/pvp/status?name=' + encodeURIComponent(name))
}
/** 可应战列表：GET /api/boardgame/pvp/list?name=xx */
export function fetchPvpList(name) {
  return request('/api/boardgame/pvp/list?name=' + encodeURIComponent(name))
}
/** 发起挑战：POST /api/boardgame/pvp/create */
export function createPvp(payload) {
  return request('/api/boardgame/pvp/create', jsonPost(payload))
}
/** 应战：POST /api/boardgame/pvp/accept */
export function acceptPvp(payload) {
  return request('/api/boardgame/pvp/accept', jsonPost(payload))
}
/** PVP 掷骰：POST /api/boardgame/pvp/roll */
export function rollPvp(payload) {
  return request('/api/boardgame/pvp/roll', jsonPost(payload))
}

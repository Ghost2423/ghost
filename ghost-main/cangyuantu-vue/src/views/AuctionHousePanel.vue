<template>
  <div class="auction" ref="root">
    <PageBackdrop :src="backdrop" />
    <div class="embers"><i v-for="(e, i) in embers" :key="i" :style="e"></i></div>

    <!-- ===== 顶栏 ===== -->
    <header class="nav">
      <div class="nav-inner">
        <div class="brand" @click="$emit('go-home')">
          <div class="seal">宝</div>
          <div class="brand-txt"><b>万宝阁</b><span>AUCTION HOUSE · 元界</span></div>
        </div>
        <nav class="crumbs">
          <a @click="$emit('go-home')">首页</a><span class="sep">›</span><span class="cur">拍卖行</span>
        </nav>
        <div class="nav-right">
          <span class="who" v-if="avatar">
            <i>{{ displayName.slice(0, 1) }}</i>{{ displayName }}
            <em class="gold">◉ {{ copper }}</em>
          </span>
          <button class="back" @click="$emit('go-home')">‹ 返回首页</button>
        </div>
      </div>
    </header>

    <!-- ===== 阁首 ===== -->
    <section class="banner">
      <div class="banner-in">
        <div class="banner-txt">
          <span class="badge">❖ 元界至宝 · 价高者得</span>
          <h1>万 宝 阁</h1>
          <p>神兵功法、灵丹秘宝，皆入此阁。出价即封存铜币，价高者得，落后原路奉还。</p>
          <div class="banner-stats">
            <div><b>{{ stats.active ?? '—' }}</b><span>在拍</span></div>
            <div><b>{{ stats.sold ?? '—' }}</b><span>成交</span></div>
            <div><b>{{ stats.bids ?? '—' }}</b><span>出价</span></div>
            <div class="gold"><b>◉ {{ copper }}</b><span>我的铜币</span></div>
          </div>
        </div>
        <div class="banner-ops">
          <button class="compose-big" @click="openCreate">
            <span class="cb-ico">⚒</span>
            <span class="cb-txt">开 拍 上 架</span>
            <small>上架费 {{ listingFee }} 铜币 · 成交抽佣 5%</small>
          </button>
          <button class="mine-big" @click="openMine">◈ 我的拍卖</button>
        </div>
      </div>
    </section>

    <main class="layout">
      <!-- 左栏 -->
      <aside class="side">
        <div class="side-card">
          <div class="sc-head"><span>◉</span><h3>我的资财</h3></div>
          <div class="wallet">
            <b>{{ copper }}</b><span>铜币</span>
            <em>可用于出价与一口价</em>
          </div>
          <div class="wallet-ops">
            <button @click="openCreate">上架拍品</button>
            <button @click="openMine">我的记录</button>
          </div>
        </div>
        <div class="side-card">
          <div class="sc-head"><span>✦</span><h3>阁规</h3></div>
          <ul class="rules">
            <li>一 · 上架缴纳 {{ listingFee }} 铜币，无人出价撤拍可退</li>
            <li>二 · 出价即暂存铜币，被超越后原路退回</li>
            <li>三 · 不可为自己的拍品出价</li>
            <li>四 · 到期最高价成交，卖家收九五成</li>
            <li>五 · 一口价可直接成交，立即结算</li>
          </ul>
        </div>
        <div class="side-card">
          <div class="sc-head"><span>◇</span><h3>品阶</h3></div>
          <div class="qualities">
            <span v-for="q in qualityList" :key="q" :style="{ '--c': qualityColor[q] }">
              <i></i>{{ q }}
            </span>
          </div>
        </div>
      </aside>

      <!-- 内容区 -->
      <div class="content">
        <!-- 列表 -->
        <template v-if="!activeItem">
          <div class="toolbar">
            <div class="tabs">
              <button v-for="c in categories" :key="c" :class="{ on: category === c }" @click="pickCategory(c)">{{ c }}</button>
            </div>
            <div class="tools">
              <div class="search">
                <span>⌕</span>
                <input v-model="keyword" type="text" maxlength="40" placeholder="检索拍品 / 卖家…"
                       @keyup.enter="doSearch" />
                <button @click="doSearch">检索</button>
              </div>
              <select v-model="sort" class="sort" @change="loadItems">
                <option value="latest">最新上架</option>
                <option value="ending">即将结束</option>
                <option value="hot">竞价最热</option>
                <option value="high">价格最高</option>
                <option value="low">价格最低</option>
              </select>
              <button class="refresh" :disabled="loading" @click="reload">↻</button>
            </div>
          </div>

          <div class="list-head">
            <span>共 <b>{{ items.length }}</b> 件在拍之物</span>
            <span class="lh-tip">点击拍品入阁查看详情与出价</span>
          </div>

          <div v-if="loading && !items.length" class="state"><div class="state-mark">◇</div><p>正在开启万宝阁…</p></div>
          <div v-else-if="!items.length" class="state">
            <div class="state-mark">◇</div>
            <p>此间暂无在拍之物，何不上架一件？</p>
            <button class="state-btn" @click="openCreate">开 拍 上 架</button>
          </div>

          <div class="grid">
            <article v-for="it in items" :key="it.id" class="lot" :style="{ '--c': qualityColor[it.quality] || '#e9c46a' }"
                     @click="openDetail(it)">
              <div class="lot-media">
                <span class="lot-glyph">{{ glyphOf(it.category) }}</span>
                <span class="lot-quality">{{ it.quality }}</span>
                <span class="lot-countdown" :class="{ urgent: leftSeconds(it) <= 3600 }">{{ fmtLeft(it) }}</span>
              </div>
              <div class="lot-body">
                <div class="lot-top">
                  <span class="lot-cat">{{ it.category }}</span>
                  <span class="lot-fans" v-if="it.is_highest">✓ 我出价最高</span>
                  <span class="lot-fans mine" v-else-if="it.is_mine">我的拍品</span>
                </div>
                <h3>{{ it.item_name }}</h3>
                <p class="lot-desc">{{ it.description || '此物尚无详述，入阁一观便知。' }}</p>
                <div class="lot-price">
                  <div><span>当前价</span><b>◉ {{ it.current_price }}</b></div>
                  <div class="lot-buy" v-if="it.buy_now_price"><span>一口价</span><b>◉ {{ it.buy_now_price }}</b></div>
                </div>
                <div class="lot-foot">
                  <span>{{ it.bid_count }} 次出价 · {{ it.seller_name }}</span>
                  <button @click.stop="openDetail(it)">入 阁 ›</button>
                </div>
              </div>
            </article>
          </div>
        </template>

        <!-- 详情 -->
        <template v-else>
          <div class="detail-top">
            <button class="detail-back" @click="backToList">‹ 返回拍品列表</button>
            <span class="detail-crumb">{{ activeItem.category }} / 第 {{ activeItem.id }} 号拍品</span>
          </div>

          <article class="detail-card" :style="{ '--c': qualityColor[activeItem.quality] || '#e9c46a' }">
            <div class="dc-media"><span>{{ glyphOf(activeItem.category) }}</span></div>
            <div class="dc-info">
              <div class="dc-tags">
                <span class="quality">{{ activeItem.quality }}</span>
                <span class="cat">{{ activeItem.category }}</span>
                <span class="hot" v-if="activeItem.is_highest">✓ 我出价最高</span>
                <span class="hot mine" v-else-if="activeItem.is_mine">我的拍品</span>
              </div>
              <h2>{{ activeItem.item_name }}</h2>
              <p class="dc-desc">{{ activeItem.description || '此物尚无详述。' }}</p>
              <div class="dc-meta">
                <span>卖家：<b>{{ activeItem.seller_name }}</b></span>
                <span>起拍 ◉ {{ activeItem.start_price }}</span>
                <span>加价 ◉ {{ activeItem.min_increment }}</span>
                <span>出价 {{ activeItem.bid_count }} 次</span>
              </div>
              <div class="dc-price">
                <div><span>当前最高价</span><b>◉ {{ activeItem.current_price }}</b></div>
                <div class="dc-timer" :class="{ urgent: leftSeconds(activeItem) <= 3600 }">
                  <span>距结束</span><b>{{ fmtLeft(activeItem) }}</b>
                </div>
              </div>
              <div class="dc-owner" v-if="activeItem.highest_bidder_name">
                最高出价者：<b>{{ activeItem.highest_bidder_name }}</b>
              </div>
              <div class="dc-owner" v-else>尚无出价，静待有缘人</div>
            </div>
          </article>

          <section class="bid-zone">
            <div class="bz-head"><span>⚔</span><h3>参与竞拍</h3><em>我的铜币 ◉ {{ copper }}</em></div>
            <template v-if="activeItem.status === 'active' && !activeItem.is_mine">
              <div class="bid-form">
                <div class="bid-input">
                  <label>出价（铜币）</label>
                  <input v-model.number="bidAmount" type="number" :min="activeItem.next_bid" step="1" />
                  <small>最低出价 ◉ {{ activeItem.next_bid }}</small>
                </div>
                <div class="quick">
                  <button v-for="n in [1, 5, 10]" :key="n" @click="quickBid(n)">+{{ n }} 档</button>
                </div>
                <button class="bid-btn" :disabled="busy || leftSeconds(activeItem) <= 0" @click="doBid">出 价</button>
                <button class="buy-btn" v-if="activeItem.buy_now_price"
                        :disabled="busy || leftSeconds(activeItem) <= 0" @click="doBuy">
                  一口价 ◉ {{ activeItem.buy_now_price }}
                </button>
              </div>
              <p class="bid-tip">出价后铜币即刻暂存，若被他人超越将自动退回；成交时由卖家收取出价金额（扣除 5% 阁费）。</p>
            </template>
            <div v-else class="bid-closed">
              {{ activeItem.is_mine ? '这是你上架的拍品，不可为自己出价' : '此拍品已结束' }}
              <button v-if="activeItem.is_mine && activeItem.status === 'active'" @click="doCancel">撤下此拍品</button>
            </div>
          </section>

          <section class="history">
            <div class="hz-head"><span>❖</span><h3>出价记录</h3><em>共 {{ bids.length }} 条</em></div>
            <div v-if="!bids.length" class="state small"><p>尚无出价，抢先开价？</p></div>
            <div v-for="(b, i) in bids" :key="b.id" class="bid-row" :class="{ mine: b.is_mine }">
              <span class="br-rank">{{ i + 1 }}</span>
              <b>{{ b.bidder_name }}</b>
              <span class="br-amount">◉ {{ b.amount }}</span>
              <span class="br-time">{{ fmtTime(b.created_at) }}</span>
              <span class="br-tag" v-if="i === 0">最高</span>
            </div>
          </section>
        </template>
      </div>
    </main>

    <!-- ===== 上架弹窗 ===== -->
    <transition name="fade">
      <div class="modal" v-if="createOpen" @click.self="createOpen = false">
        <div class="modal-card">
          <button class="modal-x" @click="createOpen = false">✕</button>
          <div class="modal-badge">⚒ 万宝阁 · 上架拍品</div>
          <h3>开 拍 上 架</h3>
          <p class="modal-tip">缴纳 {{ listingFee }} 铜币上架费，拍品将在阁中展示至拍卖结束。</p>
          <form @submit.prevent="doCreate">
            <div class="field">
              <label>拍品名号</label>
              <input v-model.trim="form.item_name" maxlength="60" placeholder="如：九霄雷法残卷" required />
            </div>
            <div class="row2">
              <div class="field">
                <label>分类</label>
                <select v-model="form.category">
                  <option v-for="c in categories.filter(x => x !== '全部')" :key="c" :value="c">{{ c }}</option>
                </select>
              </div>
              <div class="field">
                <label>品阶</label>
                <select v-model="form.quality">
                  <option v-for="q in qualityList" :key="q" :value="q">{{ q }}</option>
                </select>
              </div>
            </div>
            <div class="field">
              <label>拍品描述</label>
              <textarea v-model.trim="form.description" maxlength="300" rows="3" placeholder="写明来历、功效与品相…"></textarea>
            </div>
            <div class="row3">
              <div class="field">
                <label>起拍价</label>
                <input v-model.number="form.start_price" type="number" min="1" required />
              </div>
              <div class="field">
                <label>一口价（可不填）</label>
                <input v-model.number="form.buy_now_price" type="number" min="1" placeholder="留空则不设" />
              </div>
              <div class="field">
                <label>最小加价</label>
                <input v-model.number="form.min_increment" type="number" min="1" required />
              </div>
            </div>
            <div class="field">
              <label>拍卖时长</label>
              <select v-model.number="form.duration_hours">
                <option :value="1">1 小时</option>
                <option :value="6">6 小时</option>
                <option :value="24">24 小时</option>
                <option :value="72">3 天</option>
                <option :value="168">7 天</option>
              </select>
            </div>
            <div class="modal-foot">
              <span>上架费 ◉ {{ listingFee }} · 我的铜币 ◉ {{ copper }}</span>
              <button type="submit" :disabled="busy">{{ busy ? '上架中…' : '确 认 上 架' }}</button>
            </div>
          </form>
        </div>
      </div>
    </transition>

    <!-- ===== 我的拍卖弹窗 ===== -->
    <transition name="fade">
      <div class="modal" v-if="mineOpen" @click.self="mineOpen = false">
        <div class="modal-card wide">
          <button class="modal-x" @click="mineOpen = false">✕</button>
          <div class="modal-badge">◈ 万宝阁 · 我的记录</div>
          <h3>我 的 拍 卖</h3>
          <div class="mine-grid">
            <div>
              <h4>我上架的（{{ myListings.length }}）</h4>
              <div v-if="!myListings.length" class="mine-empty">尚无上架记录</div>
              <div v-for="l in myListings" :key="l.id" class="mine-row" @click="openFromMine(l)">
                <b>{{ l.item_name }}</b>
                <span>◉ {{ l.current_price }} · {{ statusText(l.status) }}</span>
              </div>
            </div>
            <div>
              <h4>我出价的（{{ myBids.length }}）</h4>
              <div v-if="!myBids.length" class="mine-empty">尚无出价记录</div>
              <div v-for="b in myBids" :key="b.id" class="mine-row">
                <b>{{ b.item_name }}</b>
                <span>◉ {{ b.amount }} · {{ statusText(b.status) }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </transition>

    <div class="toast" :class="{ show: toastShow }">{{ toastMsg }}</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import PageBackdrop from '../components/PageBackdrop.vue'
import { pageImages } from '../utils/images'
import {
  fetchAuctionItems, fetchAuctionItem, fetchAuctionMine,
  createAuctionListing, bidAuctionListing, buyAuctionListing, cancelAuctionListing
} from '../api'

const props = defineProps({ avatar: { type: Object, default: null } })
const emit = defineEmits(['go-home'])

const backdrop = pageImages.auction
const root = ref(null)
const displayName = computed(() => {
  const a = props.avatar || {}
  return a.myth_name || a.deity_name || '道友'
})
const viewer = computed(() => (props.avatar && !props.avatar.isGuest) ? (props.avatar.deity_name || '') : '')
function cred() { return { name: viewer.value, spell: (props.avatar && props.avatar.spell) || '' } }

/* ===== 氛围粒子 ===== */
const palette = ['#e9c46a', '#2dd4bf', '#ffffff']
const embers = Array.from({ length: 20 }, () => {
  const c = palette[Math.floor(Math.random() * palette.length)]
  const size = 2 + Math.random() * 3
  return {
    left: (Math.random() * 100).toFixed(2) + '%',
    background: c, boxShadow: `0 0 8px ${c}`,
    width: size + 'px', height: size + 'px',
    animation: `rise linear infinite ${(8 + Math.random() * 8).toFixed(2)}s ${(-Math.random() * 10).toFixed(2)}s`
  }
})

/* ===== 基础数据 ===== */
const categories = ref(['全部', '神兵', '功法', '灵丹', '材料', '秘宝', '其他'])
const qualityList = ['凡品', '灵品', '玄品', '仙品', '神品']
const qualityColor = { 凡品: '#94a3b8', 灵品: '#2dd4bf', 玄品: '#60a5fa', 仙品: '#a78bfa', 神品: '#e9c46a' }
const categoryGlyph = { 神兵: '⚔', 功法: '✧', 灵丹: '❖', 材料: '◇', 秘宝: '✦', 其他: '◈' }
function glyphOf(c) { return categoryGlyph[c] || '◈' }
function statusText(s) { return { active: '拍卖中', sold: '已成交', ended: '流拍', cancelled: '已撤拍' }[s] || s }

const items = ref([])
const stats = ref({})
const loading = ref(false)
const busy = ref(false)
const category = ref('全部')
const keyword = ref('')
const sort = ref('latest')
const copper = ref(0)
const listingFee = ref(20)

const activeItem = ref(null)
const bids = ref([])
const bidAmount = ref(0)

const myListings = ref([])
const myBids = ref([])
const mineOpen = ref(false)
const createOpen = ref(false)
const form = ref(blankForm())
function blankForm() {
  return { item_name: '', category: '神兵', quality: '凡品', description: '',
    start_price: 100, buy_now_price: null, min_increment: 10, duration_hours: 24 }
}

/* ===== 数据加载 ===== */
async function loadItems() {
  loading.value = true
  const d = await fetchAuctionItems({ category: category.value, keyword: keyword.value.trim(), sort: sort.value, viewer: viewer.value })
  loading.value = false
  if (d && d.ok) {
    items.value = Array.isArray(d.items) ? d.items : []
    stats.value = d.stats || {}
    if (Array.isArray(d.categories) && d.categories.length) {
      categories.value = ['全部', ...d.categories.filter(c => c !== '全部')]
    }
    if (d.stats && d.stats.listing_fee != null) listingFee.value = d.stats.listing_fee
  } else {
    toast((d && d.msg) || '拍品列表加载失败')
  }
}

async function loadMine() {
  if (!viewer.value) return
  const d = await fetchAuctionMine(cred())
  if (d && d.ok) {
    myListings.value = d.listings || []
    myBids.value = d.bids || []
    copper.value = d.copper != null ? d.copper : copper.value
  }
}

function reload() { loadItems(); loadMine() }
function pickCategory(c) { category.value = c; loadItems() }
function doSearch() { loadItems() }

async function openDetail(it) {
  if (!it || it.id == null) return
  const d = await fetchAuctionItem(it.id, viewer.value)
  if (!d || !d.ok || !d.item) { toast((d && d.msg) || '拍品详情加载失败'); return }
  activeItem.value = d.item
  bids.value = d.bids || []
  bidAmount.value = d.item.next_bid || d.item.current_price
}
function backToList() { activeItem.value = null; bids.value = []; loadItems(); loadMine() }
function openFromMine(l) { mineOpen.value = false; activeItem.value = null; openDetail(l) }

async function openCreate() {
  form.value = blankForm()
  await loadMine()
  createOpen.value = true
}
async function doCreate() {
  const f = form.value
  if (!f.item_name) { toast('请填写拍品名号'); return }
  if (!(f.start_price > 0)) { toast('起拍价须大于 0'); return }
  if (f.buy_now_price != null && f.buy_now_price !== '' && !(f.buy_now_price > f.start_price)) {
    toast('一口价须高于起拍价'); return
  }
  busy.value = true
  const d = await createAuctionListing(cred(), {
    item_name: f.item_name, category: f.category, quality: f.quality,
    description: f.description, start_price: f.start_price,
    buy_now_price: (f.buy_now_price === '' || f.buy_now_price == null) ? null : f.buy_now_price,
    min_increment: f.min_increment, duration_hours: f.duration_hours
  })
  busy.value = false
  if (d && d.ok) {
    createOpen.value = false
    toast(d.msg || '拍品上架成功')
    await reload()
    if (d.item) openDetail(d.item)
  } else toast((d && d.msg) || '上架失败')
}

async function doBid() {
  const it = activeItem.value
  if (!it || busy.value) return
  const amount = Number(bidAmount.value)
  if (!Number.isFinite(amount) || amount < (it.next_bid || 0)) {
    toast('出价不得低于 ' + (it.next_bid || 0) + ' 铜币'); return
  }
  busy.value = true
  const d = await bidAuctionListing(cred(), it.id, amount)
  busy.value = false
  if (d && d.ok) {
    toast(d.msg || '出价成功')
    if (d.item) activeItem.value = d.item
    bidAmount.value = (d.item && d.item.next_bid) || amount + (it.min_increment || 1)
    await Promise.all([loadItems(), loadMine(), refreshDetail(it.id)])
  } else toast((d && d.msg) || '出价失败')
}

async function refreshDetail(id) {
  const d = await fetchAuctionItem(id, viewer.value)
  if (d && d.ok) { activeItem.value = d.item; bids.value = d.bids || [] }
}

function quickBid(n) {
  const it = activeItem.value
  if (!it) return
  bidAmount.value = (it.next_bid || it.current_price) + (it.min_increment || 1) * (n - 1)
}

async function doBuy() {
  const it = activeItem.value
  if (!it || busy.value) return
  if (!window.confirm('确定以 ' + it.buy_now_price + ' 铜币一口价拿下「' + it.item_name + '」？')) return
  busy.value = true
  const d = await buyAuctionListing(cred(), it.id)
  busy.value = false
  if (d && d.ok) {
    toast(d.msg || '一口价成交')
    if (d.item) activeItem.value = d.item
    await Promise.all([loadItems(), loadMine(), refreshDetail(it.id)])
  } else toast((d && d.msg) || '成交失败')
}

async function doCancel() {
  const it = activeItem.value
  if (!it || busy.value) return
  if (!window.confirm('确定撤下「' + it.item_name + '」？暂存铜币将退回。')) return
  busy.value = true
  const d = await cancelAuctionListing(cred(), it.id)
  busy.value = false
  if (d && d.ok) {
    toast(d.msg || '已撤拍')
    await reload()
    backToList()
  } else toast((d && d.msg) || '撤拍失败')
}

async function openMine() { await loadMine(); mineOpen.value = true }

/* ===== 倒计时 ===== */
const nowTick = ref(Date.now())
let timer = null
onMounted(() => { timer = setInterval(() => { nowTick.value = Date.now() }, 1000); reload() })
onBeforeUnmount(() => { if (timer) clearInterval(timer); if (toastTimer) clearTimeout(toastTimer) })

function parseTime(it) {
  if (!it) return 0
  // 后端额外下发毫秒时间戳，避免浏览器与服务器时区不一致导致倒计时偏差
  if (it.ends_at_ts) return Number(it.ends_at_ts)
  const s = it.ends_at || it
  const str = String(s).replace(' ', 'T')
  const t = new Date(str).getTime()
  return Number.isFinite(t) ? t : 0
}
function leftSeconds(it) {
  if (!it || !it.ends_at) return 0
  return Math.max(0, Math.floor((parseTime(it) - nowTick.value) / 1000))
}
function fmtLeft(it) {
  const s = leftSeconds(it)
  if (s <= 0) return '已结束'
  const d = Math.floor(s / 86400)
  const h = Math.floor((s % 86400) / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = s % 60
  const pad = n => String(n).padStart(2, '0')
  return (d > 0 ? d + '天 ' : '') + pad(h) + ':' + pad(m) + ':' + pad(sec)
}
function fmtTime(s) {
  if (!s) return ''
  return String(s).slice(5, 16)
}

/* ===== toast ===== */
const toastMsg = ref('')
const toastShow = ref(false)
let toastTimer = null
function toast(msg) {
  toastMsg.value = msg
  toastShow.value = true
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toastShow.value = false }, 2400)
}
</script>

<style scoped>
.auction{position:fixed;inset:0;overflow-y:auto;overflow-x:hidden;
  background:radial-gradient(120% 80% at 85% 0%,rgba(233,196,106,.10),transparent 55%),
    radial-gradient(100% 90% at 10% 100%,rgba(45,212,191,.08),transparent 55%),
    linear-gradient(180deg,var(--ink2),var(--ink) 70%);color:var(--text)}
.embers{position:fixed;inset:0;pointer-events:none;z-index:0;overflow:hidden}
.embers i{position:absolute;bottom:-10px;border-radius:50%;opacity:0}
@keyframes rise{0%{transform:translateY(0) scale(1);opacity:0}10%{opacity:.9}90%{opacity:.5}
  100%{transform:translateY(-105vh) scale(.4);opacity:0}}

/* 顶栏 */
.nav{position:sticky;top:0;z-index:30;background:linear-gradient(180deg,rgba(7,11,22,.94),rgba(7,11,22,.66));
  backdrop-filter:blur(14px);border-bottom:1px solid var(--line);box-shadow:0 8px 30px rgba(0,0,0,.4)}
.nav-inner{max-width:1240px;margin:0 auto;display:flex;align-items:center;gap:18px;padding:14px 26px}
.brand{display:flex;align-items:center;gap:12px;cursor:pointer;flex-shrink:0}
.seal{width:42px;height:42px;border-radius:11px;display:grid;place-items:center;font-weight:900;
  color:#1a1206;font-size:21px;background:linear-gradient(135deg,#e9c46a,#f7f3e8);
  box-shadow:0 0 22px rgba(233,196,106,.45)}
.brand-txt b{font-size:18px;letter-spacing:4px;font-weight:900;display:block}
.brand-txt span{font-size:10px;color:var(--muted);letter-spacing:.5px}
.crumbs{display:flex;align-items:center;gap:10px;font-size:13px;letter-spacing:1px;flex:1}
.crumbs a{color:var(--muted);cursor:pointer}.crumbs a:hover{color:var(--jade)}
.crumbs .sep{color:var(--muted)}.crumbs .cur{color:var(--gold)}
.nav-right{display:flex;align-items:center;gap:14px;flex-shrink:0}
.who{display:flex;align-items:center;gap:8px;font-size:13px;letter-spacing:1px;color:var(--text)}
.who i{width:28px;height:28px;border-radius:50%;display:grid;place-items:center;font-style:normal;
  font-weight:900;color:#1a1206;background:linear-gradient(135deg,var(--gold),#f7f3e8)}
.who em{font-style:normal;font-size:12px}.who em.gold{color:var(--gold)}
.back{padding:7px 14px;border:1px solid var(--line);border-radius:999px;background:none;color:var(--muted);
  cursor:pointer;font-family:inherit;font-size:12px;letter-spacing:2px;transition:.15s}
.back:hover{color:var(--gold);border-color:var(--gold)}

/* 阁首 */
.banner{max-width:1240px;margin:0 auto;padding:54px 26px 12px;position:relative;z-index:2}
.banner-in{display:flex;align-items:center;justify-content:space-between;gap:30px;flex-wrap:wrap}
.badge{display:inline-block;font-size:12px;letter-spacing:5px;color:var(--gold);
  border:1px solid rgba(233,196,106,.4);border-radius:999px;padding:6px 16px;background:rgba(233,196,106,.08)}
.banner h1{font-family:"ZCOOL XiaoWei","Noto Serif SC",serif;font-size:52px;line-height:1.15;
  letter-spacing:10px;margin:16px 0 10px;background:linear-gradient(90deg,#e9c46a,#fff,#2dd4bf,#e9c46a);
  background-size:220% auto;-webkit-background-clip:text;background-clip:text;color:transparent;
  filter:drop-shadow(0 0 22px rgba(233,196,106,.35));animation:shine 5s linear infinite}
@keyframes shine{to{background-position:220% center}}
.banner p{color:#c7d4e8;font-size:14px;line-height:1.9;letter-spacing:.5px;max-width:600px}
.banner-stats{display:flex;gap:28px;margin-top:22px}
.banner-stats div{display:flex;flex-direction:column;gap:4px;min-width:70px}
.banner-stats b{font-size:21px;font-weight:900;color:var(--text)}
.banner-stats span{font-size:11px;color:var(--muted);letter-spacing:2px}
.banner-stats .gold b,.banner-stats .gold span{color:var(--gold)}
.banner-ops{display:flex;flex-direction:column;gap:12px;align-items:stretch}
.compose-big{width:230px;padding:20px 18px;border:1px solid rgba(233,196,106,.6);border-radius:18px;
  cursor:pointer;font-family:inherit;color:#1a1206;background:linear-gradient(135deg,#e9c46a,#f7e6b8);
  box-shadow:0 16px 40px rgba(233,196,106,.3);transition:.18s}
.compose-big:hover{transform:translateY(-3px);box-shadow:0 22px 50px rgba(233,196,106,.45)}
.cb-ico{font-size:24px;display:block}.cb-txt{font-size:20px;font-weight:900;letter-spacing:6px;display:block;margin:4px 0}
.compose-big small{font-size:11px;opacity:.75;letter-spacing:.5px}
.mine-big{width:230px;padding:10px;border:1px solid rgba(45,212,191,.45);border-radius:12px;
  background:rgba(45,212,191,.1);color:var(--jade);cursor:pointer;font-family:inherit;
  font-size:13px;letter-spacing:3px;transition:.15s}
.mine-big:hover{background:rgba(45,212,191,.2)}

/* 布局 */
.layout{max-width:1240px;margin:0 auto;padding:24px 26px 70px;display:grid;grid-template-columns:236px 1fr;gap:22px;position:relative;z-index:2}
.side{display:flex;flex-direction:column;gap:16px}
.side-card{padding:18px;border-radius:16px;background:var(--glass);border:1px solid rgba(255,255,255,.1);
  backdrop-filter:blur(12px);box-shadow:0 14px 36px rgba(0,0,0,.35)}
.sc-head{display:flex;align-items:center;gap:10px;margin-bottom:14px}
.sc-head span{color:var(--gold);font-size:18px;text-shadow:0 0 12px var(--gold)}
.sc-head h3{font-size:16px;letter-spacing:3px;font-family:"ZCOOL XiaoWei","Noto Serif SC",serif}
.wallet{display:flex;align-items:baseline;gap:8px;flex-wrap:wrap;padding:12px 0;border-bottom:1px solid var(--line)}
.wallet b{font-size:30px;font-weight:900;color:var(--gold);text-shadow:0 0 16px rgba(233,196,106,.4)}
.wallet span{font-size:12px;color:var(--muted);letter-spacing:2px}
.wallet em{width:100%;font-style:normal;font-size:11px;color:var(--muted);margin-top:4px}
.wallet-ops{display:flex;gap:8px;margin-top:12px}
.wallet-ops button{flex:1;padding:8px 4px;border:1px solid var(--line);border-radius:9px;background:rgba(255,255,255,.04);
  color:var(--text);cursor:pointer;font-family:inherit;font-size:12px;letter-spacing:1px;transition:.15s}
.wallet-ops button:hover{border-color:var(--gold);color:var(--gold)}
.rules{list-style:none;padding:0;margin:0;display:flex;flex-direction:column;gap:9px}
.rules li{font-size:12px;color:#aebdd3;line-height:1.7;padding-left:10px;border-left:2px solid rgba(233,196,106,.35)}
.qualities{display:flex;flex-wrap:wrap;gap:8px}
.qualities span{display:flex;align-items:center;gap:6px;font-size:12px;color:var(--muted);letter-spacing:1px}
.qualities i{width:8px;height:8px;border-radius:50%;background:var(--c);box-shadow:0 0 8px var(--c)}

/* 工具栏 */
.toolbar{display:flex;align-items:center;justify-content:space-between;gap:14px;flex-wrap:wrap;margin-bottom:16px}
.tabs{display:flex;gap:6px;flex-wrap:wrap}
.tabs button{padding:7px 14px;border:1px solid var(--line);border-radius:999px;background:rgba(255,255,255,.03);
  color:var(--muted);cursor:pointer;font-family:inherit;font-size:13px;letter-spacing:1px;transition:.15s}
.tabs button:hover{color:var(--text);border-color:var(--jade)}
.tabs button.on{color:#04130f;border-color:transparent;background:linear-gradient(135deg,var(--jade),#5eead4);font-weight:700}
.tools{display:flex;align-items:center;gap:8px}
.search{display:flex;align-items:center;gap:6px;padding:5px 5px 5px 12px;border:1px solid var(--line);
  border-radius:999px;background:rgba(7,11,22,.6)}
.search span{color:var(--jade);font-size:16px}
.search input{width:150px;background:none;border:none;outline:none;color:var(--text);font-family:inherit;font-size:12px}
.search button{padding:6px 12px;border:none;border-radius:999px;background:var(--jade);color:#04130f;
  cursor:pointer;font-family:inherit;font-size:12px;letter-spacing:1px}
.sort,.refresh{height:34px;border:1px solid var(--line);border-radius:999px;background:rgba(7,11,22,.6);
  color:var(--text);font-family:inherit;font-size:12px;padding:0 12px;cursor:pointer}
.refresh{width:36px;padding:0;font-size:16px}
.list-head{display:flex;justify-content:space-between;align-items:center;padding-bottom:12px;margin-bottom:16px;
  border-bottom:1px solid var(--line);font-size:13px;color:var(--muted);letter-spacing:1px}
.list-head b{color:var(--gold);font-size:16px}.lh-tip{font-size:12px}

/* 拍品卡片 */
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:16px}
.lot{position:relative;border-radius:17px;overflow:hidden;cursor:pointer;background:var(--glass);
  border:1px solid rgba(255,255,255,.1);backdrop-filter:blur(12px);
  box-shadow:0 16px 40px rgba(0,0,0,.4);transition:.2s}
.lot:hover{transform:translateY(-5px);border-color:var(--c);
  box-shadow:0 24px 56px rgba(0,0,0,.55),0 0 28px color-mix(in srgb,var(--c) 30%,transparent)}
.lot-media{height:112px;display:grid;place-items:center;position:relative;
  background:radial-gradient(circle at 50% 40%,color-mix(in srgb,var(--c) 26%,transparent),rgba(7,11,22,.85) 70%)}
.lot-glyph{font-size:44px;color:var(--c);text-shadow:0 0 24px var(--c)}
.lot-quality{position:absolute;left:12px;top:12px;padding:3px 10px;border-radius:999px;font-size:11px;
  letter-spacing:1px;color:var(--c);background:color-mix(in srgb,var(--c) 14%,rgba(7,11,22,.7));
  border:1px solid color-mix(in srgb,var(--c) 45%,transparent)}
.lot-countdown{position:absolute;right:12px;top:12px;padding:3px 9px;border-radius:8px;font-size:11px;
  color:var(--jade);background:rgba(7,11,22,.75);border:1px solid rgba(45,212,191,.3)}
.lot-countdown.urgent{color:#ef4454;border-color:rgba(239,68,84,.5)}
.lot-body{padding:15px 17px 17px}
.lot-top{display:flex;align-items:center;justify-content:space-between;margin-bottom:8px}
.lot-cat{font-size:11px;letter-spacing:2px;color:var(--muted)}
.lot-fans{font-size:10px;color:var(--jade);letter-spacing:.5px}
.lot-fans.mine{color:var(--gold)}
.lot h3{font-size:18px;font-weight:900;letter-spacing:2px;margin-bottom:8px;
  font-family:"ZCOOL XiaoWei","Noto Serif SC",serif;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.lot-desc{font-size:12px;color:var(--muted);line-height:1.7;min-height:40px;
  display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
.lot-price{display:flex;justify-content:space-between;align-items:center;gap:8px;margin:12px 0;
  padding:10px 12px;border-radius:10px;background:rgba(0,0,0,.25)}
.lot-price div{display:flex;flex-direction:column;gap:3px}
.lot-price span{font-size:10px;color:var(--muted);letter-spacing:1px}
.lot-price b{font-size:17px;color:var(--gold)}
.lot-price .lot-buy{text-align:right}.lot-price .lot-buy b{font-size:14px;color:var(--jade)}
.lot-foot{display:flex;justify-content:space-between;align-items:center;gap:8px}
.lot-foot span{font-size:11px;color:var(--muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.lot-foot button{background:none;border:none;color:var(--c);cursor:pointer;font-family:inherit;
  font-size:12px;letter-spacing:2px;flex-shrink:0}

/* 详情 */
.detail-top{display:flex;align-items:center;gap:14px;margin-bottom:14px}
.detail-back{padding:7px 14px;border:1px solid var(--line);border-radius:999px;background:none;color:var(--muted);
  cursor:pointer;font-family:inherit;font-size:12px;letter-spacing:1px}
.detail-back:hover{color:var(--gold);border-color:var(--gold)}
.detail-crumb{font-size:12px;color:var(--muted);letter-spacing:1px}
.detail-card{display:grid;grid-template-columns:250px 1fr;gap:22px;padding:20px;border-radius:18px;
  background:var(--glass);border:1px solid color-mix(in srgb,var(--c) 40%,transparent);
  box-shadow:0 20px 50px rgba(0,0,0,.5)}
.dc-media{border-radius:14px;display:grid;place-items:center;min-height:220px;
  background:radial-gradient(circle at 50% 45%,color-mix(in srgb,var(--c) 30%,transparent),rgba(7,11,22,.9) 70%)}
.dc-media span{font-size:86px;color:var(--c);text-shadow:0 0 36px var(--c)}
.dc-tags{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px}
.dc-tags span{font-size:11px;padding:4px 10px;border-radius:999px;letter-spacing:1px;color:var(--muted);
  border:1px solid var(--line);background:rgba(255,255,255,.04)}
.dc-tags .quality{color:var(--c);border-color:color-mix(in srgb,var(--c) 50%,transparent)}
.dc-tags .hot{color:var(--jade);border-color:rgba(45,212,191,.45)}
.dc-tags .hot.mine{color:var(--gold);border-color:rgba(233,196,106,.45)}
.dc-info h2{font-size:27px;letter-spacing:4px;font-weight:900;margin-bottom:10px;
  font-family:"ZCOOL XiaoWei","Noto Serif SC",serif}
.dc-desc{font-size:13px;color:#cbd5e1;line-height:1.9;min-height:48px}
.dc-meta{display:flex;flex-wrap:wrap;gap:14px;margin:14px 0;font-size:12px;color:var(--muted);letter-spacing:.5px}
.dc-meta b{color:var(--text)}
.dc-price{display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;
  padding:14px 16px;border-radius:12px;background:rgba(0,0,0,.28)}
.dc-price div{display:flex;flex-direction:column;gap:4px}
.dc-price span{font-size:11px;color:var(--muted);letter-spacing:2px}
.dc-price b{font-size:25px;color:var(--gold)}
.dc-timer{text-align:right}.dc-timer b{font-size:20px;color:var(--jade)}
.dc-timer.urgent b{color:#ef4454}
.dc-owner{margin-top:12px;font-size:12px;color:var(--muted);letter-spacing:1px}
.dc-owner b{color:var(--jade)}

/* 竞拍 */
.bid-zone,.history{margin-top:18px;padding:18px;border-radius:16px;background:var(--glass);
  border:1px solid rgba(255,255,255,.1);backdrop-filter:blur(12px)}
.bz-head,.hz-head{display:flex;align-items:center;gap:10px;margin-bottom:14px}
.bz-head span,.hz-head span{color:var(--gold);font-size:18px}
.bz-head h3,.hz-head h3{font-size:16px;letter-spacing:3px;font-family:"ZCOOL XiaoWei","Noto Serif SC",serif}
.bz-head em,.hz-head em{margin-left:auto;font-style:normal;font-size:12px;color:var(--gold)}
.bid-form{display:flex;align-items:flex-end;gap:12px;flex-wrap:wrap}
.bid-input{display:flex;flex-direction:column;gap:5px}
.bid-input label{font-size:11px;color:var(--muted);letter-spacing:1px}
.bid-input input{width:140px;padding:9px 12px;border-radius:9px;border:1px solid var(--line);
  background:rgba(7,11,22,.7);color:var(--text);font-family:inherit;font-size:15px;outline:none}
.bid-input input:focus{border-color:var(--jade)}
.bid-input small{font-size:11px;color:var(--jade)}
.quick{display:flex;gap:6px;padding-bottom:2px}
.quick button{padding:8px 10px;border:1px solid var(--line);border-radius:8px;background:rgba(255,255,255,.04);
  color:var(--muted);cursor:pointer;font-family:inherit;font-size:12px}
.quick button:hover{color:var(--jade);border-color:var(--jade)}
.bid-btn,.buy-btn{padding:10px 22px;border:none;border-radius:9px;cursor:pointer;font-family:inherit;
  font-size:14px;font-weight:700;letter-spacing:3px;color:#04130f;
  background:linear-gradient(135deg,var(--jade),#5eead4);box-shadow:0 8px 24px rgba(45,212,191,.3)}
.buy-btn{background:linear-gradient(135deg,var(--gold),#f7e6b8);color:#1a1206;
  box-shadow:0 8px 24px rgba(233,196,106,.3)}
.bid-btn:disabled,.buy-btn:disabled{opacity:.5;cursor:not-allowed}
.bid-tip{font-size:11px;color:var(--muted);line-height:1.8;margin:12px 0 0}
.bid-closed{font-size:13px;color:var(--muted);display:flex;align-items:center;gap:12px;flex-wrap:wrap}
.bid-closed button{padding:7px 14px;border:1px solid rgba(239,68,84,.5);border-radius:8px;background:rgba(239,68,84,.08);
  color:#ef4454;cursor:pointer;font-family:inherit;font-size:12px}
.bid-row{display:flex;align-items:center;gap:12px;padding:10px 8px;border-bottom:1px solid rgba(255,255,255,.06);font-size:12px}
.bid-row.mine{color:var(--jade)}
.br-rank{width:22px;height:22px;border-radius:6px;display:grid;place-items:center;font-size:11px;
  color:var(--muted);background:rgba(255,255,255,.06)}
.br-amount{margin-left:auto;color:var(--gold);font-weight:700;font-size:14px}
.br-time{color:var(--muted);width:96px;text-align:right}
.br-tag{padding:2px 8px;border-radius:999px;font-size:10px;color:var(--jade);
  background:rgba(45,212,191,.12);border:1px solid rgba(45,212,191,.35)}

/* 状态 */
.state{text-align:center;padding:60px 0;color:var(--muted)}
.state.small{padding:26px 0}
.state-mark{font-size:48px;color:var(--line);margin-bottom:10px}
.state p{font-size:13px;letter-spacing:1px;margin-bottom:16px}
.state-btn{padding:9px 20px;border:1px solid rgba(233,196,106,.5);border-radius:999px;
  background:rgba(233,196,106,.12);color:var(--gold);cursor:pointer;font-family:inherit;letter-spacing:2px}

/* 弹窗 */
.modal{position:fixed;inset:0;z-index:80;display:grid;place-items:center;padding:24px;
  background:rgba(4,7,14,.7);backdrop-filter:blur(6px)}
.modal-card{position:relative;width:100%;max-width:520px;max-height:90vh;overflow-y:auto;padding:28px 30px 26px;
  border-radius:20px;background:linear-gradient(160deg,rgba(14,22,42,.98),rgba(7,11,22,.98));
  border:1px solid rgba(233,196,106,.4);box-shadow:0 30px 80px rgba(0,0,0,.65)}
.modal-card.wide{max-width:700px}
.modal-x{position:absolute;top:14px;right:16px;width:30px;height:30px;border-radius:50%;border:1px solid var(--line);
  background:rgba(7,11,22,.7);color:#fff;cursor:pointer;font-size:13px}
.modal-x:hover{color:#ef4454;border-color:#ef4454}
.modal-badge{display:inline-block;font-size:11px;letter-spacing:3px;color:var(--gold);
  padding:4px 12px;border-radius:999px;background:rgba(233,196,106,.1);border:1px solid rgba(233,196,106,.35)}
.modal-card h3{font-size:24px;letter-spacing:5px;margin:12px 0 6px;
  font-family:"ZCOOL XiaoWei","Noto Serif SC",serif}
.modal-tip{font-size:12px;color:var(--muted);line-height:1.7;margin-bottom:18px}
.field{display:flex;flex-direction:column;gap:6px;margin-bottom:12px;flex:1;min-width:0}
.field label{font-size:11px;color:var(--muted);letter-spacing:1px}
.field input,.field select,.field textarea{padding:9px 11px;border-radius:9px;border:1px solid var(--line);
  background:rgba(7,11,22,.7);color:var(--text);font-family:inherit;font-size:13px;outline:none;resize:vertical}
.field input:focus,.field select:focus,.field textarea:focus{border-color:var(--gold)}
.row2,.row3{display:flex;gap:12px}
.modal-foot{display:flex;justify-content:space-between;align-items:center;gap:12px;margin-top:18px;
  padding-top:16px;border-top:1px solid var(--line)}
.modal-foot span{font-size:11px;color:var(--muted)}
.modal-foot button{padding:10px 20px;border:none;border-radius:9px;cursor:pointer;font-family:inherit;
  font-size:13px;font-weight:700;letter-spacing:3px;color:#1a1206;
  background:linear-gradient(135deg,var(--gold),#f7e6b8)}
.modal-foot button:disabled{opacity:.6;cursor:wait}
.mine-grid{display:grid;grid-template-columns:1fr 1fr;gap:20px;margin-top:18px}
.mine-grid h4{font-size:14px;letter-spacing:2px;color:var(--jade);margin-bottom:12px}
.mine-empty{font-size:12px;color:var(--muted);padding:20px 0;text-align:center}
.mine-row{display:flex;justify-content:space-between;gap:10px;padding:10px;border-radius:9px;
  background:rgba(255,255,255,.04);margin-bottom:8px;cursor:pointer;font-size:12px}
.mine-row:hover{background:rgba(233,196,106,.1)}
.mine-row b{font-weight:700;color:var(--text)}
.mine-row span{color:var(--gold);white-space:nowrap}
.fade-enter-active,.fade-leave-active{transition:opacity .22s}
.fade-enter-from,.fade-leave-to{opacity:0}
.toast{position:fixed;left:50%;top:84px;transform:translateX(-50%) translateY(-20px);
  background:linear-gradient(135deg,var(--jade-deep),var(--jade));color:#04130f;
  padding:12px 22px;border-radius:12px;font-weight:700;letter-spacing:1px;opacity:0;pointer-events:none;
  transition:.3s;z-index:100;box-shadow:0 14px 40px rgba(45,212,191,.45)}
.toast.show{opacity:1;transform:translateX(-50%) translateY(0)}

@media(max-width:1000px){.layout{grid-template-columns:1fr}.side{flex-direction:row;flex-wrap:wrap}
  .side-card{flex:1;min-width:220px}}
@media(max-width:760px){.banner h1{font-size:38px;letter-spacing:6px}.banner-stats{gap:16px}
  .detail-card{grid-template-columns:1fr}.dc-media{min-height:150px}.dc-media span{font-size:60px}
  .mine-grid{grid-template-columns:1fr}.tools{width:100%;flex-wrap:wrap}.search input{width:100px}}
</style>

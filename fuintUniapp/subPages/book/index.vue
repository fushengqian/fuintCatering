<template>
  <view class="container" v-if="!isLoading">
    <view class="header">
      <view class="title">预约订座</view>
      <view class="subtitle">提前锁定餐位，到店免排队</view>
      <view class="progress"><view class="progress-item on"></view><view class="progress-item on"></view><view class="progress-item"></view><view class="progress-item"></view></view>
    </view>

    <!-- 选择门店 -->
    <view class="card">
      <view class="card-title"><text>选择门店</text><text class="card-extra">共 {{ storeList.length }} 家</text></view>
      <view class="no-book" v-if="storeList.length === 0">暂无开放预约的门店</view>
      <view
        class="store"
        v-for="store in storeList"
        :key="store.id"
        :class="{ sel: store.id === storeId }"
        @click="onPickStore(store)"
      >
        <view class="store-top">
          <text class="store-name">{{ store.name }}</text>
          <text class="pill" :class="store.enabled ? 'ok' : 'warn'">{{ store.enabled ? '可预约' : '暂未开放' }}</text>
        </view>
        <view class="store-meta">{{ store.address }} · {{ store.hours }}</view>
      </view>
    </view>

    <!-- 用餐日期 -->
    <view class="card">
      <view class="card-title"><text>用餐日期</text><text class="card-extra">可约未来 {{ rules.daysAhead || 7 }} 天</text></view>
      <scroll-view class="date-row" scroll-x>
        <view
          class="date-item"
          v-for="item in dateList"
          :key="item.date"
          :class="{ sel: item.date === date, full: !item.enabled }"
          @click="onPickDate(item)"
        >
          <view class="d1">{{ item.label }}</view>
          <view class="d2">{{ item.day }}</view>
          <view class="d3">{{ item.enabled ? '可预约' : '已满' }}</view>
        </view>
      </scroll-view>
    </view>

    <!-- 用餐人数 -->
    <view class="card">
      <view class="card-title"><text>用餐人数</text><text class="card-extra">8 人以上建议致电门店</text></view>
      <view class="counter">
        <text class="counter-label">到店人数</text>
        <view class="counter-btns">
          <view class="icon-btn" :class="{ disabled: persons <= 1 }" @click="changePersons(-1)">−</view>
          <text class="counter-val">{{ persons }} 人</text>
          <view class="icon-btn" :class="{ disabled: persons >= 10 }" @click="changePersons(1)">+</view>
        </view>
      </view>
      <view class="tip" v-if="persons > 8">超过 8 人建议致电门店或走宴请流程</view>
    </view>

    <!-- 选择时段 -->
    <view class="card" v-if="storeId > 0">
      <view class="card-title"><text>用餐时段</text><text class="card-extra">{{ date }}</text></view>
      <view class="seg">
        <view class="seg-item" :class="{ sel: period === 'lunch' }" @click="onSwitchPeriod('lunch')">午市</view>
        <view class="seg-item" :class="{ sel: period === 'dinner' }" @click="onSwitchPeriod('dinner')">晚市</view>
      </view>
      <view class="slots">
        <view
          class="slot"
          v-for="slot in currentSlots"
          :key="slot.time"
          :class="{ sel: slot.time === time, disabled: !slot.available }"
          @click="onPickSlot(slot)"
        >
          <view class="tm">{{ slot.startTime }}</view>
          <view class="left">{{ slot.available ? '余 ' + slot.left + ' 桌' : '不可订' }}</view>
        </view>
      </view>
      <view class="empty-slot" v-if="currentSlots.length === 0">该市别暂无可预约时段</view>
      <view class="tip">选择时段后系统预占库存，提交成功转为待确认单，商家确认后锁定</view>
    </view>

    <view class="footer-fixed">
      <view class="btn-item btn-item-main" :class="{ disabled: !time }" @click="handleNext">填写联系信息</view>
    </view>
  </view>
</template>

<script>
  import * as BookApi from '@/api/book'

  const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

  function fmtDate(d) {
    return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
  }

  export default {
    data() {
      return {
        isLoading: true,
        storeList: [],
        storeId: 0,
        rules: {},
        dateList: [],
        date: '',
        persons: 2,
        period: 'lunch',
        slots: [],
        time: ''
      }
    },

    computed: {
      currentSlots() {
        return (this.slots || []).filter(slot => slot.period === this.period)
      }
    },

    onLoad(options) {
      if (options.storeId) {
        this.storeId = Number(options.storeId)
      }
      this.getStoreList()
    },

    onShow() {
      if (this.storeId > 0 && this.date) {
        this.getSlots()
      }
    },

    methods: {
      // 获取可预约门店
      getStoreList() {
        const app = this
        app.isLoading = true
        BookApi.storeList({ load: false }).then(result => {
          const data = result.data || {}
          app.storeList = data.storeList || []
          if (!app.storeId || !app.storeList.some(s => s.id === app.storeId)) {
            const first = app.storeList.find(s => s.enabled) || app.storeList[0]
            app.storeId = first ? first.id : 0
          }
          app.syncRules()
          app.buildDates()
          app.isLoading = false
          if (app.storeId > 0 && app.date) {
            app.getSlots()
          }
        }).catch(() => {
          app.isLoading = false
        })
      },

      syncRules() {
        const store = this.storeList.find(s => s.id === this.storeId)
        this.rules = (store && store.rules) || {}
      },

      buildDates() {
        const days = this.rules.daysAhead || 7
        const weekDays = Array.isArray(this.rules.weekDays) ? this.rules.weekDays : []
        const list = []
        let firstEnabled = ''
        for (let i = 0; i < days; i++) {
          const d = new Date()
          d.setDate(d.getDate() + i)
          const dayOfWeek = d.getDay() === 0 ? 7 : d.getDay()
          const enabled = weekDays.length === 0 || weekDays.indexOf(dayOfWeek) >= 0
          const date = fmtDate(d)
          if (enabled && !firstEnabled) {
            firstEnabled = date
          }
          list.push({
            date: date,
            label: i === 0 ? '今天' : (i === 1 ? '明天' : WEEK[d.getDay()]),
            day: d.getDate(),
            enabled: enabled
          })
        }
        this.dateList = list
        if (!this.date || !list.some(item => item.date === this.date && item.enabled)) {
          this.date = firstEnabled || ''
        }
      },

      onPickStore(store) {
        this.storeId = store.id
        this.time = ''
        this.syncRules()
        this.buildDates()
        this.getSlots()
      },

      onPickDate(item) {
        if (!item.enabled) return
        this.date = item.date
        this.time = ''
        this.getSlots()
      },

      changePersons(n) {
        this.persons = Math.min(10, Math.max(1, this.persons + n))
        this.time = ''
        this.getSlots()
      },

      onSwitchPeriod(period) {
        this.period = period
        this.time = ''
      },

      onPickSlot(slot) {
        if (!slot.available) return
        this.time = slot.time
      },

      getSlots() {
        if (!this.storeId || !this.date) {
          this.slots = []
          return
        }
        BookApi.slots({ storeId: this.storeId, date: this.date, persons: this.persons }, { load: false })
          .then(result => {
            const data = result.data || {}
            this.slots = data.slots || []
            this.rules = data.rules || this.rules
          })
          .catch(() => {
            this.slots = []
          })
      },

      handleNext() {
        if (!this.time) {
          uni.showToast({ title: '请选择用餐时段', icon: 'none' })
          return
        }
        this.$navTo('subPages/book/submit', {
          storeId: this.storeId,
          date: this.date,
          time: this.time,
          persons: this.persons
        })
      }
    },

    onShareAppMessage() {
      return {
        title: '预约订座',
        path: '/subPages/book/index?' + this.$getShareUrlParams()
      }
    }
  }
</script>

<style lang="scss" scoped>
  .container { padding: 20rpx 24rpx 220rpx; background: #f4f5f3; min-height: 100vh; }
  .header { padding: 16rpx 8rpx 24rpx; }
  .title { font-size: 36rpx; font-weight: 600; color: #222825; }
  .subtitle { font-size: 22rpx; color: #8a938c; margin-top: 6rpx; }
  .progress { display: flex; gap: 10rpx; margin-top: 20rpx; }
  .progress-item { height: 6rpx; flex: 1; border-radius: 4rpx; background: #e3e6e1; &.on { background: #3c5a4b; } }
  .card { background: #fff; border: 1rpx solid #e3e6e1; border-radius: 14rpx; padding: 24rpx; margin-bottom: 20rpx; }
  .card-title { display: flex; justify-content: space-between; align-items: center; font-size: 26rpx; color: #5d6660; margin-bottom: 18rpx; }
  .card-extra { font-size: 22rpx; color: #8a938c; }
  .store { border: 1rpx solid #e3e6e1; border-radius: 12rpx; padding: 20rpx; margin-bottom: 14rpx; &.sel { border-color: #3c5a4b; background: #eaf0ec; } }
  .store-top { display: flex; justify-content: space-between; align-items: center; }
  .store-name { font-size: 28rpx; font-weight: 600; color: #222825; }
  .store-meta { font-size: 22rpx; color: #8a938c; margin-top: 8rpx; }
  .pill { font-size: 20rpx; padding: 4rpx 14rpx; border-radius: 20rpx; &.ok { color: #3d6b50; background: #e9f2ec; } &.warn { color: #8a6d33; background: #f7f2e6; } }
  .date-row { white-space: nowrap; }
  .date-item { display: inline-block; width: 104rpx; border: 1rpx solid #e3e6e1; border-radius: 12rpx; background: #fff; padding: 12rpx 0; text-align: center; margin-right: 12rpx; &.sel { border-color: #3c5a4b; background: #eaf0ec; } &.full { opacity: 0.5; } }
  .d1 { font-size: 20rpx; color: #8a938c; }
  .d2 { font-size: 28rpx; font-weight: 600; color: #222825; }
  .d3 { font-size: 18rpx; color: #8a938c; .sel & { color: #3c5a4b; } }
  .counter { display: flex; justify-content: space-between; align-items: center; }
  .counter-label { font-size: 26rpx; color: #222825; }
  .counter-btns { display: flex; align-items: center; gap: 24rpx; }
  .icon-btn { width: 56rpx; height: 56rpx; line-height: 52rpx; text-align: center; border: 1rpx solid #cfd4cd; border-radius: 10rpx; font-size: 32rpx; color: #222825; &.disabled { opacity: 0.35; } }
  .counter-val { font-size: 28rpx; font-weight: 600; min-width: 80rpx; text-align: center; }
  .seg { display: flex; gap: 12rpx; margin-bottom: 18rpx; }
  .seg-item { flex: 1; text-align: center; border: 1rpx solid #e3e6e1; border-radius: 12rpx; padding: 14rpx 0; font-size: 26rpx; color: #5d6660; &.sel { border-color: #3c5a4b; background: #eaf0ec; color: #222825; } }
  .slots { display: flex; flex-wrap: wrap; gap: 12rpx; }
  .slot { width: calc((100% - 24rpx) / 3); border: 1rpx solid #e3e6e1; border-radius: 12rpx; padding: 16rpx 0; text-align: center; &.sel { border-color: #3c5a4b; background: #eaf0ec; } &.disabled { background: #f8f9f7; opacity: 0.6; .tm { text-decoration: line-through; } } }
  .tm { font-size: 26rpx; font-weight: 600; color: #222825; }
  .left { font-size: 20rpx; color: #8a938c; margin-top: 4rpx; .sel & { color: #3c5a4b; } }
  .empty-slot { padding: 30rpx 0; text-align: center; font-size: 24rpx; color: #8a938c; }
  .tip { font-size: 22rpx; color: #8a938c; margin-top: 16rpx; line-height: 1.6; }
  .no-book { padding: 40rpx 0; text-align: center; color: #8a938c; font-size: 24rpx; }
  .footer-fixed { position: fixed; bottom: var(--window-bottom); left: 0; right: 0; padding: 20rpx 24rpx calc(40rpx + env(safe-area-inset-bottom)); background: #fff; border-top: 1rpx solid #e3e6e1; z-index: 11; }
  .btn-item { height: 84rpx; line-height: 84rpx; text-align: center; border-radius: 42rpx; font-size: 28rpx; color: #fff; }
  .btn-item-main { background: #3c5a4b; &.disabled { background: #cfd4cd; } }
</style>

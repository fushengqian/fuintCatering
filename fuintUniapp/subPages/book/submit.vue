<template>
  <view class="container" v-if="!isLoading">
    <!-- 预约信息确认 -->
    <view class="card" v-if="!lastOrder">
      <view class="card-title">预约信息确认</view>
      <view class="summary">
        <view class="summary-row"><text>门店</text><text class="val">{{ storeName }}</text></view>
        <view class="summary-row"><text>时间</text><text class="val">{{ bookData.date }} {{ bookData.time }}</text></view>
        <view class="summary-row"><text>人数</text><text class="val">{{ bookData.persons }} 人</text></view>
      </view>
    </view>

    <!-- 联系人表单 -->
    <view class="card" v-if="!lastOrder">
      <view class="card-title"><text>联系人</text><text class="card-extra">用于到店核验</text></view>
      <view class="field">
        <text class="label">称呼 *</text>
        <input class="input" v-model="form.contact" placeholder="如：陈先生" />
      </view>
      <view class="field">
        <text class="label">手机号 *</text>
        <input class="input" type="number" maxlength="11" v-model="form.mobile" placeholder="11 位手机号" />
      </view>
      <view class="field">
        <text class="label">特殊需求（选填）</text>
        <textarea class="textarea" v-model="form.remark" maxlength="200" placeholder="儿童椅、忌口、生日布置等" />
      </view>
      <view class="tip">取消政策：距开餐 {{ rules.cancelBeforeH || 2 }} 小时前可免费自助取消；未按时到店且未取消视为爽约。</view>
      <view class="err" v-if="errMsg">{{ errMsg }}</view>
    </view>

    <!-- 预约凭证 -->
    <view class="card ticket" v-if="lastOrder">
      <view class="ticket-icon">✓</view>
      <view class="ticket-title">{{ lastOrder.status === 'A' ? '预约已提交，等待门店确认' : '预约成功' }}</view>
      <view class="ticket-desc">到店出示核销码，服务员核验后即可入座</view>
      <view class="code">{{ lastOrder.verifyCode }}</view>
      <view class="summary">
        <view class="summary-row"><text>预约单号</text><text class="val">{{ lastOrder.id }}</text></view>
        <view class="summary-row"><text>门店</text><text class="val">{{ storeName }}</text></view>
        <view class="summary-row"><text>用餐时间</text><text class="val">{{ lastOrder.serviceDate }} {{ lastOrder.serviceTime }}</text></view>
        <view class="summary-row"><text>人数</text><text class="val">{{ lastOrder.persons }} 人</text></view>
        <view class="summary-row"><text>联系人</text><text class="val">{{ lastOrder.contact }} {{ maskMobile(lastOrder.mobile) }}</text></view>
        <view class="summary-row"><text>当前状态</text><text class="val">{{ lastOrder.statusName || '待确认' }}</text></view>
      </view>
      <view class="ticket-actions">
        <view class="btn-item" @click="onMyBook">查看我的预约</view>
        <view class="btn-item btn-item-main" @click="onAgain">再约一单</view>
      </view>
    </view>

    <view class="footer-fixed" v-if="!lastOrder">
      <view class="btn-item" @click="onBack">上一步</view>
      <view class="btn-item btn-item-main" :class="{ disabled }" @click="handleSubmit">提交预约</view>
    </view>
  </view>
</template>

<script>
  import * as BookApi from '@/api/book'

  export default {
    data() {
      return {
        isLoading: true,
        disabled: false,
        bookData: null,
        storeName: '',
        rules: {},
        errMsg: '',
        requestId: '',
        form: { contact: '', mobile: '', remark: '' },
        lastOrder: null
      }
    },

    onLoad(options) {
      this.bookData = {
        storeId: Number(options.storeId || 0),
        date: options.date || '',
        time: options.time || '',
        persons: Number(options.persons || 2)
      }
      this.requestId = 'req_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8)
      this.getStoreInfo()
    },

    methods: {
      getStoreInfo() {
        const app = this
        BookApi.storeList({ load: false }).then(result => {
          const list = (result.data || {}).storeList || []
          const store = list.find(s => s.id === app.bookData.storeId)
          app.storeName = store ? store.name : ''
          app.rules = (store && store.rules) || {}
          app.isLoading = false
        }).catch(() => {
          app.isLoading = false
        })
      },

      maskMobile(mobile) {
        if (!mobile || mobile.length < 11) return mobile || ''
        return mobile.slice(0, 3) + '****' + mobile.slice(7)
      },

      onBack() {
        uni.navigateBack()
      },

      handleSubmit() {
        const app = this
        app.errMsg = ''
        const contact = (app.form.contact || '').trim()
        const mobile = (app.form.mobile || '').trim()
        if (!contact) {
          app.errMsg = '请填写联系人称呼'
          return false
        }
        if (!/^1[3-9]\d{9}$/.test(mobile)) {
          app.errMsg = '请输入有效的 11 位手机号'
          return false
        }
        if (app.disabled) return false
        app.disabled = true
        const param = {
          storeId: app.bookData.storeId,
          date: app.bookData.date,
          time: app.bookData.time,
          persons: app.bookData.persons,
          contact: contact,
          mobile: mobile,
          remark: (app.form.remark || '').trim(),
          requestId: app.requestId
        }
        BookApi.submit(param).then(result => {
          app.lastOrder = result.data
          app.disabled = false
          uni.setStorageSync('bookOrderId', result.data.id)
        }).catch(err => {
          app.disabled = false
          const message = (err && (err.errMsg || err.message || err.result && err.result.message)) || '预约提交失败'
          app.errMsg = message
        })
      },

      onMyBook() {
        this.$navTo('subPages/book/my')
      },

      onAgain() {
        this.$navTo('subPages/book/index')
      }
    }
  }
</script>

<style lang="scss" scoped>
  .container { padding: 24rpx 24rpx 220rpx; background: #f4f5f3; min-height: 100vh; }
  .card { background: #fff; border: 1rpx solid #e3e6e1; border-radius: 14rpx; padding: 24rpx; margin-bottom: 20rpx; }
  .card-title { display: flex; justify-content: space-between; font-size: 28rpx; font-weight: 600; color: #222825; margin-bottom: 18rpx; }
  .card-extra { font-size: 22rpx; font-weight: normal; color: #8a938c; }
  .summary-row { display: flex; justify-content: space-between; font-size: 26rpx; color: #5d6660; padding: 8rpx 0; .val { color: #222825; font-weight: 500; } }
  .field { margin-bottom: 20rpx; }
  .label { display: block; font-size: 22rpx; color: #5d6660; margin-bottom: 10rpx; }
  .input { width: 100%; box-sizing: border-box; height: 88rpx; border: 1rpx solid #cfd4cd; border-radius: 10rpx; padding: 0 20rpx; font-size: 26rpx; background: #fff; }
  .textarea { width: 100%; box-sizing: border-box; height: 140rpx; border: 1rpx solid #cfd4cd; border-radius: 10rpx; padding: 16rpx 20rpx; font-size: 26rpx; background: #fff; }
  .tip { font-size: 22rpx; color: #8a938c; line-height: 1.6; margin-top: 12rpx; }
  .err { font-size: 24rpx; color: #8a4a45; margin-top: 12rpx; }
  .ticket { text-align: center; }
  .ticket-icon { width: 88rpx; height: 88rpx; line-height: 88rpx; border-radius: 50%; background: #e9f2ec; color: #3d6b50; font-size: 44rpx; margin: 10rpx auto 18rpx; }
  .ticket-title { font-size: 32rpx; font-weight: 600; color: #222825; }
  .ticket-desc { font-size: 24rpx; color: #8a938c; margin: 8rpx 0 16rpx; }
  .code { font-size: 40rpx; letter-spacing: 8rpx; font-weight: 600; background: #f8f9f7; border: 2rpx dashed #cfd4cd; border-radius: 12rpx; padding: 20rpx; margin: 16rpx 0 24rpx; color: #222825; }
  .ticket-actions { display: flex; gap: 16rpx; margin-top: 28rpx; }
  .btn-item { flex: 1; height: 80rpx; line-height: 80rpx; text-align: center; border-radius: 40rpx; font-size: 26rpx; color: #3c5a4b; border: 1rpx solid #3c5a4b; }
  .btn-item-main { background: #3c5a4b; color: #fff; &.disabled { background: #cfd4cd; border-color: #cfd4cd; } }
  .footer-fixed { position: fixed; bottom: var(--window-bottom); left: 0; right: 0; display: flex; gap: 16rpx; padding: 20rpx 24rpx calc(40rpx + env(safe-area-inset-bottom)); background: #fff; border-top: 1rpx solid #e3e6e1; z-index: 11; }
</style>

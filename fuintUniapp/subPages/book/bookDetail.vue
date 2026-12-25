<template>
  <view v-if="!isLoading && detail" class="container">
    <view class="ticket">
      <view class="ticket-icon">✓</view>
      <view class="ticket-title">{{ detail.status === 'A' ? '预约已提交，等待门店确认' : '预约凭证' }}</view>
      <view class="ticket-desc">到店出示核销码，服务员核验后即可入座</view>
      <view class="code">{{ detail.verifyCode }}</view>
      <view class="status">{{ detail.statusName }}</view>
    </view>

    <view class="card">
      <view class="card-title">预约信息</view>
      <view class="row"><text>预约单号</text><text class="val">{{ detail.id }}</text></view>
      <view class="row"><text>门店</text><text class="val">{{ detail.storeInfo ? detail.storeInfo.name : '-' }}</text></view>
      <view class="row"><text>用餐时间</text><text class="val">{{ detail.serviceDate }} {{ detail.serviceTime }}</text></view>
      <view class="row"><text>用餐人数</text><text class="val">{{ detail.persons || '-' }} 人</text></view>
      <view class="row"><text>联系人</text><text class="val">{{ detail.contact }} {{ maskMobile(detail.mobile) }}</text></view>
      <view class="row" v-if="detail.tableCode"><text>分配桌码</text><text class="val">{{ detail.tableCode }}</text></view>
      <view class="row" v-if="detail.remark"><text>特殊需求</text><text class="val">{{ detail.remark }}</text></view>
    </view>

    <view class="footer-fixed" v-if="detail.status == 'A' || detail.status == 'B' || (detail.tableId > 0 && (detail.status == 'G' || detail.status == 'E'))">
      <view class="btn-item" v-if="detail.status == 'A' || detail.status == 'B'" @click="onCancel(detail.id)">取消预约</view>
      <view class="btn-item btn-item-main" v-if="detail.tableId > 0 && (detail.status == 'B' || detail.status == 'G' || detail.status == 'E')" @click="onGoOrder">立即点餐</view>
    </view>
  </view>
</template>

<script>
  import * as BookApi from '@/api/book'

  export default {
    data() {
      return {
        myBookId: 0,
        isLoading: true,
        detail: null
      }
    },

    onLoad(options) {
      this.myBookId = options.myBookId ? options.myBookId : 0;
      this.getBookDetail();
    },

    methods: {
      maskMobile(mobile) {
        if (!mobile || mobile.length < 11) return mobile || ''
        return mobile.slice(0, 3) + '****' + mobile.slice(7)
      },

      getBookDetail() {
        const app = this
        BookApi.myBookDetail(app.myBookId).then(result => {
          app.detail = (result.data || {}).bookInfo || null
          app.isLoading = false
        }).catch(() => {
          app.isLoading = false
        })
      },

      onCancel(myBookId) {
        const app = this
        uni.showModal({
          title: "提示",
          content: "您确定要取消该预约吗?",
          success({ confirm }) {
            confirm && BookApi.cancel(myBookId).then(() => {
              app.$success("取消成功，库存已释放")
              setTimeout(() => app.getBookDetail(), 1000)
            }).catch(err => {
              const message = (err && (err.errMsg || err.message || err.result && err.result.message)) || '取消失败'
              app.$error(message)
            })
          }
        })
      },

      onGoOrder() {
        uni.setStorageSync('tableId', this.detail.tableId);
        uni.setStorageSync('bookOrderId', this.detail.id);
        this.$navTo('pages/category/index', { tableId: this.detail.tableId });
      }
    }
  }
</script>

<style lang="scss" scoped>
  .container { padding: 24rpx 24rpx 160rpx; background: #f4f5f3; min-height: 100vh; }
  .ticket, .card { background: #fff; border: 1rpx solid #e3e6e1; border-radius: 14rpx; padding: 28rpx 24rpx; margin-bottom: 20rpx; }
  .ticket { text-align: center; }
  .ticket-icon { width: 88rpx; height: 88rpx; line-height: 88rpx; border-radius: 50%; background: #e9f2ec; color: #3d6b50; font-size: 44rpx; margin: 0 auto 18rpx; }
  .ticket-title { font-size: 32rpx; font-weight: 600; color: #222825; }
  .ticket-desc { font-size: 22rpx; color: #8a938c; margin: 8rpx 0 18rpx; }
  .code { font-size: 44rpx; letter-spacing: 10rpx; font-weight: 600; background: #f8f9f7; border: 2rpx dashed #cfd4cd; border-radius: 12rpx; padding: 20rpx; color: #222825; }
  .status { margin-top: 14rpx; font-size: 24rpx; color: #3c5a4b; }
  .card-title { font-size: 28rpx; font-weight: 600; color: #222825; margin-bottom: 14rpx; }
  .row { display: flex; justify-content: space-between; font-size: 24rpx; color: #8a938c; padding: 10rpx 0; border-bottom: 1rpx solid #f4f5f3;
    .val { color: #222825; text-align: right; max-width: 70%; }
  }
  .footer-fixed { position: fixed; bottom: var(--window-bottom); left: 0; right: 0; display: flex; gap: 16rpx; padding: 20rpx 24rpx; background: #fff; border-top: 1rpx solid #e3e6e1; z-index: 11; }
  .btn-item { flex: 1; height: 80rpx; line-height: 80rpx; text-align: center; border-radius: 40rpx; font-size: 26rpx; color: #3c5a4b; border: 1rpx solid #3c5a4b; }
  .btn-item-main { background: #3c5a4b; color: #fff; }
</style>

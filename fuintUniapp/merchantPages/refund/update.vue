<template>
  <view v-if="!isLoading" class="container p-bottom">

    <!-- 顶部状态栏 -->
    <view class="detail-header dis-flex flex-y-center">
      <view class="header-backdrop">
        <image class="image" src="/static/order/refund-bg.png"></image>
      </view>
      <view class="header-inner dis-flex flex-y-center">
        <view class="status-icon">
          <!-- 已同意 / 已完成：对勾 -->
          <view v-if="statusStyle == 'done'" class="icon-tick"></view>
          <!-- 已拒绝 / 已取消：叉号 -->
          <view v-else-if="statusStyle == 'close'" class="icon-cross">
            <view class="cross-line"></view>
            <view class="cross-line cross-line--2"></view>
          </view>
          <!-- 待审核：时钟 -->
          <view v-else class="icon-clock">
            <view class="clock-hand clock-hand--hour"></view>
            <view class="clock-hand clock-hand--minute"></view>
          </view>
        </view>
        <view class="status-info flex-box">
          <text class="status-title col-f">{{ statusName }}</text>
          <text class="status-tips">{{ statusTips }}</text>
        </view>
      </view>
    </view>

    <!-- 商品详情 -->
    <view v-for="(goods, index) in detail.orderInfo.goods" :key="index" class="detail-goods b-f m-top20 dis-flex flex-dir-row" @click="onGoodsDetail(goods.goodsId)">
      <view class="left">
        <image class="goods-image" :src="goods.image"></image>
      </view>
      <view class="right dis-flex flex-box flex-dir-column flex-x-around">
        <view class="goods-name">
          <text class="twolist-hidden">{{ goods.name }}</text>
        </view>
        <view class="dis-flex col-9 f-24">
          <view class="flex-box">
            <view class="goods-props clearfix">
              <view class="goods-props-item" v-for="(props, idx) in goods.specList" :key="idx">
                <text>{{ props.specName }}</text>
              </view>
            </view>
          </view>
          <text class="t-r">×{{ goods.num }}</text>
        </view>
      </view>
    </view>

    <!-- 订单金额 -->
    <view class="detail-order b-f row-block">
      <view class="item dis-flex flex-x-end flex-y-center">
        <text class="">订单金额：</text>
        <text class="col-m">￥{{ detail.orderInfo.amount }}</text>
      </view>
    </view>

    <!-- 已退款金额 -->
    <view v-if="detail.status == 'B' && detail.type == 'A'" class="detail-order b-f row-block dis-flex flex-x-end flex-y-center">
      <text class="">已退款金额：</text>
      <text class="col-m">￥{{ detail.refundMoney }}</text>
    </view>

    <!-- 售后信息 -->
    <view class="detail-refund b-f m-top20">
      <view class="detail-refund__row dis-flex">
        <view class="text">
          <text>售后类型：</text>
        </view>
        <view class="flex-box">
          <text v-if="detail.type == RefundTypeEnum.RETURN.value">{{RefundTypeEnum.RETURN.name}}</text>
          <text v-if="detail.type == RefundTypeEnum.EXCHANGE.value">{{RefundTypeEnum.EXCHANGE.name}}</text>
        </view>
      </view>
      <view class="detail-refund__row dis-flex">
        <view class="text">
          <text>申请原因：</text>
        </view>
        <view class="flex-box">
          <text>{{ detail.remark }}</text>
        </view>
      </view>
      <view v-if="detail.imageList && detail.imageList.length > 0" class="detail-refund__row dis-flex">
        <view class="text">
          <text>申请凭证：</text>
        </view>
        <view class="image-list flex-box">
          <view class="image-preview" v-for="(item, index) in detail.imageList" :key="index">
            <image class="image" mode="aspectFill" :src="item" @click="handlePreviewImages(index)"></image>
          </view>
        </view>
      </view>
    </view>

    <!-- 售后信息 -->
    <view v-if="detail.status == RefundStatusEnum.C.key" class="detail-refund b-f m-top20">
      <view class="detail-refund__row dis-flex">
        <view class="text">
          <text class="col-m">拒绝原因：</text>
        </view>
        <view class="flex-box">
          <text>{{ detail.remark }}</text>
        </view>
      </view>
    </view>

    <!-- 商家收货地址 -->
    <view v-if="detail.status == RefundStatusEnum.B.key" class="detail-address b-f m-top20">
      <view class="detail-address__row address-title">
        <text class="col-m">退货地址</text>
      </view>
      <view class="detail-address__row address-details">
        <view class="address-details__row">
          <text>收货人名：{{ detail.address.name ? detail.address.name : '-'}}</text>
        </view>
        <view class="address-details__row">
          <text>联系电话：{{ detail.address.mobile ? detail.address.mobile : '-' }}</text>
        </view>
        <view class="address-details__row dis-flex">
          <view class="text">
            <text>详细地址：</text>
          </view>
          <view class="address flex-box">
            <text class="region" v-for="(region, idx) in detail.address.region" :key="idx">{{ region }}</text>
            <text class="detail">{{ detail.address.detail ? detail.address.detail : '-'}}</text>
          </view>
        </view>
      </view>
      <view class="detail-address__row address-tips">
        <view class="f-26 col-9">
          <text>· 未与卖家协商一致情况下，请勿寄到付或平邮</text>
        </view>
        <view class="f-26 col-9">
          <text>· 请填写真实有效物流信息</text>
        </view>
      </view>
    </view>

    <!-- 更新售后信息 -->
    <form @submit="onSubmit()">
      <view class="detail-express b-f m-top20">
        <view class="form-group dis-flex flex-y-center">
          <view class="field">状态：</view>
          <view class="flex-box">
            <picker mode="selector" :range="statusData" range-key="name" :value="selectedStatusIndex" @change="handlePickerChange">
              <view class="picker">
                <text class="picker-value">{{ statusData[selectedStatusIndex].name }}</text>
                <view class="picker-arrow"></view>
               </view>
             </picker>
          </view>
        </view>
        <view class="form-group form-group--textarea dis-flex">
          <view class="field">备注：</view>
          <view class="flex-box">
            <textarea class="textarea" v-model="remark" placeholder="请填写备注信息" placeholder-style="color:#bbb" :maxlength="500"></textarea>
          </view>
        </view>
      </view>
      <!-- 操作按钮 -->
      <view class="footer">
        <view class="btn-wrapper">
          <button class="btn-item btn-item-main btn-normal" :class="{ disabled }" formType="submit">确认更新</button>
        </view>
      </view>
    </form>

  </view>
</template>

<script>
  import { RefundStatusEnum, RefundTypeEnum } from '@/common/enum/order/refund'
  import * as RefundApi from '@/api/merchant/refund'

  export default {
    data() {
      return {
        // 枚举类
        RefundStatusEnum,
        RefundTypeEnum,
        // 正在加载
        isLoading: true,
        // 售后单ID
        refundId: null,
        // 售后单详情
        detail: {},
        statusData: RefundStatusEnum.getData(),
		selectedStatusIndex: 0,
        // 备注
        remark: '',
        // 状态
        status: '',
        // 按钮禁用
        disabled: false
      }
    },

    computed: {

      // 状态名称
      statusName() {
        const status = this.detail.status
        return status && RefundStatusEnum[status] ? RefundStatusEnum[status].name : ''
      },

      // 状态图标：pending(时钟) / done(对勾) / close(叉号)
      statusStyle() {
        const styles = { A: 'pending', B: 'done', C: 'close', D: 'close', E: 'done' }
        return styles[this.detail.status] || 'pending'
      },

      // 状态说明（商户视角）
      statusTips() {
        const tips = {
          A: '请尽快审核并处理该售后申请',
          B: '已同意售后，等待买家寄回商品',
          C: '该售后申请已被拒绝',
          D: '买家已取消售后申请',
          E: '售后已完成，退款按原支付方式退回'
        }
        return tips[this.detail.status] || ''
      }
    },

    /**
     * 生命周期函数--监听页面加载
     */
    onLoad({ refundId }) {
      // 售后单ID
      this.refundId = refundId
      // 获取页面数据
      this.getPageData()
    },

    methods: {

      // 获取页面数据
      getPageData() {
        const app = this
        app.isLoading = true
        Promise.all([app.getRefundDetail()])
          .then(result => {
            app.isLoading = false
          })
      },

      // 获取售后单详情
      getRefundDetail() {
        const app = this
        return new Promise((resolve, reject) => {
          RefundApi.detail(app.refundId)
            .then(result => {
              app.detail = result.data;
              app.remark = app.detail.remark;
              for (var key = 0; key < app.statusData.length; key++) {
                   const obj = app.statusData[key];
                   if (obj.key == app.detail.status) {
                      app.selectedStatusIndex = key;
                   }
              }
              resolve()
            })
            .catch(err => reject(err))
        })
      },

      // 跳转商品详情页
      onGoodsDetail(goodsId) {
        this.$navTo('pages/goods/detail', { goodsId })
      },

      // 凭证图片预览
      handlePreviewImages(index) {
        const { detail: { images } } = this
        const imageUrls = images.map(item => item.image_url)
        uni.previewImage({
          current: imageUrls[index],
          urls: imageUrls
        })
      },

      // 表单提交
      onSubmit() {
        const app = this
        // 判断是否重复提交
        if (app.disabled === true) return false;
        // 按钮禁用
        app.disabled = true;
        const selectedStatusObj = this.statusData[this.selectedStatusIndex];
        app.status = selectedStatusObj.key;
        // 提交到后端
        RefundApi.update({ "refundId": app.refundId, "status": app.status, "remark": app.remark })
          .then(result => {
              if (result.code == 200) {
                  app.$toast("提交成功");
                  setTimeout(() => {
                    app.disabled = false
                    uni.navigateBack()
                  }, 1500)
              } else {
                  app.$error(result.message);
                  app.disabled = false;
              }
          })
          .catch(err => app.disabled = false)
      },
      handlePickerChange(e) {
        this.selectedStatusIndex = e.detail.value
      }
    }
  }
</script>

<style lang="scss" scoped>
  // 顶部状态栏
  .detail-header {
    position: relative;
    box-sizing: border-box;
    width: 100%;
    height: 140rpx;
    padding: 0 30rpx;

    .header-backdrop {
      position: absolute;
      top: 0;
      left: 0;
      z-index: 0;

      .image {
        display: block;
        width: 750rpx;
        height: 140rpx;
      }
    }
  }

  .header-inner {
    position: relative;
    z-index: 1;
    width: 100%;
  }

  // 状态图标（纯 CSS 绘制，不依赖 iconfont 字体加载）
  .status-icon {
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 96rpx;
    height: 96rpx;
    margin-right: 24rpx;
    border-radius: 50%;
    background: rgba(255, 255, 255, .22);
  }

  // 对勾
  .icon-tick {
    width: 36rpx;
    height: 20rpx;
    margin-top: -8rpx;
    border-left: 7rpx solid #fff;
    border-bottom: 7rpx solid #fff;
    border-radius: 2rpx;
    transform: rotate(-45deg);
  }

  // 叉号
  .icon-cross {
    position: relative;
    width: 36rpx;
    height: 36rpx;
  }

  .cross-line {
    position: absolute;
    top: 50%;
    left: 0;
    width: 100%;
    height: 7rpx;
    margin-top: -3rpx;
    border-radius: 4rpx;
    background: #fff;
    transform: rotate(45deg);
  }

  .cross-line--2 {
    transform: rotate(-45deg);
  }

  // 时钟
  .icon-clock {
    position: relative;
    box-sizing: border-box;
    width: 40rpx;
    height: 40rpx;
    border: 5rpx solid #fff;
    border-radius: 50%;
  }

  .clock-hand {
    position: absolute;
    top: 50%;
    left: 50%;
    background: #fff;
    border-radius: 3rpx;
  }

  .clock-hand--hour {
    width: 5rpx;
    height: 12rpx;
    margin: -12rpx 0 0 -2rpx;
  }

  .clock-hand--minute {
    width: 10rpx;
    height: 5rpx;
    margin: -2rpx 0 0 0;
  }

  .status-info {
    display: flex;
    flex-direction: column;
  }

  .status-title {
    font-size: 36rpx;
    font-weight: bold;
    line-height: 1.3;
  }

  .status-tips {
    margin-top: 8rpx;
    font-size: 24rpx;
    line-height: 1.4;
    color: rgba(255, 255, 255, .85);
  }

  /* 商品详情 */
  .detail-goods {
    padding: 24rpx 20rpx;

    .left {
      .goods-image {
        display: block;
        width: 150rpx;
        height: 150rpx;
        border-radius: 6rpx;
      }
    }

    .right {
      padding-left: 20rpx;
    }

    .goods-props {
      margin-top: 14rpx;
      height: 40rpx;
      color: #ababab;
      font-size: 24rpx;
      overflow: hidden;

      .goods-props-item {
        display: inline-block;
        margin-right: 14rpx;
        padding: 4rpx 16rpx;
        border-radius: 12rpx;
        background-color: #F5F5F5;
        width: auto;
      }
    }
  }

  .detail-order {
    padding: 15rpx 20rpx;
    font-size: 26rpx;

    .item {
      margin-bottom: 10rpx;

      &:last-child {
        margin-bottom: 0;
      }
    }
  }

  /* 售后详情 */
  .detail-refund {
    padding: 15rpx 20rpx;
  }

  .detail-refund__row {
    margin: 20rpx 0;
  }

  /* 申请凭证 */
  .image-list {
    margin-bottom: -15rpx;

    .image-preview {
      margin: 0 15rpx 15rpx 0;
      float: left;

      .image {
        display: block;
        width: 180rpx;
        height: 180rpx;
      }

      &:nth-child(3n+0) {
        margin-right: 0;
      }
    }
  }

  /* 商家收货地址 */
  .detail-address {
    padding: 20rpx 30rpx;
  }

  .address-details {
    padding: 5rpx 0;
    border-bottom: 1px solid #eee;

    .address-details__row {
      margin: 10rpx 0;
    }
  }

  .address-tips {
    line-height: 46rpx;
  }

  .detail-address__row {
    margin: 15rpx 0;
  }

  /* 填写物流信息 */
  .detail-express {
    padding: 10rpx 30rpx;
  }

  .form-group {
    min-height: 60rpx;
    margin: 14rpx 0;

    .field {
      flex-shrink: 0;
      font-size: 28rpx;
      color: #333;
    }

    .input {
      height: 100%;
      font-size: 28rpx;
    }

    // 状态下拉：边框 + 向下箭头，明确可点击
    .picker {
      display: flex;
      align-items: center;
      justify-content: space-between;
      box-sizing: border-box;
      height: 72rpx;
      padding: 0 20rpx;
      border: 1rpx solid #e5e5e5;
      border-radius: 8rpx;
      background: #fff;
      font-size: 28rpx;
      color: #333;
    }

    .picker-value {
      flex: 1;
    }

    .picker-arrow {
      flex-shrink: 0;
      width: 16rpx;
      height: 16rpx;
      margin-top: -8rpx;
      border-right: 4rpx solid #999;
      border-bottom: 4rpx solid #999;
      transform: rotate(45deg);
    }

    // 备注：多行输入框，明显边框
    .textarea {
      box-sizing: border-box;
      display: block;
      width: 100%;
      height: 160rpx;
      padding: 16rpx 20rpx;
      border: 1rpx solid #e5e5e5;
      border-radius: 8rpx;
      background: #fff;
      font-size: 28rpx;
      line-height: 1.5;
    }
  }

  .form-group--textarea {
    align-items: flex-start;

    .field {
      padding-top: 20rpx;
    }
  }


  /* 底部操作栏 */

  .footer {
    margin-top: 60rpx;

    .btn-wrapper {
      height: 100%;
      display: flex;
      align-items: center;
      padding: 0 20rpx;
    }

    .btn-item {
      flex: 1;
      font-size: 28rpx;
      height: 80rpx;
      line-height: 80rpx;
      text-align: center;
      color: #fff;
      border-radius: 40rpx;
    }

    .btn-item-main {
      background: linear-gradient(to right, #f9211c, #ff6335);

      // 禁用按钮
      &.disabled {
        background: #ff9779;
      }
    }

  }
</style>

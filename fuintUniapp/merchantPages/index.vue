<template>
  <view v-if="!isLoading" class="container" :style="themeVars">
    <!-- 页面头部 -->
    <view class="main-header">
      <!-- 商户信息 -->
      <view v-if="isLogin" class="user-info">
        <view class="user-content">
          <view v-if="dataInfo.confirmInfo.storeInfo" class="belong">{{ dataInfo.confirmInfo.storeInfo.name }}<text class="nick-name">{{ dataInfo.confirmInfo.realName }}</text></view>
          <view v-else class="belong">{{ dataInfo.confirmInfo.merchantInfo.name }}<text class="nick-name">{{ dataInfo.confirmInfo.realName }}</text></view>
        </view>
        <view class="compare-badge header-badge" :class="diffType(dataInfo.payMoneyDiff)">
          <text class="badge-arrow">{{ diffArrow(dataInfo.payMoneyDiff) }}</text>
          <text>较昨日 {{ diffValue(dataInfo.payMoneyDiff, '元', true) }}</text>
        </view>
        <view class="amount-info">
          <view class="amount-tip">今日交易金额（元）</view>
          <view v-if="dataInfo.payMoney" class="amount-num">{{ dataInfo.payMoney.toFixed(2) }}</view>
          <view v-if="!dataInfo.payMoney" class="amount-num">0.00</view>
        </view>
      </view>
      <!-- 未登录 -->
      <view v-if="!isLogin" class="user-info" @click="handleLogin">
        <view class="user-content">
          <view class="nick-name">未登录</view>
          <view class="login-tips">点击登录账号</view>
        </view>
      </view>
      <!-- 快捷操作 -->
      <view v-if="isLogin" class="quick-actions">
        <view class="quick-item" @click="scanCodeConfirm">
          <view class="q-icon q-confirm">
            <image class="q-icon-img" src="/static/icon/saoyisao.png" mode="aspectFit"></image>
          </view>
          <view class="q-text">
            <text class="q-title">核销卡券</text>
            <text class="q-desc">扫码核销优惠券/计次卡</text>
          </view>
        </view>
        <view class="quick-item" @click="scanCodeCashier">
          <view class="q-icon q-cashier">
            <image class="q-icon-img" src="/static/icon/saoma.png" mode="aspectFit"></image>
          </view>
          <view class="q-text">
            <text class="q-title">扫码收款</text>
            <text class="q-desc">扫码向会员收取款项</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 概述 -->
    <view class="my-asset">
      <view class="asset-left flex-box dis-flex flex-x-center">
        <view class="asset-left-item" @click="onTargetMember('all')">
          <view class="item-value dis-flex flex-x-center">
            <text>{{ dataInfo.userCount }}</text>
          </view>
          <view class="item-name dis-flex flex-x-center">
            <text>总会员</text>
          </view>
        </view>
        <view class="asset-left-item" @click="onTargetMember('todayActive')">
          <view class="item-value dis-flex flex-x-center">
            <text>{{ dataInfo.todayUser ? dataInfo.todayUser : 0}}</text>
          </view>
          <view class="item-name dis-flex flex-x-center">
            <text>今日活跃</text>
          </view>
          <view class="compare-badge item-badge" :class="diffType(dataInfo.todayUserDiff)">
            <text class="badge-arrow">{{ diffArrow(dataInfo.todayUserDiff) }}</text>
            <text>{{ diffValue(dataInfo.todayUserDiff, '人') }}</text>
          </view>
        </view>
        <view class="asset-left-item" @click="onTargetOrder('today')">
          <view class="item-value dis-flex flex-x-center">
            <text>{{ dataInfo.orderCount }}</text>
          </view>
          <view class="item-name dis-flex flex-x-center">
            <text>今日订单</text>
          </view>
          <view class="compare-badge item-badge" :class="diffType(dataInfo.orderCountDiff)">
            <text class="badge-arrow">{{ diffArrow(dataInfo.orderCountDiff) }}</text>
            <text>{{ diffValue(dataInfo.orderCountDiff, '单') }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 待办操作 -->
    <view class="order-navbar">
      <view class="order-navbar-item" v-for="(item, index) in orderNavbar" :key="index" @click="handleService(item)">
        <view class="item-icon">
          <text class="iconfont" :class="[`icon-${item.icon}`]"></text>
        </view>
        <view class="item-name">{{ item.name }}</view>
        <text class="order-badge" v-if="item.count && item.count > 0">{{ item.count }}</text>
      </view>
    </view>

    <!-- 我的服务 -->
    <view class="my-service">
      <view class="service-title">我的管理</view>
      <view class="service-content clearfix">
        <block v-for="(item, index) in service" :key="index">
          <view v-if="item.type == 'link'" class="service-item" @click="handleService(item)">
            <view class="item-icon">
              <text class="iconfont" :class="[`icon-${item.icon}`]"></text>
            </view>
            <view class="item-name">{{ item.name }}</view>
          </view>
          <view v-if="item.type == 'button' && $platform == 'MP-WEIXIN'" class="service-item">
            <button class="btn-normal" :open-type="item.openType">
              <view class="item-icon">
                <text class="iconfont" :class="[`icon-${item.icon}`]"></text>
              </view>
              <view class="item-name">{{ item.name }}</view>
            </button>
          </view>
        </block>
      </view>
    </view>

  </view>
</template>

<script>
  import SettingKeyEnum from '@/common/enum/setting/Key'
  import SettingModel from '@/common/model/Setting'
  import * as MerchantApi from '@/api/merchant'
  import * as OrderApi from '@/api/order'
  import { checkLogin } from '@/utils/app'

  // 待办操作（count：待办数量，从后端统计接口获取）
  const orderNavbar = [
    { id: 'confirm', name: '核销订单', icon: 'dingdan', count: 0, url:'merchantPages/order/index?dataType=todo' },
    { id: 'refund', name: '售后审核', icon: 'daifukuan', count: 0, url:'merchantPages/refund/index?status=1' },
    { id: 'book', name: '预约管理', icon: 'daishouhuo', count: 0, url:'merchantPages/book/index' },
  ]

  /**
   * 我的服务
   * id: 标识; name: 标题名称; icon: 图标; type 类型(link和button); url: 跳转的链接
   */
  const service = [
    { id: 'addMember', name: '会员登记', icon: 'add', type: 'link', url: 'merchantPages/member/add' },
    { id: 'memberSearch', name: '会员查找', icon: 'tuandui', type: 'link', url: 'merchantPages/member/index' },
    { id: 'coupon', name: '卡券管理', icon: 'youhuiquan', type: 'link', url: 'merchantPages/coupon/list' },
    { id: 'order', name: '订单管理', icon: 'dingdan', type: 'link', url: 'merchantPages/order/index' },
    { id: 'report', name: '报表数据', icon: 'zhibozhong', type: 'link', url: 'merchantPages/data/index' },
    { id: 'refund', name: '售后订单', icon: 'shouhou', type: 'link', url: 'merchantPages/refund/index' },
    { id: 'setting', name: '商家设置', icon: 'shezhi1', type: 'link', url: 'merchantPages/setting' },
    { id: 'staff', name: '员工管理', icon: 'sy-yh', type: 'link', url: 'merchantPages/staff/index' },
    { id: 'cate', name: '商品分类', icon: 'fenlei', type: 'link', url: 'merchantPages/cate/list' },
    { id: 'goods', name: '商品管理', icon: 'menu-product', type: 'link', url: 'merchantPages/goods/list' },
  ]

  export default {
    data() {
      return {
        // 枚举类
        SettingKeyEnum,
        // 当前运行的终端 (此处并不冗余,因为微信小程序端view层无法直接读取$platform)
        $platform: this.$platform,
        // 正在加载
        isLoading: true,
        // 是否已登录
        isLogin: false,
        // 系统设置
        setting: {},
        // 当前商户数据
        dataInfo: {},
        // 账户资产
        assets: { prestore: '--', timer: '--', coupon: '--' },
        // 我的服务
        service,
        // 订单操作
        orderNavbar,
        // 当前用户待处理数量
        todoCounts: { refund: 0, book: 0, confirm: 0 }
      }
    },

    /**
     * 生命周期函数--监听页面显示
     */
    onShow(options) {
      // 判断是否已登录
      this.isLogin = checkLogin()
      // 获取页面数据
      this.getPageData()
    },

    methods: {
      // 获取页面数据
      getPageData(callback) {
        const app = this
        app.isLoading = true
        Promise.all([app.getSetting(), app.getUserInfo()])
          .then(result => {
            app.isLoading = false
            // 初始化我的服务数据
            app.initService()
            // 初始化订单操作数据
            app.initOrderTabbar()
            // 执行回调函数
            callback && callback()
          })
          .catch(err => {
            console.log('catch', err)
          })
      },

      // 初始化我的服务数据
      initService() {
        const app = this
        const newService = []
        service.forEach(item => {
          newService.push(item)
        })
        app.service = newService
      },

      // 初始化订单操作数据
      initOrderTabbar() {
        const app = this
        const newOrderNavbar = []
        orderNavbar.forEach(item => {
          if (item.hasOwnProperty('count')) {
              item.count = app.todoCounts[item.id]
          }
          newOrderNavbar.push(item)
        })
        app.orderNavbar = newOrderNavbar
      },

      // 获取设置
      getSetting() {
        const app = this
        app.setting = {}
      },

      // 获取当前用户信息
      getUserInfo() {
        const app = this
        return new Promise((resolve, reject) => {
          !app.isLogin ? resolve(null) : MerchantApi.info()
            .then(result => {
              app.dataInfo = result.data
              // 待办数量：待核销订单/待审核售后/待确认预约
              app.todoCounts = {
                confirm: Number(result.data.todoOrderCount) || 0,
                refund: Number(result.data.refundTodoCount) || 0,
                book: Number(result.data.bookTodoCount) || 0
              }
              resolve(app.dataInfo)
            })
            .catch(err => {
              if (err.result && err.result.status == 1001) {
                 app.isLogin = false
                 resolve(null)
              } else {
                 reject(err)
              }
            })
        })
      },
      
      // 扫码核销
      scanCodeConfirm() {
        const app = this
        uni.scanCode({
            success:function(res){
                app.$navTo('pages/confirm/doConfirm?code=' + res.result + '&id=0')
            }
        });
      },
      
      // 扫码收款
      scanCodeCashier() {
          const app = this
          uni.scanCode({
              success:function(res){
                  app.$navTo('pages/pay/cashier?code=' + res.result)
              }
          });
      },

      // 跳转到登录页
      handleLogin() {
        !this.isLogin && this.$navTo('pages/login/index')
      },

      // 较昨日同时段：上升 / 下降 / 持平
      diffType(value) {
        const num = Number(value) || 0
        return num > 0 ? 'is-up' : (num < 0 ? 'is-down' : 'is-flat')
      },

      // 角标箭头：上升 / 下降 / 持平
      diffArrow(value) {
        const num = Number(value) || 0
        return num > 0 ? '↑' : (num < 0 ? '↓' : '—')
      },

      // 角标数值：较昨日同时段上升或下降的具体数值
      diffValue(value, unit, isMoney) {
        const num = Number(value) || 0
        if (num === 0) return '持平'
        const text = isMoney ? Math.abs(num).toFixed(2) : Math.abs(num)
        return `${text}${unit}`
      },

      // 跳转到订单页
      onTargetOrder(item) {
        this.$navTo('merchantPages/order/index', { dataType: item.id })
      },

      // 跳转到我的积分页面
      onTargetPoints() {
        this.$navTo('merchantPages/points/log')
      },
      
      // 跳转会员列表
      onTargetMember(dataType) {
          this.$navTo('merchantPages/member/index', { dataType: dataType });
      },

      // 跳转到服务页面
      handleService({ url }) {
        console.log(url)
        this.$navTo(url)
      }
    },

    /**
     * 下拉刷新
     */
    onPullDownRefresh() {
      // 获取首页数据
      this.getPageData(() => {
        uni.stopPullDownRefresh()
      })
    }
  }
</script>

<style lang="scss" scoped>
  // 较昨日同时段对比角标（上升红 / 下降绿 / 持平灰）
  .compare-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border-radius: 100rpx;
    white-space: nowrap;
    font-size: 20rpx;
    line-height: 1.3;
    padding: 8rpx 18rpx;
    .badge-arrow {
      font-size: 20rpx;
      font-weight: bold;
      margin-right: 6rpx;
    }
    &.is-up {
      background: rgba(250, 34, 9, .1);
      color: #fa2209;
    }
    &.is-down {
      background: rgba(26, 173, 25, .12);
      color: #1aad19;
    }
    &.is-flat {
      background: rgba(153, 153, 153, .12);
      color: #999999;
    }
  }
  // 头部青底：半透明白底 + 浅色文字，放卡片右上角
  .header-badge {
    position: absolute;
    right: 16rpx;
    top: 0;
    padding: 8rpx 18rpx;
    &.is-up, &.is-down, &.is-flat {
      background: rgba(255, 255, 255, .22);
      border: 1rpx solid rgba(255, 255, 255, .28);
    }
    &.is-up { color: #ffe9a8; }
    &.is-down { color: #ffd9d9; }
    &.is-flat { color: rgba(255, 255, 255, .85); }
  }
  // 资产区：数字右上角小角标，不占布局高度
  .item-badge {
    position: absolute;
    top: 0;
    right: 6rpx;
    font-size: 18rpx;
    padding: 5rpx 12rpx;
    transform: scale(.9);
    transform-origin: right top;
    .badge-arrow { font-size: 18rpx; }
  }

  // 页面头部
  .main-header {
    position: relative;
    background: $fuint-theme;
    padding: 10rpx 10rpx 30rpx 10rpx;
    margin: 20rpx 20rpx;
    border-radius: 12rpx;
    .user-info {
      position: relative;
      display: block;
      margin-top: 1rpx;
      text-align: center;
      width: 100%;
      .user-content {
        display: block;
        margin-left: 0rpx;
        text-align: left;
        color: #ffffff;

        .belong {
          font-size: 28rpx;
          color: #fff;
          .nick-name {
            padding-left: 15rpx;
          }
        }
        .login-tips {
          margin-top: 12rpx;
          font-size: 28rpx;
        }
      }
      .amount-info {
          margin-top: 25rpx;
          color: #fff;
          display: block;
          text-align: center;
          .amount-tip {
              font-size: 28rpx;
          }
          .amount-num {
              margin-top: 10rpx;
              font-weight: bold;
              font-size: 58rpx;
          }
      }
    }

    .quick-actions {
      display: flex;
      margin-top: 30rpx;
      padding-bottom: 10rpx;

      .quick-item {
        flex: 1;
        display: flex;
        flex-direction: column;
        align-items: center;
      }

      .q-icon {
        width: 96rpx;
        height: 96rpx;
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;

        .q-icon-img {
          width: 52rpx;
          height: 52rpx;
        }
      }

      .q-confirm {
        background: #ffffff;
      }

      .q-cashier {
        background: #ffffff;
      }

      .q-text {
        display: flex;
        flex-direction: column;
        align-items: center;
        margin-top: 16rpx;

        .q-title {
          font-size: 28rpx;
          color: #fff;
          font-weight: 600;
        }

        .q-desc {
          font-size: 22rpx;
          color: rgba(255, 255, 255, 0.65);
          margin-top: 4rpx;
        }
      }
    }
  }
  // 我的资产
  .my-asset {
    display: flex;
    padding: 40rpx 0;
    box-shadow: 0 1rpx 5rpx 0px rgba(0, 0, 0, 0.05);
    border-radius: 10rpx;
    margin: 25rpx 20rpx 5rpx 20rpx;
    background: #ffffff;
    .asset-right {
      width: 200rpx;
      border-left: 1rpx solid #eee;
    }

    .asset-right-item {
      text-align: center;
      color: #545454;

      .item-icon {
        font-size: 60rpx;
      }

      .item-name {
        margin-top: 10rpx;
        background: red;
      }

      .item-name text {
        font-size: 20rpx;
      }

    }

    .asset-left-item {
      position: relative;
      text-align: center;
      color: #666;
      padding: 4px 72rpx;
      width: 33.33%;
      .item-value {
        font-size: 36rpx;
        color: #f03c3c;
        font-weight: bold;
      }

      .item-name {
        margin-top: 6rpx;
      }

      .item-name {
        font-size: 24rpx;
      }

    }

  }

  // 订单操作
  .order-navbar {
    display: flex;
    margin: 20rpx auto 20rpx auto;
    padding: 20rpx 0;
    width: 94%;
    box-shadow: 0 1rpx 5rpx 0px rgba(0, 0, 0, 0.05);
    font-size: 30rpx;
    border-radius: 10rpx;
    background: #fff;

    &-item {
      position: relative;
      width: 33.33%;

      .item-icon {
        text-align: center;
        margin: 0 auto;
        padding: 10rpx 0;
        color: #545454;
        font-size: 40rpx;
      }

      .item-name {
        font-size: 24rpx;
        color: #545454;
        text-align: center;
        margin-right: 10rpx;
      }

      .order-badge {
        position: absolute;
        top: -2rpx;
        right: 50rpx;
        font-size: 20rpx;
        font-weight: 600;
        background: #fa2209;
        text-align: center;
        line-height: 32rpx;
        color: #fff;
        border-radius: 100rpx;
        min-height: 32rpx;
        min-width: 32rpx;
        padding: 0 10rpx;
        box-sizing: border-box;
        border: 2rpx solid #fff;
        box-shadow: 0 2rpx 6rpx rgba(250, 34, 9, .25);
      }
    }
  }

  // 我的服务
  .my-service {
    margin: 22rpx auto 22rpx auto;
    padding: 20rpx 0;
    width: 94%;
    box-shadow: 0 1rpx 5rpx 0px rgba(0, 0, 0, 0.05);
    border-radius: 10rpx;
    background: #fff;

    .service-title {
      padding-left: 20rpx;
      margin-bottom: 30rpx;
      font-size: 28rpx;
    }

    .service-content {

      // margin-bottom: -30rpx;
      .service-item {
        position: relative;
        width: 25%;
        float: left;
        margin-bottom: 30rpx;

        .item-icon {
          text-align: center;
          margin: 0 auto;
          padding: 10rpx 0;
          color: #ff3800;
          font-size: 40rpx;
        }

        .item-name {
          font-size: 24rpx;
          color: #545454;
          text-align: center;
          margin-right: 10rpx;
        }

      }
    }
  }
</style>

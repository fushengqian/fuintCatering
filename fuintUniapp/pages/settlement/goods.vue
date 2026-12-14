<template>
  <view class="container p-bottom" :style="themeVars">
    <view class="flow-mode">
        <view class="mode-switch">
            <view v-for="item in availableOrderModes" :key="item.key"
                  class="mode-switch__item" :class="{ active: orderMode === item.key }"
                  @click="switchMode(item.key)">{{ item.label }}</view>
        </view>
    </view>
    <!-- 快递配送：配送地址 -->
    <view @click="onSelectAddress" v-if="orderMode === 'express'" class="flow-delivery">
      <view class="flow-delivery__detail dis-flex flex-y-center">
        <view class="detail-location dis-flex">
          <text class="iconfont icon-dingwei"></text>
        </view>
        <view class="detail-content flex-box">
          <block v-if="address">
            <view class="detail-content__title dis-flex">
              <text class="f-30">{{ address.name }}</text>
              <text class="detail-content__title-phone f-28">{{ address.mobile }}</text>
            </view>
            <view class="address-info detail-content__describe">
              <text class="region">{{ address.provinceName }}{{ address.cityName }}{{ address.regionName }}</text>
              <text class="detail">{{ address.detail }}</text>
              <text class="icon"> » </text>
            </view>
          </block>
          <block v-else>
            <view class="detail-content__describe dis-flex select-address">
              <text class="col-6">请选择配送地址 <text class="icon"> > </text></text>
            </view>
          </block>
        </view>
        <view class="detail-arrow dis-flex">
          <text class="iconfont icon-arrow-right"></text>
        </view>
      </view>
    </view>
    
    <!-- 到店（堂食/自取）：门店地址 -->
    <view v-if="orderMode !== 'express'" class="flow-delivery">
      <view class="flow-delivery__detail dis-flex flex-y-center">
        <view class="detail-location dis-flex">
           <text class="iconfont icon-dingwei"></text>
        </view>
        <view class="detail-content flex-box">
          <block>
            <view class="store">
                <view class="f-30 store-name">{{ storeInfo ? storeInfo.name : '' }}</view>
                <view class="f-30 store-phone">{{ storeInfo ? storeInfo.phone : '' }}</view>
                <text class="f-30 store-address">{{ storeInfo ? storeInfo.address : '' }}</text>
            </view>
          </block>
        </view>
        <view class="detail-arrow dis-flex">
          <text class="iconfont icon-arrow-right"></text>
        </view>
      </view>
    </view>
    
    <!-- 商品列表 -->
    <view class="m-top20">
      <view v-for="(item, index) in goodsCart" :key="index" class="checkout_list">
        <view class="flow-shopList dis-flex">
          <!-- 商品图片 -->
          <view class="flow-list-left">
            <image mode="scaleToFill" :src="item.goodsInfo.logo"></image>
          </view>
          <view class="flow-list-right flex-box">
            <!-- 商品名称 -->
            <text class="goods-name twolist-hidden">{{ item.goodsInfo.name }}</text>
            
            <!-- 商品规格 -->
            <view class="goods-props clearfix">
              <view class="goods-props-item" v-for="(props, idx) in item.specList" :key="idx">
                <text class="group-name">{{ props.specName }}: </text>
                <text>{{ props.specValue }}；</text>
              </view>
            </view>
            
             <!-- 商品数量和单价 -->
            <view class="flow-list-cont dis-flex flex-x-between flex-y-center">
              <text class="small"> x {{ item.num }} </text>
              <text class="flow-cont" v-if="isPointExchange">{{ item.goodsInfo.pointPrice }} 积分</text>
              <text class="flow-cont" v-else>
                <text v-if="item.goodsInfo.memberPrice > 0" class="member-price-tag">会员价</text>
                ￥{{ item.goodsInfo.price }}
                <text v-if="item.goodsInfo.memberPrice > 0 && item.goodsInfo.linePrice > 0" class="price-origin">￥{{ item.goodsInfo.linePrice }}</text>
              </text>
            </view>
          </view>
        </view>
      </view>
      <view class="flow-num-box b-f">
        <text>共{{ totalNum }}件，合计：</text>
        <text class="flow-money col-m">￥{{ totalPrice }}</text>
      </view>
    </view>
    
    <!-- 订单折扣 -->
    <view class="flow-all-money b-f m-top20">
      <view class="detail-title">费用明细</view>
      <!-- 卡券（积分兑换不参与卡券抵扣） -->
      <view class="flow-all-list dis-flex" v-if="!isPointExchange">
        <text class="flex-five">使用卡券抵扣：</text>
        <view class="flex-five t-r">
          <view v-if="couponList.length > 0" @click="handleShowPopup()">
            <text class="col-m" v-if="selectCouponIds.length > 0">已选{{ selectCouponIds.length }}张储值卡</text>
            <text class="col-m" v-else-if="couponAmount">-￥{{ couponAmount }}</text>
            <text class="col-m" v-else>可用卡券{{ couponList.length }}张</text>
            <text class="right-arrow iconfont icon-arrow-right"></text>
          </view>
          <text v-else class="">无卡券可用</text>
        </view>
      </view>
      <!-- 积分抵扣 -->
      <!-- 积分兑换：兑换消耗积分 -->
      <view class="points flow-all-list dis-flex flex-y-center" v-if="isPointExchange">
        <view class="flow-list-left">
          <text class="title">兑换消耗积分：</text>
        </view>
        <view class="flow-list-right">
          <text class="points-money col-m">{{ exchangePoint }} 积分</text>
          <text class="my-point" style="font-size:24rpx;color:#999;margin-left:20rpx;">（可用 {{ myPoint }} 积分）</text>
        </view>
      </view>
      <view class="points flow-all-list dis-flex flex-y-center" v-if="usePoint > 0 && !isPointExchange">
        <view class="block-left flex-five" @click="handleShowPoints()">
          <text class="title">使用{{ usePoint }}积分抵扣：</text>
          <text class="iconfont icon-help"></text>
        </view>
        <view class="flex-five dis-flex flex-x-end flex-y-center">
          <text class="points-money col-m">-￥{{ usePointAmount }}</text>
          <u-switch v-model="isUsePoints" size="48" :active-color="themeColor" @change="getCartList()"></u-switch>
        </view>
      </view>
      <!-- 会员折扣（积分兑换不参与） -->
      <view class="points flow-all-list dis-flex flex-y-center" v-if="!isPointExchange">
          <view class="block-left flex-five">
            <text class="title">会员支付折扣：</text>
          </view>
          <view class="flex-five dis-flex flex-x-end flex-y-center">
            <text>{{ (memberDiscount < 10 && memberDiscount > 0) ? memberDiscount : '无折扣' }}折</text>
          </view>
      </view>
      <!-- 运费 -->
      <view class="points flow-all-list dis-flex flex-y-center" v-if="deliveryFee > 0 && orderMode === 'express'">
          <view class="block-left flex-five">
            <text class="title">配送费用：</text>
          </view>
          <view class="flex-five dis-flex flex-x-end flex-y-center">
            <text class="points-money col-m">￥{{ deliveryFee }}</text>
          </view>
      </view>
    </view>

    <!-- 支付方式（积分兑换无需支付） -->
    <view class="pay-method flow-all-money b-f m-top20" v-if="!isPointExchange">
      <view class="flow-all-list dis-flex">
        <text class="flex-five">支付方式</text>
      </view>
      <!-- 微信支付 -->
      <view class="pay-item dis-flex flex-x-between" @click="handleSelectPayType(PayTypeEnum.WECHAT.value)">
        <view class="item-left dis-flex flex-y-center">
          <view class="item-left_icon wechat">
            <text class="iconfont icon-weixinzhifu"></text>
          </view>
          <view class="item-left_text">
            <text>{{ PayTypeEnum.WECHAT.name }}</text>
          </view>
        </view>
        <view class="item-right col-m" v-if="curPayType == PayTypeEnum.WECHAT.value">
          <text class="iconfont icon-duihao"></text>
        </view>
      </view>
    </view>

    <!-- 买家留言 -->
    <view class="flow-all-money b-f m-top20">
      <view class="ipt-wrapper">
        <textarea v-model="remark" rows="3" maxlength=100 placeholder="买家留言 (选填,100字以内)" type="text"></textarea>
      </view>
    </view>

    <!-- 提交订单 -->
    <view class="flow-fixed-footer b-f">
      <view class="dis-flex chackout-box">
        <view class="chackout-left pl-12">
          <view class="col-amount-do" v-if="!isPointExchange">支付金额：
              <text class="pay-amount">￥{{ payPrice ? payPrice.toFixed(2) : '0.00' }}</text>
          </view>
          <view class="col-amount-do" v-else>
            兑换消耗：<text class="pay-amount">{{ exchangePoint }} 积分</text>
            <text v-if="deliveryFee > 0" class="pay-amount" style="margin-left:16rpx;">+运费￥{{ deliveryFee }}</text>
          </view>
        </view>
        <view class="chackout-right" @click="onSubmitOrder()">
          <view class="flow-btn f-32" :class="{ disabled }">{{ (isPointExchange && !deliveryFee) ? '确认兑换' : '提交订单' }}</view>
        </view>
      </view>
    </view>
    
     <!-- 积分说明弹窗 -->
        <u-modal v-model="showPoints" :title="`积分说明`">
          <scroll-view class="points-content" :scroll-y="true">
            <text>积分兑换金额</text>
          </scroll-view>
        </u-modal>
    
        <!-- 卡券弹出框 -->
        <u-popup v-model="showPopup" mode="bottom">
          <view class="popup__coupon">
            <view class="coupon__title f-30">选择卡券</view>
            <!-- 卡券列表 -->
            <view class="coupon-list">
              <scroll-view :scroll-y="true" style="height: 700rpx;">
                <view class="coupon-item" v-for="(item, index) in couponList" :key="index">
                  <view class="item-wrapper"
                    v-if="item.status == 'A'"
                    :class="[(item.status == 'A' ? 'color-default': 'color-gray'), isCouponSelected(item) ? 'selected' : '']"
                    @click="handleSelectCoupon(index)">
                    <!-- 选择指示器 -->
                    <view class="select-indicator">
                      <!-- 储值卡：checkbox 多选 -->
                      <view v-if="item.type == '储值卡'" :class="['indicator-checkbox', selectCouponIds.includes(item.userCouponId) ? 'checked' : '']">
                        <text v-if="selectCouponIds.includes(item.userCouponId)" class="iconfont icon-duihao"></text>
                      </view>
                      <!-- 优惠券：radio 单选 -->
                      <view v-else :class="['indicator-radio', selectCouponId == item.userCouponId ? 'checked' : '']">
                        <view v-if="selectCouponId == item.userCouponId" class="radio-dot"></view>
                      </view>
                    </view>
                    <view class="coupon-type">{{ item.type }}</view>
                    <view class="tip dis-flex flex-dir-column flex-x-center">
                      <text class="money" v-if="item.content != '2'">￥{{ item.amount }}</text>
                      <text class="money" v-if="item.content == '2'">{{ (item.amount / 10).toFixed(2) }}折</text>
                      <text class="pay-line">{{ item.description }}</text>
                    </view>
                    <view class="split-line"></view>
                    <view class="content dis-flex flex-dir-column flex-x-between">
                      <view class="title">{{ item.name }}</view>
                      <view class="bottom dis-flex flex-y-center">
                        <view class="time flex-box">
                          <block>{{ item.effectiveDate }}</block>
                        </view>
                      </view>
                    </view>
                  </view>
                </view>
              </scroll-view>
            </view>
            <!-- 底部操作 -->
            <view class="coupon__actions dis-flex flex-x-between">
              <view class="action-btn cancel-btn dis-flex flex-y-center flex-x-center" @click="handleNotUseCoupon()">
                <text class="f-28">不使用卡券</text>
              </view>
              <view class="action-btn confirm-btn dis-flex flex-y-center flex-x-center" @click="confirmCouponSelection">
                <text class="f-28">{{ confirmBtnText }}</text>
              </view>
            </view>
          </view>
        </u-popup>
        
        <!-- 支付方式弹窗 -->
        <u-popup v-model="showPayPopup" mode="bottom" :closeable="true">
          <view class="pay-type-popup">
            <view class="title">请选择支付方式</view>
            <view class="pop-content">
              <!-- 微信支付 -->
              <view class="pay-item dis-flex flex-x-between" @click="doSubmitOrder(PayTypeEnum.WECHAT.value)">
                <view class="item-left dis-flex flex-y-center">
                  <view class="item-left_icon wechat">
                    <text class="iconfont icon-weixinzhifu"></text>
                  </view>
                  <view class="item-left_text">
                    <text>{{ PayTypeEnum.WECHAT.name }}</text>
                  </view>
                </view>
              </view>
              <!-- 余额支付 -->
              <view class="pay-item dis-flex flex-x-between" @click="doSubmitOrder(PayTypeEnum.BALANCE.value)">
                <view class="item-left dis-flex flex-y-center">
                  <view class="item-left_icon balance">
                    <text class="iconfont icon-qiandai"></text>
                  </view>
                  <view class="item-left_text">
                    <text>{{ PayTypeEnum.BALANCE.name }}</text>
                  </view>
                </view>
              </view>
              <!-- 到店支付 -->
              <view class="pay-item dis-flex flex-x-between" v-if="payOffLine" @click="doSubmitOrder(PayTypeEnum.STORE.value)">
                  <view class="item-left dis-flex flex-y-center">
                    <view class="item-left_icon balance">
                      <text class="iconfont icon-qianbao"></text>
                    </view>
                    <view class="item-left_text">
                      <text>{{ PayTypeEnum.STORE.name }}</text>
                    </view>
                  </view>
              </view>
            </view>
          </view>
        </u-popup>
  </view>
</template>

<script>
  import * as Verify from '@/utils/verify'
  import * as CartApi from '@/api/cart'
  import * as SettlementApi from '@/api/settlement'
  import DeliveryTypeEnum from '@/common/enum/order/DeliveryType'
  import PayTypeEnum from '@/common/enum/order/PayType'
  import { wxPayment } from '@/utils/app'
  import * as AddressApi from '@/api/address'
  import * as settingApi from '@/api/setting'

  export default {
    data() {
      return {
        // 枚举类
        PayTypeEnum,
        // 当前页面参数
        options: {},
        // 当前选中的支付方式
        curPayType: PayTypeEnum.WECHAT.value,
        // 买家留言
        remark: '',
        // 禁用submit按钮
        disabled: false,
        // 按钮禁用
        disabled: false,
        goodsCart: [],
        // 优惠券列表
        couponList: [],
        totalPrice: 0,
        payPrice: 0,
        totalNum: 0,
        deliveryFee: 0,
        orderModeList: [
          { key: 'dineIn', label: '堂食' },
          { key: 'pickup', label: '到店自取' },
          { key: 'express', label: '配送到家' }
        ],
        orderMode: 'dineIn',
        address: null,
        useCouponInfo: null,
        selectCouponId: 0,
        selectCouponIds: [],
        myPoint: 0,
        // 积分兑换：是否兑换订单、兑换所需积分
        isPointExchange: false,
        exchangePoint: 0,
        usePoint: 0,
        couponAmount: 0,
        usePointAmount: 0.00,
        // 是否使用积分抵扣
        isUsePoints: true,
        // 是否显示积分说明
        showPoints: false,
        // 会员折扣
        memberDiscount: 0,
        // 是否显示卡券弹窗
        showPopup: false,
        storeInfo: null,
        // 支付方式弹窗
        showPayPopup: false,
        // 订单ID
        orderId: "",
        // 门店支付
        payOffLine: false
      }
    },

    computed: {
      // 后端按商户设置下发的可用订单模式，未取到配置时显示全部
      availableOrderModes() {
        const list = uni.getStorageSync('orderModeList');
        if (!list || !list.length) {
          return this.orderModeList;
        }
        const keys = list.map(item => (typeof item === 'string' ? item : item.key));
        const modes = this.orderModeList.filter(item => keys.indexOf(item.key) !== -1);
        return modes.length ? modes : this.orderModeList;
      },
      confirmBtnText() {
        if (this.selectCouponIds.length > 0) {
          return `确认选择 (已选${this.selectCouponIds.length}张储值卡)`;
        }
        if (this.selectCouponId > 0) {
          return '确认选择 (已选1张优惠券)';
        }
        return '确认选择';
      }
    },

    /**
     * 生命周期函数--监听页面加载
     */
    onLoad(options) {
      this.options = options;
    },

    /**
     * 生命周期函数--监听页面显示
     */
    onShow() {
        const app = this;
        if (app.orderId) {
            app.navToOrderResult(app.orderId);
        }
        // 获取购物车信息
        app.getCartList();
        // 获取默认收货地址
        app.getDefaultAddress();
        // 获取店铺信息
        app.getStoreInfo();
        const storedMode = uni.getStorageSync('orderMode');
        if (storedMode) {
            app.orderMode = storedMode === 'express' ? 'express' : (storedMode === 'pickup' ? 'pickup' : 'dineIn');
            uni.setStorageSync('orderMode', app.orderMode);
        }
    },

    methods: {
      // 获取购物车信息
      getCartList() {
        const app = this
        if (!app.isUsePoints) {
            app.usePoint = 0;
            app.usePointAmount = 0;
        }
        return new Promise((resolve, reject) => {
          const orderMode = app.orderMode;
          const couponIds = app.selectCouponIds.length > 0 ? app.selectCouponIds.join(',') : '';
          CartApi.list(app.options.cartIds, app.options.goodsId, app.options.skuId, app.options.buyNum, app.selectCouponId, app.isUsePoints, orderMode, couponIds)
            .then(result => {
              app.goodsCart = result.data.list;
              app.totalNum = result.data.totalNum;
              app.totalPrice = result.data.totalPrice;
              app.payPrice = result.data.payPrice;
              app.couponList = result.data.couponList;
              app.useCouponInfo = result.data.useCouponInfo;
              app.usePoint = result.data.usePoint;
              // 积分兑换商品：以兑换所需积分为准
              app.exchangePoint = result.data.exchangePoint ? result.data.exchangePoint : 0;
              if (app.exchangePoint > 0) {
                  app.isPointExchange = true;
                  app.usePoint = app.exchangePoint;
              }
              app.myPoint = result.data.myPoint;
              app.deliveryFee = result.data.deliveryFee;
              if (app.usePoint < 1) {
                  app.isUsePoints = false;
              }
              app.usePointAmount = result.data.usePointAmount;
              app.memberDiscount = result.data.memberDiscount ? result.data.memberDiscount : 0;
              app.couponAmount = result.data.couponAmount ? result.data.couponAmount : 0;
              resolve(result);
            })
            .catch(err => reject(err))
        })
      },
      
      // 获取默认收货地址
      getDefaultAddress() {
        const app = this
        AddressApi.detail(0)
          .then(result => {
              app.address = result.data.address ? result.data.address : null;
          })
      },
      
      // 显示积分说明
      handleShowPoints() {
          this.showPoints = true;
      },

      // 显示卡券弹窗
      handleShowPopup() {
          this.showPopup = true;
      },

      // 选择卡券
      handleSelectCoupon(index) {
          const app = this;
          const couponItem = app.couponList[index];
          if (couponItem.status != 'A') {
              app.$error('该卡券不可用');
              return false;
          }
          // 储值卡：checkbox 多选
          if (couponItem.type == '储值卡') {
              const idx = app.selectCouponIds.indexOf(couponItem.userCouponId);
              if (idx > -1) {
                  app.selectCouponIds.splice(idx, 1);
              } else {
                  app.selectCouponIds.push(couponItem.userCouponId);
              }
              // 互斥：清空优惠券单选
              app.selectCouponId = 0;
          } else {
              // 优惠券：radio 单选，再次点击取消选中
              if (app.selectCouponId == couponItem.userCouponId) {
                  app.selectCouponId = 0;
              } else {
                  app.selectCouponId = couponItem.userCouponId;
              }
              // 互斥：清空储值卡多选
              app.selectCouponIds = [];
          }
          // 不关闭弹窗，等用户点击"确认选择"
      },

      // 判断卡券是否被选中
      isCouponSelected(item) {
          if (item.type == '储值卡') {
              return this.selectCouponIds.includes(item.userCouponId);
          }
          return this.selectCouponId == item.userCouponId;
      },

      // 确认卡券选择
      confirmCouponSelection() {
          const app = this;
          app.getCartList();
          app.showPopup = false;
      },

      // 不使用卡券
      handleNotUseCoupon() {
          const app = this;
          app.selectCouponId = 0;
          app.selectCouponIds = [];
          app.getCartList();
          app.showPopup = false;
      },
      
      // 选择支付方式
      handleSelectPayType(value) {
        this.curPayType = value
      },
      
      // 快递配送：选择收货地址
      onSelectAddress() {
         this.$navTo('pages/address/index', { from: 'checkout' })
      },
      
      // 切换订单模式：堂食 / 到店自取 / 外卖配送
      switchMode(mode) {
         const app = this;
         if (app.orderMode === mode) {
             return;
         }
         app.orderMode = mode;
         uni.setStorageSync('orderMode', mode);
         if (mode !== 'express' && !app.storeInfo) {
             app.getStoreInfo();
         }
         app.getCartList();
      },
      
      // 获取店铺详情
      getStoreInfo() {
         const app = this;
         if (!app.storeInfo) {
             settingApi.storeDetail()
             .then(result => {
                 app.storeInfo = result.data.storeInfo;
             })
         }
         app.payOffLine = false;
         settingApi.systemConfig()
           .then(result => {
               app.storeInfo = result.data.storeInfo;
               uni.setStorageSync('orderModeList', result.data.orderModeList || []);
               const payTypeList = result.data.payTypeList;
               if (payTypeList && payTypeList.length > 0) {
                   for (let i = 0; i < payTypeList.length; i++) {
                        if (payTypeList[i] && payTypeList[i].key && payTypeList[i].key == 'STORE') {
                            app.payOffLine = true;
                        }
                   }
               }
               uni.setStorageSync("payFirst", result.data.payFirst ? result.data.payFirst : 'Y');
          })
      },
      
      // 弹出支付方式
      onSubmitOrder() {
          const app = this
          if (app.disabled) {
              return false
          }
          
          if (app.totalPrice < 0 || app.goodsCart.length < 1) {
              app.disabled = true
              return false
          }
          
          // 如果是扫码点餐并且是餐后支付，直接提交订单
          const tableId = uni.getStorageSync("tableId") ? uni.getStorageSync("tableId") : 0;
          const payFirst = uni.getStorageSync("payFirst") ? uni.getStorageSync("payFirst") : 'Y';
          if (tableId > 0 && payFirst == 'N') {
              return app.doSubmitOrder(PayTypeEnum.WECHAT.value);
          }
          
          // 外卖配送需要先选择收货地址
          if (app.orderMode === 'express' && app.address == undefined) {
              app.$toast('请先选择配送地址哦')
              return false
          }
          const orderMode = app.orderMode;
          
          if (!app.payPrice) {
              app.doSubmitOrder(PayTypeEnum.BALANCE.value)
          } else {
              app.showPayPopup = true;
          }
      },

      // 订单提交
      doSubmitOrder(payType) {
        const app = this;
        if (app.disabled) {
            app.$toast('请勿重复提交订单');
            return false;
        }
        
        if (app.totalPrice < 0 || app.goodsCart.length < 1) {
            app.$toast('提交订单商品有误');
            app.disabled = true;
            return false;
        }
        
        // 外卖配送需要先选择收货地址
        if (app.orderMode === 'express' && app.address == undefined) {
            app.$toast('请先选择配送地址哦');
            return false;
        }
        const orderMode = app.orderMode;
        
        // 按钮禁用
        app.disabled = true;
        // 就餐人数
        let peopleNum = uni.getStorageSync('peopleNum');
        // 请求api
        const couponIds = app.selectCouponIds.length > 0 ? app.selectCouponIds.join(',') : '';
        // 请求api：积分兑换走 exchange 订单类型；无需付运费时用 POINT（直接扣积分），
        // 若选择物流配送且需支付运费，则沿用所选支付方式（如微信支付）支付运费
        const orderType = app.isPointExchange ? "exchange" : "goods";
        const submitPayType = (app.isPointExchange && !(app.deliveryFee > 0)) ? "POINT" : payType;
        // 购物车模式进入结算时页面参数没有 goodsId，积分兑换场景下从结算商品列表取商品ID补齐
        let goodsId = app.options.goodsId;
        if (app.isPointExchange && (!goodsId || Number(goodsId) <= 0) && app.goodsCart.length > 0) {
          goodsId = app.goodsCart[0].goodsId || (app.goodsCart[0].goodsInfo && app.goodsCart[0].goodsInfo.id) || 0;
        }
        SettlementApi.submit(0, "", orderType, app.remark, 0, app.usePoint, app.selectCouponId, app.options.cartIds, goodsId, app.options.skuId, app.options.buyNum, orderMode, submitPayType, peopleNum, couponIds)
          .then(result => {
              app.onSubmitCallback(result);
          })
          .catch(err => {
            if (err.result) {
                const errData = err.result.data;
                if (errData && errData.isCreated) {
                    app.navToOrderResult(errData.orderInfo.id);
                    return false;
                }
            }
            app.disabled = false;
          })
      },

      // 订单提交成功后回调
      onSubmitCallback(result) {
        // 积分兑换：应付金额为0（无需支付运费）时直接跳转订单结果页
        const cbOrderInfo = result.data.orderInfo || {};
        const cbNeedPay = cbOrderInfo.payAmount && Number(cbOrderInfo.payAmount) > 0;
        if (!cbNeedPay && (result.data.payType == 'POINT' || cbOrderInfo.type == 'exchange')) {
            this.$success('兑换成功');
            this.navToOrderResult(cbOrderInfo.id, '兑换成功');
            return;
        }
        const app = this;
        if (result.code != '200' && !result.data) {
            if (result.message) {
                app.$error(result.message);
            } else {
                app.$error('订单提交失败');
            }
            app.disabled = false;
            return false;
        }
        
        const tableId = uni.getStorageSync("tableId") ? uni.getStorageSync("tableId") : 0;
        const payFirst = uni.getStorageSync("payFirst") ? uni.getStorageSync("payFirst") : 'Y';
        if (tableId > 0 && payFirst == 'N') {
            app.navToOrderResult(result.data.orderInfo.id, '订单提交成功');
            return false;
        }
        
        // 发起微信支付
        if (result.data.payType == PayTypeEnum.WECHAT.value) {
            // #ifdef H5
            app.orderId = result.data.orderInfo.id;
            // #endif
            wxPayment(result.data.payment).then(() => {
                app.$success('支付成功');
            }).catch(err => {
                app.$error('支付失败');
            }).finally(() => {
                app.disabled = false;
                app.navToOrderResult(result.data.orderInfo.id, '');
            })
        }
        
        // 余额支付
        if (result.data.payType == PayTypeEnum.BALANCE.value) {
            app.disabled = false;
            app.navToOrderResult(result.data.orderInfo.id, result.message);
        }
        
        // 门店支付
        if (result.data.payType == PayTypeEnum.STORE.value) {
            app.disabled = false;
            app.navToOrderResult(result.data.orderInfo.id, result.message);
        }
      },

      // 跳转到订单结果页
      navToOrderResult(orderId, message) {
        if (!message || message == undefined) {
            message = "";
        }
        this.$navTo('pages/order/result?orderId='+orderId+'&message=' + message);
      },
      
      /**
       * 下拉刷新
       */
      onPullDownRefresh() {
          const app = this;
          setTimeout(() => {
            // 获取购物车信息
            app.getCartList();
            // 获取默认收货地址
            app.getDefaultAddress();
            // 获取店铺信息
            app.getStoreInfo();
            uni.stopPullDownRefresh();
          }, 1000)
      }
    }
  }
</script>

<style lang="scss" scoped>
  @import "./style.scss";
  
  .popup__coupon .coupon-item .item-wrapper.selected {
    border: 2px solid #ff5b57;
  }

  /* 会员价标签 */
  .member-price-tag {
    display: inline-block;
    font-size: 18rpx;
    line-height: 1;
    color: #fff;
    background: #fa5151;
    border-radius: 4rpx;
    padding: 4rpx 6rpx;
    margin-right: 4rpx;
  }

  .price-origin {
    color: #999;
    font-size: 22rpx;
    text-decoration: line-through;
  }

  /* 订单模式切换：堂食 / 到店自取 / 外卖配送 */
  .mode-switch {
    display: flex;
    width: 100%;
    border-radius: 40rpx;
    overflow: hidden;
    border: 2rpx solid $fuint-theme;
    .mode-switch__item {
      flex: 1;
      text-align: center;
      padding: 16rpx 0;
      color: #666;
      font-size: 26upx;
      &.active {
        color: #fff;
        background: $fuint-theme;
        font-weight: bold;
      }
    }
  }
</style>

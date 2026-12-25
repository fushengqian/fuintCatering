<template>
  <mescroll-body class="container" ref="mescrollRef" :sticky="true" @init="mescrollInit" :down="{ use: false }" :up="upOption" @up="upCallback" :style="themeVars">

    <!-- 状态tab -->
    <view class="tabs-wrapper">
      <scroll-view class="scroll-view" scroll-x>
        <view class="tab-item" :class="{ active: curId == '' }" @click="onSwitchTab('')">
          <view class="value"><text>全部</text></view>
        </view>
        <view class="tab-item" :class="{ active: curId == item.key }" @click="onSwitchTab(item.key)"
          v-for="(item, index) in statusList" :key="index">
          <view class="value"><text>{{ item.name }}</text></view>
        </view>
      </scroll-view>
    </view>

    <!-- 预约列表 -->
    <view class="book-list">
      <view class="no-book" v-if="!loading && list.content.length === 0">暂无预约记录</view>
      <view class="book-item" v-for="(item, index) in list.content" :key="index">
        <view class="book-head">
          <text class="store-name">{{ item.storeInfo ? item.storeInfo.name : '预约单号 ' + item.id }}</text>
          <text class="pill" :class="'status-' + item.status">{{ item.statusName || '' }}</text>
        </view>
        <view class="book-content">
          <view class="row"><text>用餐时间</text><text class="val">{{ item.serviceDate }} {{ item.serviceTime }}</text></view>
          <view class="row"><text>用餐人数</text><text class="val">{{ item.persons || '-' }} 人</text></view>
          <view class="row"><text>联系人</text><text class="val">{{ item.contact }} {{ maskMobile(item.mobile) }}</text></view>
          <view class="row" v-if="item.tableCode"><text>桌码</text><text class="val">{{ item.tableCode }}</text></view>
          <view class="row" v-if="item.remark"><text>备注</text><text class="val">{{ item.remark }}</text></view>
        </view>
        <view class="book-foot">
          <view class="code">核销码 {{ item.verifyCode }}</view>
          <view class="ops">
            <view class="btn btn-order" v-if="item.tableId > 0 && (item.status == 'B' || item.status == 'G' || item.status == 'E')" @click="onGoOrder(item)">立即点餐</view>
            <view class="btn btn-operate" v-if="item.status == 'A' || item.status == 'B'" @click="onCancel(item.id)">取消</view>
            <view class="btn btn-view" @click="onView(item.id)">凭证</view>
          </view>
        </view>
      </view>
    </view>
  </mescroll-body>
</template>

<script>
  import MescrollBody from '@/components/mescroll-uni/mescroll-body.vue'
  import MescrollMixin from '@/components/mescroll-uni/mescroll-mixins'
  import * as BookApi from '@/api/book'
  import { getEmptyPaginateObj, getMoreListData } from '@/utils/app'

  const pageSize = 15

  export default {
    components: {
      MescrollBody
    },
    mixins: [MescrollMixin],
    data() {
      return {
        statusList: [],
        list: getEmptyPaginateObj(),
        curId: '',
        loading: true,
        upOption: {
          auto: true,
          page: { size: pageSize },
          noMoreSize: 3,
        }
      }
    },

    onLoad(options) {
      if (options.status) {
        this.curId = options.status;
      }
    },

    methods: {
      maskMobile(mobile) {
        if (!mobile || mobile.length < 11) return mobile || ''
        return mobile.slice(0, 3) + '****' + mobile.slice(7)
      },

      upCallback(page) {
        const app = this;
        app.getMyBookList(page.num)
          .then(list => {
            const curPageLen = list.content.length;
            const totalSize = list.totalRow;
            app.mescroll.endBySize(curPageLen, totalSize);
          })
          .catch(() => app.mescroll.endErr());
      },

      getMyBookList(pageNo = 1) {
        const app = this;
        return new Promise((resolve, reject) => {
          BookApi.myBookList({ status: app.curId, page: pageNo }, { load: false })
            .then(result => {
              const newList = result.data;
              app.list.content = getMoreListData(newList, app.list, pageNo);
              app.statusList = newList.statusList || [];
              app.loading = false;
              resolve(newList);
            })
            .catch(result => reject());
        })
      },

      onSwitchTab(status) {
        this.curId = status;
        this.list = getEmptyPaginateObj();
        this.mescroll.resetUpScroll();
      },

      onCancel(myBookId) {
        const app = this;
        uni.showModal({
          title: "提示",
          content: "您确定要取消该预约吗?",
          success({ confirm }) {
            confirm && app.doCancel(myBookId)
          }
        });
      },

      doCancel(myBookId) {
        const app = this;
        BookApi.cancel(myBookId)
          .then(() => {
            app.$success("取消成功，库存已释放")
            setTimeout(() => {
              app.list = getEmptyPaginateObj();
              app.mescroll.resetUpScroll();
            }, 1000)
          })
          .catch(err => {
            const message = (err && (err.errMsg || err.message || err.result && err.result.message)) || '取消失败'
            app.$error(message)
          })
      },

      onGoOrder(item) {
        uni.setStorageSync('tableId', item.tableId);
        uni.setStorageSync('bookOrderId', item.id);
        this.$navTo('pages/category/index', { tableId: item.tableId });
      },

      onView(myBookId) {
        this.$navTo('subPages/book/bookDetail', { myBookId });
      }
    }
  }
</script>

<style lang="scss" scoped>
  .container { background: #f4f5f3; min-height: 100vh; }
  .tabs-wrapper {
    position: sticky; top: 1rpx; display: flex; width: 100%; height: 88rpx;
    color: #333; font-size: 28rpx; background: #fff; border-bottom: 1rpx solid #e4e4e4; z-index: 100;
  }
  .tab-item { display: inline-block; padding: 0 24rpx; text-align: center; height: 87rpx; line-height: 88rpx; box-sizing: border-box;
    .value { height: 100%; }
    &.active .value { color: #3c5a4b; border-bottom: 4rpx solid #3c5a4b; font-weight: bold; }
  }
  .book-list { padding: 20rpx; }
  .book-item { background: #fff; border: 1rpx solid #e3e6e1; border-radius: 14rpx; padding: 24rpx; margin-bottom: 20rpx; }
  .book-head { display: flex; justify-content: space-between; align-items: center; padding-bottom: 16rpx; border-bottom: 1rpx solid #ebeef5; }
  .store-name { font-size: 30rpx; font-weight: 600; color: #222825; }
  .pill { font-size: 20rpx; padding: 4rpx 16rpx; border-radius: 20rpx; color: #5d6660; background: #f8f9f7;
    &.status-A { color: #8a6d33; background: #f7f2e6; }
    &.status-B { color: #3f5f7a; background: #ebf1f6; }
    &.status-G, &.status-E { color: #3d6b50; background: #e9f2ec; }
    &.status-C, &.status-F { color: #8a4a45; background: #f7eceb; }
  }
  .book-content { padding: 16rpx 0; }
  .row { display: flex; justify-content: space-between; font-size: 24rpx; color: #8a938c; padding: 6rpx 0;
    .val { color: #222825; text-align: right; max-width: 70%; }
  }
  .book-foot { display: flex; justify-content: space-between; align-items: center; padding-top: 16rpx; border-top: 1rpx solid #ebeef5; }
  .code { font-size: 24rpx; font-family: monospace; letter-spacing: 2rpx; color: #3c5a4b; font-weight: 600; }
  .ops { display: flex; gap: 12rpx; }
  .btn { font-size: 22rpx; padding: 8rpx 20rpx; border-radius: 24rpx; border: 1rpx solid #cfd4cd; color: #5d6660; }
  .btn-order { background: #3c5a4b; border-color: #3c5a4b; color: #fff; }
  .btn-operate { color: #8a4a45; border-color: #e8d2cf; }
  .no-book { text-align: center; padding: 100rpx 0; color: #8a938c; font-size: 26rpx; }
</style>

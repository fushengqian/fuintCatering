<template>
  <!-- 抽奖入口横幅 -->
  <view class="diy-lotteryEntry" :style="wrapStyle" @click="onEntry">
    <view class="entry-icon" :style="iconStyle">
      <image v-if="dataItem.iconUrl" :src="dataItem.iconUrl" class="entry-icon-img" mode="aspectFit" />
      <text v-else class="entry-icon-emoji">🎁</text>
    </view>
    <view class="entry-text">
      <view class="entry-title" :style="titleStyle">{{ dataItem.title }}</view>
      <view v-if="dataItem.subtitle" class="entry-subtitle" :style="subtitleStyle">{{ dataItem.subtitle }}</view>
    </view>
    <view v-if="dataItem.btnText" class="entry-btn" :style="btnStyle">{{ dataItem.btnText }}</view>
  </view>
</template>

<script>
  import mixin from '../mixin'
  import { getThemePrimary } from '@/utils/theme'

  export default {
    name: "LotteryEntry",
    mixins: [mixin],
    props: {
      itemIndex: String,
      itemStyle: Object,
      params: Object,
      dataList: Array
    },
    computed: {
      // 后台 px 与小程序 rpx 的换算比例
      rpxRatio() {
        return 2
      },
      // 主题色：未配置或白色兜底时使用项目默认青色
      primary() {
        const p = getThemePrimary()
        return p && p !== '#ffffff' ? p : '#1abc9c'
      },
      // 主题色浅底/浅边框（8 位 hex 加透明度）
      primaryLightBg() {
        return this.primary + '1A'
      },
      primaryBorder() {
        return this.primary + '33'
      },
      dataItem() {
        return (this.dataList && this.dataList[0]) || {}
      },
      wrapStyle() {
        const s = this.itemStyle || {}
        const style = []
        style.push(`background: ${s.background || this.primaryLightBg}`)
        style.push(`border: 1px solid ${s.borderColor || this.primaryBorder}`)
        style.push(`border-radius: ${(s.borderRadius || 12) * this.rpxRatio}rpx`)
        style.push(`padding: ${(s.padding || 14) * this.rpxRatio}rpx`)
        if (s.height) {
          style.push(`min-height: ${s.height * this.rpxRatio}rpx`)
        }
        style.push('display: flex')
        style.push('align-items: center')
        style.push('box-sizing: border-box')
        return style.join('; ')
      },
      iconStyle() {
        const size = (this.itemStyle.iconSize || 44) * this.rpxRatio
        return `width: ${size}rpx; height: ${size}rpx; flex-shrink: 0;`
      },
      titleStyle() {
        const s = this.itemStyle || {}
        return `color: ${s.titleColor || this.primary}; font-size: 28rpx; font-weight: bold; line-height: 1.4;`
      },
      subtitleStyle() {
        const s = this.itemStyle || {}
        return `color: ${s.subColor || '#666666'}; font-size: 22rpx; line-height: 1.4; margin-top: 4rpx;`
      },
      btnStyle() {
        const s = this.itemStyle || {}
        return `background: ${s.btnColor || this.primary}; color: ${s.btnTextColor || '#ffffff'}; font-size: 24rpx; padding: 10rpx 24rpx; border-radius: 40rpx; flex-shrink: 0; white-space: nowrap;`
      }
    },
    methods: {
      onEntry() {
        const url = this.dataItem.url || 'subPages/lottery/index'
        this.onLink(url)
      }
    }
  }
</script>

<style scoped>
  .diy-lotteryEntry {
    margin: 20rpx 30rpx;
    gap: 20rpx;
  }
  .entry-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 16rpx;
    overflow: hidden;
  }
  .entry-icon-img {
    width: 100%;
    height: 100%;
  }
  .entry-icon-emoji {
    font-size: 48rpx;
    line-height: 1;
  }
  .entry-text {
    flex: 1;
    min-width: 0;
  }
  .entry-title {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .entry-subtitle {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .entry-btn {
    text-align: center;
  }
</style>

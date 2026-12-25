<template>
  <view class="container"></view>
</template>

<script>
  export default {
    onLoad(options = {}) {
      const bookId = options.myBookId || options.bookId || options.id
      const url = bookId
        ? '/subPages/book/bookDetail?myBookId=' + bookId
        : '/subPages/book/index'
      uni.redirectTo({ url })
    }
  }
</script>

<style scoped>
</style>

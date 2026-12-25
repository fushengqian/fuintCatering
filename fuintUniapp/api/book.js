import request from '@/utils/request'

// api地址
const api = {
  storeList: 'clientApi/book/storeList',
  slots: 'clientApi/book/slots',
  submit: 'clientApi/book/submit',
  myBookList: 'clientApi/book/myBook',
  myBookDetail: 'clientApi/book/myBookDetail',
  cancel: 'clientApi/book/cancel',
}

// 可预约门店列表
export const storeList = (param) => {
  return request.get(api.storeList, param)
}

// 门店某日可预约时段
export const slots = (data) => {
  return request.post(api.slots, data)
}

// 提交预约
export const submit = (data) => {
  return request.post(api.submit, data)
}

// 我的预约列表
export const myBookList = (param) => {
  return request.get(api.myBookList, param)
}

// 我的预约详情
export const myBookDetail = (bookId) => {
  return request.post(api.myBookDetail, { bookId })
}

// 取消预约
export function cancel(bookId, data) {
  return request.get(api.cancel, { bookId, ...data })
}

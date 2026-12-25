package com.fuint.common.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fuint.common.dto.book.BookOrderDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.param.BookOrderPage;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.repository.model.MtBookOrder;

import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 预约订单业务接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface BookOrderService extends IService<MtBookOrder> {

    /**
     * 分页查询列表
     */
    PaginationResponse<BookOrderDto> queryBookOrderListByPagination(BookOrderPage bookOrderPage);

    /**
     * 添加预约订单
     */
    MtBookOrder addBookOrder(MtBookOrder mtBookOrder) throws BusinessCheckException, ParseException;

    /**
     * 根据ID获取预约订单信息
     */
    MtBookOrder getBookOrderById(Integer id);

    /**
     * 获取用户预约订单信息
     */
    MtBookOrder getUserBookOrder(Integer bookId, Integer userId, Integer orderGoodsId);

    /**
     * 根据ID获取预约订单详情
     */
    BookOrderDto getBookDetail(Integer id);

    /**
     * 更新预约订单（含状态流转校验与桌码分配）
     */
    MtBookOrder updateBookOrder(MtBookOrder mtBookOrder, AccountInfo accountInfo) throws BusinessCheckException;

    /**
     * 根据条件搜索预约订单
     */
    List<MtBookOrder> queryBookOrderListByParams(Map<String, Object> params);

    /**
     * 取消预约（不校验取消截止时间，供门店/后台使用）
     */
    Boolean cancelBook(Integer id, String remark) throws BusinessCheckException;

    /**
     * 取消预约
     *
     * @param checkPolicy true 时校验规则快照中的取消截止时间（供会员自助取消）
     */
    Boolean cancelBook(Integer id, String remark, boolean checkPolicy) throws BusinessCheckException;

    /**
     * 获取待确认预约单数量
     */
    Long getBookCount(Integer merchantId, Integer storeId, Date beginTime, Date endTime);

}

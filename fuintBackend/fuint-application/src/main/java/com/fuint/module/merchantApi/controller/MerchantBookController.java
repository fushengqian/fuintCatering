package com.fuint.module.merchantApi.controller;

import com.fuint.common.dto.member.UserInfo;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.BookStatusEnum;
import com.fuint.common.param.BookOrderPage;
import com.fuint.common.service.BookOrderService;
import com.fuint.common.service.BookService;
import com.fuint.common.service.MemberService;
import com.fuint.common.service.StaffService;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.module.merchantApi.request.BookConfirmParam;
import com.fuint.module.merchantApi.request.BookDetailParam;
import com.fuint.module.merchantApi.request.BookListRequest;
import com.fuint.repository.model.MtBookOrder;
import com.fuint.repository.model.MtStaff;
import com.fuint.repository.model.MtUser;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 店员端预约管理controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="商户端-预约管理相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/merchantApi/book")
public class MerchantBookController extends BaseController {

    private BookOrderService bookOrderService;

    private BookService bookService;

    private MemberService memberService;

    private StaffService staffService;

    /**
     * 获取预约单列表（含当日指标与时段容量概览）
     */
    @Operation(summary="获取预约单列表")
    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject list(@RequestBody BookListRequest requestParams) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        if (staffInfo == null) {
            return getFailureResult(1004);
        }
        BookOrderPage bookOrderPage = new BookOrderPage();
        bookOrderPage.setMerchantId(staffInfo.getMerchantId());
        if (staffInfo.getStoreId() != null && staffInfo.getStoreId() > 0) {
            bookOrderPage.setStoreId(staffInfo.getStoreId());
        }
        if (StringUtil.isNotEmpty(requestParams.getStatus())) {
            bookOrderPage.setStatus(requestParams.getStatus());
        }
        bookOrderPage.setServiceDate(requestParams.getServiceDate());
        bookOrderPage.setPeriod(requestParams.getPeriod());
        bookOrderPage.setKeyword(requestParams.getKeyword());

        bookService.releaseExpired(bookOrderPage.getMerchantId(), bookOrderPage.getStoreId());
        PaginationResponse paginationResponse = bookOrderService.queryBookOrderListByPagination(bookOrderPage);

        Map<String, Object> result = new HashMap<>();
        result.put("content", paginationResponse.getContent());
        result.put("pageSize", paginationResponse.getPageSize());
        result.put("pageNumber", paginationResponse.getCurrentPage());
        result.put("totalRow", paginationResponse.getTotalElements());
        result.put("totalPage", paginationResponse.getTotalPages());
        result.put("statusList", BookStatusEnum.getBookStatusList(BookStatusEnum.DELETE.getKey()));
        result.put("overview", bookService.getBookOverview(bookOrderPage.getMerchantId(), bookOrderPage.getStoreId(), bookOrderPage.getServiceDate()));
        return getSuccessResult(result);
    }

    /**
     * 释放超时未确认预约
     */
    @Operation(summary="释放超时未确认预约")
    @RequestMapping(value = "/releaseExpired", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject releaseExpired() {
        MtStaff staffInfo = getStaffInfo();
        if (staffInfo == null) {
            return getFailureResult(1004);
        }
        int count = bookService.releaseExpired(staffInfo.getMerchantId(), staffInfo.getStoreId());
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return getSuccessResult(result);
    }

    /**
     * 获取预约单详情
     */
    @Operation(summary="获取预约单详情")
    @RequestMapping(value = "/detail", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject detail(@RequestBody BookDetailParam param) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        if (staffInfo == null) {
            return getFailureResult(1004);
        }
        Integer bookId = param.getBookId();
        if (bookId == null) {
            return getFailureResult(2000, "预约ID不能为空");
        }
        return getSuccessResult(bookOrderService.getBookDetail(bookId));
    }

    /**
     * 取消预约
     */
    @Operation(summary="取消预约")
    @RequestMapping(value = "/cancel", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject cancel(@RequestBody BookDetailParam param) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        Integer bookId = param.getBookId();
        if (bookId == null) {
            return getFailureResult(201, "预约ID不能为空");
        }
        MtBookOrder bookOrder = bookOrderService.getBookOrderById(bookId);
        if (bookOrder == null) {
            return getFailureResult(201, "预约单已不存在");
        }
        if (staffInfo == null || (staffInfo.getStoreId() != null && staffInfo.getStoreId() > 0
                && !staffInfo.getStoreId().equals(bookOrder.getStoreId()))) {
            return getFailureResult(1004);
        }
        Boolean result = bookOrderService.cancelBook(bookOrder.getId(), "店员取消", false);
        return getSuccessResult(result);
    }

    /**
     * 确定预约（确认/到店核销/完成）
     */
    @Operation(summary="确定预约")
    @RequestMapping(value = "/confirm", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject confirm(@RequestBody BookConfirmParam param) throws BusinessCheckException {
        MtStaff staffInfo = getStaffInfo();
        Integer bookId = param.getBookId();
        MtBookOrder bookOrder = bookOrderService.getBookOrderById(bookId);
        if (bookOrder == null) {
            return getFailureResult(201, "预约单不存在");
        }
        if (staffInfo == null || (staffInfo.getStoreId() != null && staffInfo.getStoreId() > 0
                && !staffInfo.getStoreId().equals(bookOrder.getStoreId()))) {
            return getFailureResult(1004);
        }
        bookOrder.setStatus(param.getStatus() == null ? BookStatusEnum.CONFIRM.getKey() : param.getStatus());
        if (param.getTableId() != null && param.getTableId() > 0) {
            bookOrder.setBookId(param.getTableId());
        }
        if (param.getRemark() != null) {
            bookOrder.setRemark(param.getRemark());
        }
        bookOrder.setOperator(staffInfo.getRealName());
        AccountInfo accountInfo = new AccountInfo();
        accountInfo.setMerchantId(staffInfo.getMerchantId());
        bookOrderService.updateBookOrder(bookOrder, accountInfo);
        return getSuccessResult(true);
    }

    private MtStaff getStaffInfo() {
        UserInfo userInfo = TokenUtil.getUserInfo();
        MtUser mtUser = memberService.queryMemberById(userInfo.getId());
        return mtUser == null ? null : staffService.queryStaffByMobile(mtUser.getMobile());
    }
}

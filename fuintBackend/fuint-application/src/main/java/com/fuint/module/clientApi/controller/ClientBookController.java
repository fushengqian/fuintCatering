package com.fuint.module.clientApi.controller;

import com.fuint.common.dto.book.BookOrderDto;
import com.fuint.common.dto.book.BookSettingDto;
import com.fuint.common.dto.book.BookSlotDto;
import com.fuint.common.dto.member.UserInfo;
import com.fuint.common.enums.BookStatusEnum;
import com.fuint.common.param.BookOrderPage;
import com.fuint.common.param.BookSubmitParam;
import com.fuint.common.param.BookableParam;
import com.fuint.common.service.*;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.module.merchantApi.request.BookDetailParam;
import com.fuint.repository.model.MtBookOrder;
import com.fuint.repository.model.MtStore;
import com.fuint.repository.model.MtUser;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 会员端预约controller（门店+日期+人数+时段容量模式，无座位偏好）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="会员端-预约相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/clientApi/book")
public class ClientBookController extends BaseController {

    private BookService bookService;

    private BookOrderService bookOrderService;

    private MerchantService merchantService;

    private MemberService memberService;

    private StoreService storeService;

    /**
     * 获取开放预约的门店列表（含预约规则摘要）
     */
    @Operation(summary="获取可预约门店列表")
    @RequestMapping(value = "/storeList", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject storeList(HttpServletRequest request) {
        Integer merchantId = resolveMerchantId(request);
        List<MtStore> stores = storeService.getActiveStoreList(merchantId, null, null);
        List<Map<String, Object>> storeList = new ArrayList<>();
        boolean anyEnabled = false;
        if (stores != null) {
            for (MtStore store : stores) {
                BookSettingDto setting = bookService.getBookSetting(store.getMerchantId(), store.getId());
                boolean enabled = bookService.isBookEnabled(setting);
                if (enabled) {
                    anyEnabled = true;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("id", store.getId());
                item.put("name", store.getName());
                item.put("address", store.getAddress());
                item.put("hours", store.getHours());
                item.put("phone", store.getPhone());
                item.put("enabled", enabled);
                item.put("rules", buildRules(setting));
                storeList.add(item);
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("storeList", storeList);
        result.put("enabled", anyEnabled);
        return getSuccessResult(result);
    }

    /**
     * 查询门店某日可预约时段（含余桌数）
     */
    @Operation(summary="查询门店某日可预约时段")
    @RequestMapping(value = "/slots", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject slots(HttpServletRequest request, @RequestBody BookableParam param) throws BusinessCheckException, ParseException {
        Integer storeId = param.getStoreId();
        if (storeId == null || storeId <= 0) {
            storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        }
        Integer merchantId = resolveMerchantIdByStore(storeId, resolveMerchantId(request));
        bookService.releaseExpired(merchantId, storeId);
        BookSettingDto setting = bookService.getBookSetting(merchantId, storeId);
        List<BookSlotDto> slots = bookService.getBookSlots(merchantId, storeId, param.getDate(), param.getPersons(), true);
        Map<String, Object> result = new HashMap<>();
        result.put("storeId", storeId);
        result.put("date", param.getDate());
        result.put("enabled", bookService.isBookEnabled(setting));
        result.put("rules", buildRules(setting));
        result.put("slots", slots);
        return getSuccessResult(result);
    }

    /**
     * 预约提交
     */
    @Operation(summary="预约提交")
    @RequestMapping(value = "/submit", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject submit(HttpServletRequest request, @RequestBody BookSubmitParam param) throws BusinessCheckException, ParseException {
        Integer storeId = param.getStoreId();
        if (storeId == null || storeId <= 0) {
            storeId = StringUtil.isEmpty(request.getHeader("storeId")) ? 0 : Integer.parseInt(request.getHeader("storeId"));
        }
        UserInfo loginInfo = TokenUtil.getUserInfo();
        MtUser mtUser = memberService.queryMemberById(loginInfo.getId());

        MtBookOrder mtBookOrder = new MtBookOrder();
        mtBookOrder.setStoreId(storeId);
        mtBookOrder.setUserId(mtUser.getId());
        mtBookOrder.setRemark(param.getRemark());
        mtBookOrder.setMobile(param.getMobile());
        mtBookOrder.setContact(param.getContact());
        mtBookOrder.setServiceDate(param.getDate());
        mtBookOrder.setServiceTime(param.getTime());
        mtBookOrder.setPersons(param.getPersons() == null ? 1 : param.getPersons());
        mtBookOrder.setRequestId(param.getRequestId());
        if (StringUtil.isNotBlank(param.getOrderGoodsId())) {
            mtBookOrder.setGoodsId(Integer.parseInt(param.getOrderGoodsId()));
        }
        if (StringUtil.isNotBlank(param.getStaffId())) {
            try {
                mtBookOrder.setServiceStaffId(Integer.parseInt(param.getStaffId()));
            } catch (NumberFormatException ignored) {
            }
        }
        MtBookOrder result = bookOrderService.addBookOrder(mtBookOrder);
        return getSuccessResult(result);
    }

    /**
     * 获取我的预约
     */
    @Operation(summary="获取我的预约")
    @RequestMapping(value = "/myBook", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject myBook(HttpServletRequest request) {
        String status = request.getParameter("status") == null ? "" : request.getParameter("status");
        BookOrderPage bookOrderPage = new BookOrderPage();
        Integer merchantId = merchantService.getMerchantId(request.getHeader("merchantNo"));
        if (merchantId > 0) {
            bookOrderPage.setMerchantId(merchantId);
        }
        UserInfo loginInfo = TokenUtil.getUserInfo();
        bookOrderPage.setUserId(loginInfo.getId());
        if (StringUtil.isNotEmpty(status)) {
            bookOrderPage.setStatus(status);
        }

        PaginationResponse<BookOrderDto> paginationResponse = bookOrderService.queryBookOrderListByPagination(bookOrderPage);
        Map<String, Object> result = new HashMap<>();
        result.put("content", paginationResponse.getContent());
        result.put("pageSize", paginationResponse.getPageSize());
        result.put("pageNumber", paginationResponse.getCurrentPage());
        result.put("totalRow", paginationResponse.getTotalElements());
        result.put("totalPage", paginationResponse.getTotalPages());
        result.put("statusList", BookStatusEnum.getBookStatusList(BookStatusEnum.DELETE.getKey(), BookStatusEnum.EXPIRE.getKey()));
        return getSuccessResult(result);
    }

    /**
     * 取消预约（距开餐达到取消截止时间方可自助取消）
     */
    @Operation(summary="取消预约")
    @RequestMapping(value = "/cancel", method = RequestMethod.GET)
    @CrossOrigin
    public ResponseObject cancel(HttpServletRequest request) throws BusinessCheckException {
        String bookId = request.getParameter("bookId");
        String remark = request.getParameter("remark") == null ? "会员取消" : request.getParameter("remark");
        UserInfo userInfo = TokenUtil.getUserInfo();

        if (StringUtil.isEmpty(bookId)) {
            return getFailureResult(2000, "订单不能为空");
        }
        MtBookOrder bookOrder = bookOrderService.getBookOrderById(Integer.parseInt(bookId));
        if (bookOrder == null || !bookOrder.getUserId().equals(userInfo.getId())) {
            return getFailureResult(2000, "预约信息有误");
        }
        Boolean result = bookOrderService.cancelBook(bookOrder.getId(), remark, true);
        return getSuccessResult(result);
    }

    /**
     * 获取我的预约详情
     */
    @Operation(summary="获取我的预约详情")
    @RequestMapping(value = "/myBookDetail", method = RequestMethod.POST)
    @CrossOrigin
    public ResponseObject myBookDetail(@RequestBody BookDetailParam param) {
        UserInfo userInfo = TokenUtil.getUserInfo();
        Integer bookId = param.getBookId() == null ? 0 : param.getBookId();
        BookOrderDto bookInfo = bookOrderService.getBookDetail(bookId);
        if (bookInfo == null || !userInfo.getId().equals(bookInfo.getUserId())) {
            return getFailureResult(2000, "预约信息有误");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("bookInfo", bookInfo);
        return getSuccessResult(result);
    }

    private Integer resolveMerchantIdByStore(Integer storeId, Integer fallback) {
        if (storeId != null && storeId > 0) {
            MtStore store = storeService.queryStoreById(storeId);
            if (store != null && store.getMerchantId() != null && store.getMerchantId() > 0) {
                return store.getMerchantId();
            }
        }
        return fallback;
    }

    private Integer resolveMerchantId(HttpServletRequest request) {
        String merchantNo = request.getHeader("merchantNo");
        if (StringUtil.isNotEmpty(merchantNo)) {
            Integer merchantId = merchantService.getMerchantId(merchantNo);
            if (merchantId != null && merchantId > 0) {
                return merchantId;
            }
        }
        String storeId = request.getHeader("storeId");
        if (StringUtil.isNotEmpty(storeId)) {
            MtStore store = storeService.queryStoreById(Integer.parseInt(storeId));
            if (store != null && store.getMerchantId() != null) {
                return store.getMerchantId();
            }
        }
        return 0;
    }

    private Map<String, Object> buildRules(BookSettingDto setting) {
        Map<String, Object> rules = new HashMap<>();
        if (setting == null) {
            return rules;
        }
        rules.put("enabled", bookService.isBookEnabled(setting));
        rules.put("daysAhead", setting.getDaysAhead());
        rules.put("leadMin", setting.getLeadMin());
        rules.put("autoReleaseMin", setting.getAutoReleaseMin());
        rules.put("cancelBeforeH", setting.getCancelBeforeH());
        rules.put("maxPerPhone", setting.getMaxPerPhone());
        rules.put("weekDays", setting.getWeekDays());
        return rules;
    }
}

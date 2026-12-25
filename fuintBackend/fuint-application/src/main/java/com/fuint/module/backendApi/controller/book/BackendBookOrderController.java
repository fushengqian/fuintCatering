package com.fuint.module.backendApi.controller.book;

import com.fuint.common.dto.book.BookOrderDto;
import com.fuint.common.dto.common.ParamDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.BookStatusEnum;
import com.fuint.common.param.BookOrderPage;
import com.fuint.common.param.StatusParam;
import com.fuint.common.service.BookOrderService;
import com.fuint.common.service.BookService;
import com.fuint.common.service.SettingService;
import com.fuint.common.service.StoreService;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtBookOrder;
import com.fuint.repository.model.MtStore;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 预约记录管理controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="管理端-预约订单相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/backendApi/bookOrder")
public class BackendBookOrderController extends BaseController {

    private BookOrderService bookOrderService;

    private BookService bookService;

    private SettingService settingService;

    private StoreService storeService;

    /**
     * 预约记录列表查询（含当日指标与时段容量概览）
     */
    @Operation(summary="预约记录列表查询")
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject list(@ModelAttribute BookOrderPage bookOrderPage) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0) {
            bookOrderPage.setMerchantId(accountInfo.getMerchantId());
        }
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            bookOrderPage.setStoreId(accountInfo.getStoreId());
        }
        bookService.releaseExpired(bookOrderPage.getMerchantId(), bookOrderPage.getStoreId());

        PaginationResponse<BookOrderDto> paginationResponse = bookOrderService.queryBookOrderListByPagination(bookOrderPage);
        List<MtStore> storeList = storeService.getActiveStoreList(accountInfo.getMerchantId(), accountInfo.getStoreId(), null);
        List<ParamDto> bookStatusList = BookStatusEnum.getBookStatusList(BookStatusEnum.DELETE.getKey());

        Map<String, Object> result = new HashMap<>();
        result.put("dataList", paginationResponse);
        result.put("imagePath", settingService.getUploadBasePath());
        result.put("storeList", storeList);
        result.put("bookStatusList", bookStatusList);
        result.put("overview", bookService.getBookOverview(bookOrderPage.getMerchantId(), bookOrderPage.getStoreId(), bookOrderPage.getServiceDate()));
        return getSuccessResult(result);
    }

    /**
     * 更新预约订单状态（含到店核销分配桌码）
     */
    @Operation(summary="更新预约订单状态")
    @RequestMapping(value = "/updateStatus", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject updateStatus(@RequestBody StatusParam params) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        MtBookOrder mtBookOrder = bookOrderService.getBookOrderById(params.getId());
        if (mtBookOrder == null) {
            return getFailureResult(201);
        }
        mtBookOrder.setOperator(accountInfo.getAccountName());
        mtBookOrder.setStatus(params.getStatus());
        if (params.getTableId() != null && params.getTableId() > 0) {
            mtBookOrder.setBookId(params.getTableId());
        }
        if (params.getRemark() != null) {
            mtBookOrder.setRemark(params.getRemark());
        }
        bookOrderService.updateBookOrder(mtBookOrder, accountInfo);
        return getSuccessResult(true);
    }

    /**
     * 取消预约订单
     */
    @Operation(summary="取消预约订单")
    @RequestMapping(value = "/cancel", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject cancel(@RequestBody StatusParam params) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        MtBookOrder mtBookOrder = bookOrderService.getBookOrderById(params.getId());
        if (mtBookOrder == null) {
            return getFailureResult(201);
        }
        String remark = params.getRemark() == null ? "后台取消" : params.getRemark();
        bookOrderService.cancelBook(mtBookOrder.getId(), remark, false);
        return getSuccessResult(true);
    }

    /**
     * 保存预约订单（后台代客预约）
     */
    @Operation(summary="保存预约订单")
    @RequestMapping(value = "/save", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject saveHandler(@RequestBody BookOrderDto bookOrderDto) throws BusinessCheckException, ParseException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        MtBookOrder mtBookOrder = new MtBookOrder();
        BeanUtils.copyProperties(bookOrderDto, mtBookOrder);
        mtBookOrder.setOperator(accountInfo.getAccountName());
        mtBookOrder.setMerchantId(accountInfo.getMerchantId());
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            mtBookOrder.setStoreId(accountInfo.getStoreId());
        }
        if (bookOrderDto.getId() != null && bookOrderDto.getId() > 0) {
            bookOrderService.updateBookOrder(mtBookOrder, accountInfo);
        } else {
            bookOrderService.addBookOrder(mtBookOrder);
        }
        return getSuccessResult(true);
    }

    /**
     * 获取预约订单详情
     */
    @Operation(summary="获取预约订单详情")
    @RequestMapping(value = "/info/{id}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject info(@PathVariable("id") Integer id) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        MtBookOrder mtBookOrder = bookOrderService.getBookOrderById(id);
        if (mtBookOrder == null) {
            return getFailureResult(201);
        }
        if (accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0
                && !mtBookOrder.getMerchantId().equals(accountInfo.getMerchantId())) {
            return getFailureResult(1004);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("mtBookOrder", mtBookOrder);
        result.put("bookInfo", bookOrderService.getBookDetail(id));
        return getSuccessResult(result);
    }
}

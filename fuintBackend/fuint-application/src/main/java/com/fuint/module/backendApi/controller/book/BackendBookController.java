package com.fuint.module.backendApi.controller.book;

import com.fuint.common.dto.book.BookSettingDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.StatusEnum;
import com.fuint.common.service.BookService;
import com.fuint.common.service.StoreService;
import com.fuint.common.service.TableService;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.MtStore;
import com.fuint.repository.model.MtTable;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 预约设置与容量管理controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="管理端-预约相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/backendApi/book")
public class BackendBookController extends BaseController {

    private BookService bookService;

    private StoreService storeService;

    private TableService tableService;

    /**
     * 获取门店预约设置与规则
     */
    @Operation(summary="获取门店预约设置与规则")
    @RequestMapping(value = "/setting", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index') or @pms.hasPermission('table:index')")
    public ResponseObject setting(@RequestParam(value = "storeId", required = false) Integer storeId) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        Integer currentStoreId = storeId != null && storeId > 0 ? storeId : (accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId());

        BookSettingDto setting = currentStoreId > 0 ? bookService.getBookSetting(merchantId, currentStoreId) : null;
        if (setting == null) {
            setting = new BookSettingDto();
        }
        Integer filterStoreId = accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0 ? accountInfo.getStoreId() : null;
        List<MtStore> storeList = storeService.getActiveStoreList(merchantId, filterStoreId, null);

        Map<String, Object> result = new HashMap<>();
        result.put("setting", setting);
        result.put("storeId", currentStoreId);
        result.put("storeList", storeList);
        return getSuccessResult(result);
    }

    /**
     * 保存门店预约设置与规则
     */
    @Operation(summary="保存门店预约设置与规则")
    @RequestMapping(value = "/setting", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index') or @pms.hasPermission('table:index')")
    public ResponseObject saveSetting(@RequestParam(value = "storeId", required = false) Integer storeId,
                                      @RequestBody BookSettingDto setting) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        Integer currentStoreId = storeId != null && storeId > 0 ? storeId : (accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId());
        if (currentStoreId <= 0) {
            return getFailureResult(201, "请先选择门店");
        }
        bookService.saveBookSetting(merchantId, currentStoreId, setting, accountInfo.getAccountName());
        return getSuccessResult(true);
    }

    /**
     * 释放超时未确认的预约单
     */
    @Operation(summary="释放超时未确认的预约单")
    @RequestMapping(value = "/releaseExpired", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject releaseExpired(@RequestParam(value = "storeId", required = false) Integer storeId) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        Integer currentStoreId = storeId != null && storeId > 0 ? storeId : (accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId());
        int count = bookService.releaseExpired(merchantId, currentStoreId);
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return getSuccessResult(result);
    }

    /**
     * 门店启用桌码列表（到店核销时分配桌码用，非会员端座位偏好）
     */
    @Operation(summary="门店启用桌码列表")
    @RequestMapping(value = "/tables", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('book:index')")
    public ResponseObject tables(@RequestParam(value = "storeId", required = false) Integer storeId) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer merchantId = accountInfo.getMerchantId() == null ? 0 : accountInfo.getMerchantId();
        Integer currentStoreId = storeId != null && storeId > 0 ? storeId : (accountInfo.getStoreId() == null ? 0 : accountInfo.getStoreId());
        List<MtTable> tableList = new ArrayList<>();
        if (currentStoreId > 0) {
            Map<String, Object> params = new HashMap<>();
            params.put("merchantId", merchantId);
            params.put("storeId", currentStoreId);
            params.put("status", StatusEnum.ENABLED.getKey());
            tableList = tableService.queryTableListByParams(params);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("tableList", tableList);
        return getSuccessResult(result);
    }
}

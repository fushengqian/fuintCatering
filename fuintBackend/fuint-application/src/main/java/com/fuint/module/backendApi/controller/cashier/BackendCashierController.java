package com.fuint.module.backendApi.controller.cashier;

import com.fuint.common.Constants;
import com.fuint.common.dto.cashier.HangUpDto;
import com.fuint.common.dto.cashier.TableDetail;
import com.fuint.common.dto.goods.GoodsDto;
import com.fuint.common.dto.goods.GoodsSkuDto;
import com.fuint.common.dto.goods.GoodsSpecChildDto;
import com.fuint.common.dto.goods.GoodsSpecItemDto;
import com.fuint.common.dto.recharge.RechargeRuleDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.BalanceSettingEnum;
import com.fuint.common.enums.PlatformTypeEnum;
import com.fuint.common.enums.SettingTypeEnum;
import com.fuint.common.enums.StatusEnum;
import com.fuint.common.enums.TableUseStatusEnum;
import com.fuint.common.enums.YesOrNoEnum;
import com.fuint.common.param.RechargeParam;
import com.fuint.common.param.RemoveGoodsParam;
import com.fuint.common.param.TableParam;
import com.fuint.common.param.TurnTableParam;
import com.fuint.common.service.*;
import com.fuint.common.util.PhoneFormatCheckUtils;
import com.fuint.common.util.TokenUtil;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.web.BaseController;
import com.fuint.framework.web.ResponseObject;
import com.fuint.repository.model.*;
import com.fuint.utils.StringUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import lombok.AllArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 收银管理controller
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Tag(name="管理端-收银台相关接口")
@RestController
@AllArgsConstructor
@RequestMapping(value = "/backendApi/cashier")
public class BackendCashierController extends BaseController {

    /**
     * 商品类别服务接口
     */
    private CateService cateService;

    /**
     * 购物车服务接口
     * */
    private CartService cartService;

    /**
     * 商品服务接口
     */
    private GoodsService goodsService;

    /**
     * 店铺服务接口
     */
    private StoreService storeService;

    /**
     * 订单服务接口
     * */
    private OrderService orderService;

    /**
     * 系统设置服务接口
     */
    private SettingService settingService;

    /**
     * 会员服务接口
     */
    private MemberService memberService;

    /**
     * 会员等级服务接口
     */
    private UserGradeService userGradeService;

    /**
     * 商户接口
     */
    private MerchantService merchantService;

    /**
     * 桌码服务接口
     */
    private TableService tableService;

    /**
     * 桌码区域服务接口
     */
    private TableAreaService tableAreaService;

    /**
     * 收银台初始化
     */
    @Operation(summary="收银台初始化")
    @RequestMapping(value = "/init/{userId}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject init(HttpServletRequest request, @PathVariable("userId") Integer userId) {
        Integer page = request.getParameter("page") == null ? Constants.PAGE_NUMBER : Integer.parseInt(request.getParameter("page"));
        Integer pageSize = request.getParameter("pageSize") == null ? Constants.PAGE_SIZE : Integer.parseInt(request.getParameter("pageSize"));
        Integer cateId = request.getParameter("cateId") == null ? 0 : Integer.parseInt(request.getParameter("cateId"));

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer storeId = (accountInfo.getStoreId() == null || accountInfo.getStoreId() < 1) ? 0 : accountInfo.getStoreId();
        MtStore storeInfo = null;
        if (storeId == null || storeId < 1) {
            MtMerchant mtMerchant = merchantService.queryMerchantById(accountInfo.getMerchantId());
            if (mtMerchant != null) {
                storeInfo = storeService.getDefaultStore(mtMerchant.getNo());
            }
        } else {
            storeInfo = storeService.queryStoreById(storeId);
        }
        if (storeInfo == null && (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() <= 0)) {
            storeInfo = storeService.getDefaultStore(null);
        }
        if (storeInfo != null) {
            storeId = storeInfo.getId();
        }
        MtUser memberInfo = null;
        if (userId != null && userId > 0) {
            memberInfo = memberService.queryMemberById(userId);
        }

        List<MtGoodsCate> cateList = cateService.getCateList(accountInfo.getMerchantId(), storeId, null, StatusEnum.ENABLED.getKey());
        Map<String, Object> goodsData = goodsService.getStoreGoodsList(storeId, "", PlatformTypeEnum.PC.getCode(), cateId, page, pageSize);

        Map<String, Object> result = new HashMap<>();
        result.put("imagePath", settingService.getUploadBasePath());
        result.put("storeInfo", storeInfo);
        result.put("memberInfo", memberInfo);
        result.put("accountInfo", accountInfo);
        result.put("goodsList", goodsData.get("goodsList"));
        result.put("totalGoods", goodsData.get("total"));
        result.put("cateList", cateList);
        result.put("areaList", tableAreaService.getActiveAreaList(accountInfo.getMerchantId(), storeId));

        return getSuccessResult(result);
    }

    /**
     * 查询商品列表
     */
    @Operation(summary="查询商品列表")
    @RequestMapping(value = "/searchGoods", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject searchGoods(@RequestBody Map<String, Object> param) {
        String keyword =  param.get("keyword") == null ? "" : param.get("keyword").toString();

        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer storeId = accountInfo.getStoreId();

        if (storeId == null || storeId < 1) {
            MtMerchant mtMerchant = merchantService.queryMerchantById(accountInfo.getMerchantId());
            if (mtMerchant != null) {
                MtStore storeInfo = storeService.getDefaultStore(mtMerchant.getNo());
                if (storeInfo != null) {
                    storeId = storeInfo.getId();
                }
            }
        }

        Map<String, Object> goodsData = goodsService.getStoreGoodsList(storeId, keyword, PlatformTypeEnum.PC.getCode(), 0, 1, 100);
        return getSuccessResult(goodsData.get("goodsList"));
    }

    /**
     * 获取商品详情
     */
    @Operation(summary="获取商品详情")
    @RequestMapping(value = "/getGoodsInfo/{id}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getGoodsInfo(@PathVariable("id") Integer goodsId) {
        GoodsDto goodsInfo = goodsService.getGoodsDetail(goodsId, false);

        Map<String, Object> result = new HashMap<>();
        result.put("goodsInfo", goodsInfo);

        // 商品规格列表
        List<String> specNameArr = new ArrayList<>();
        List<Integer> specIdArr = new ArrayList<>();
        List<GoodsSpecItemDto> specArr = new ArrayList<>();

        // sku列表
        List<GoodsSkuDto> skuArr = new ArrayList<>();
        if (goodsInfo != null) {
            // 处理规格列表
            for (MtGoodsSpec mtGoodsSpec : goodsInfo.getSpecList()) {
                if (!specNameArr.contains(mtGoodsSpec.getName())) {
                    specNameArr.add(mtGoodsSpec.getName());
                    specIdArr.add(mtGoodsSpec.getId());
                }
            }

            for (int i = 0; i < specNameArr.size(); i++) {
                GoodsSpecItemDto item = new GoodsSpecItemDto();
                List<GoodsSpecChildDto> childList = new ArrayList<>();
                Integer specId = specIdArr.get(i) == null ? (i + 1) : specIdArr.get(i);
                String name = specNameArr.get(i);
                for (MtGoodsSpec mtGoodsSpec : goodsInfo.getSpecList()) {
                    if (mtGoodsSpec.getName().equals(name)) {
                        GoodsSpecChildDto child = new GoodsSpecChildDto();
                        child.setId(mtGoodsSpec.getId());
                        child.setName(mtGoodsSpec.getValue());
                        child.setChecked(true);
                        childList.add(child);
                    }
                }
                item.setId(specId);
                item.setName(name);
                item.setChild(childList);
                specArr.add(item);
            }

            // 处理sku列表
            for (MtGoodsSku mtGoodsSku : goodsInfo.getSkuList()) {
                GoodsSkuDto skuDto = new GoodsSkuDto();
                BeanUtils.copyProperties(mtGoodsSku, skuDto);
                List<MtGoodsSpec> specList = new ArrayList<>();
                String[] specIds = skuDto.getSpecIds().split("-");
                for (String specId : specIds) {
                    MtGoodsSpec spec = goodsService.getSpecDetail(Integer.parseInt(specId));
                    if (spec != null) {
                        specList.add(spec);
                    }
                }
                skuDto.setSpecList(specList);
                skuArr.add(skuDto);
            }
        }

        result.put("specList", specArr);
        result.put("skuList", skuArr);

        return getSuccessResult(result);
    }

    /**
     * 搜索会员信息
     */
    @Operation(summary="搜索会员信息")
    @RequestMapping(value = "/getMemberInfo", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getMemberInfo(@RequestBody Map<String, Object> param) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        String keyword = param.get("keyword") == null ? "" : param.get("keyword").toString();
        if (StringUtil.isEmpty(keyword)) {
            return getFailureResult(201);
        }

        MtUser userInfo = null;
        // 优先通过手机号、会员号、用户名查询，查不到再进行模糊匹配查找
        if (PhoneFormatCheckUtils.isChinaPhoneLegal(keyword)) {
            userInfo = memberService.queryMemberByMobile(accountInfo.getMerchantId(), keyword);
        } else {
            userInfo = memberService.queryMemberByUserNo(accountInfo.getMerchantId(), keyword);
            if (userInfo == null) {
                userInfo = memberService.queryMemberByName(accountInfo.getMerchantId(), keyword);
            }
        }
        if (userInfo == null) {
            List<MtUser> userList = memberService.searchMembers(accountInfo.getMerchantId(), keyword);
            if (userList != null && userList.size() > 0) {
                userInfo = userList.get(0);
            }
        }

        if (userInfo != null && accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0) {
            if (!accountInfo.getMerchantId().equals(userInfo.getMerchantId())) {
                return getFailureResult(1004);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("memberInfo", userInfo);
        return getSuccessResult(result);
    }

    /**
     * 获取会员信息
     */
    @Operation(summary="获取会员信息")
    @RequestMapping(value = "/getMemberInfoById/{userId}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getMemberInfoById(@PathVariable("userId") String userId) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (StringUtil.isEmpty(userId)) {
            return getFailureResult(201);
        }

        MtUser userInfo = memberService.queryMemberById(Integer.parseInt(userId));
        if (userInfo != null && accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0 && !accountInfo.getMerchantId().equals(userInfo.getMerchantId())) {
            return getFailureResult(1004);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("memberInfo", userInfo);
        return getSuccessResult(result);
    }

    /**
     * 执行挂单
     */
    @Operation(summary="执行挂单")
    @RequestMapping(value = "/doHangUp", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject doHangUp(@RequestBody Map<String, Object> param) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        String cartIds = param.get("cartIds") == null ? "" : param.get("cartIds").toString();
        String tableId = param.get("tableId") == null ? "" : param.get("tableId").toString();
        String userId = param.get("userId") == null ? "" : param.get("userId").toString();

        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() <= 0) {
            return getFailureResult(201, "平台账号不能执行该操作");
        }

        String isVisitor = YesOrNoEnum.NO.getKey();
        if (StringUtil.isEmpty(userId)) {
            isVisitor = YesOrNoEnum.YES.getKey();
        }

        if (StringUtil.isNotEmpty(cartIds)) {
            String[] ids = cartIds.split(",");
            if (ids.length > 0) {
                for (int i = 0; i < ids.length; i++) {
                     cartService.setTableId(Integer.parseInt(ids[i]), Integer.parseInt(tableId), isVisitor);
                }
            }
        }

        return getSuccessResult(true);
    }

    /**
     * 获取挂单列表
     */
    @Operation(summary="获取挂单列表")
    @RequestMapping(value = "/getHangUpList", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getHangUpList(TableParam tableParam) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0) {
            tableParam.setMerchantId(accountInfo.getMerchantId());
        }
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            tableParam.setStoreId(accountInfo.getStoreId());
        }
        List<HangUpDto> tableList = tableService.getHangUpList(tableParam);
        return getSuccessResult(tableList);
    }

    /**
     * 获取桌台区域列表
     */
    @Operation(summary="获取桌台区域列表")
    @RequestMapping(value = "/getTableAreaList", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getTableAreaList() {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        Integer storeId = (accountInfo.getStoreId() == null || accountInfo.getStoreId() < 1) ? 0 : accountInfo.getStoreId();
        return getSuccessResult(tableAreaService.getActiveAreaList(accountInfo.getMerchantId(), storeId));
    }

    /**
     * 获取桌台列表
     */
    @Operation(summary="获取桌台列表")
    @RequestMapping(value = "/getTableList", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getTableList(TableParam tableParam) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0) {
            tableParam.setMerchantId(accountInfo.getMerchantId());
        }
        if (accountInfo.getStoreId() != null && accountInfo.getStoreId() > 0) {
            tableParam.setStoreId(accountInfo.getStoreId());
        }
        return getSuccessResult(tableService.getTableList(tableParam));
    }

    /**
     * 获取桌台详情
     */
    @Operation(summary="获取桌台详情")
    @RequestMapping(value = "/getTableDetail/{tableId}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getTableDetail(@PathVariable("tableId") Integer tableId) {
        TableDetail tableDetail = tableService.getTableDetail(tableId);
        return getSuccessResult(tableDetail);
    }

    /**
     * 清空桌台
     */
    @Operation(summary="清空桌台")
    @RequestMapping(value = "/cleanTable/{tableId}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject cleanTable(@PathVariable("tableId") Integer tableId) {
        if (tableId == null || tableId <= 0) {
            return getFailureResult(201);
        }
        cartService.removeCartByTableId(tableId);
        orderService.removeTakenTableId(tableId);
        tableService.updateUseStatus(tableId, TableUseStatusEnum.AVAILABLE.getKey(), null);
        return getSuccessResult(true);
    }

    /**
     * 桌台转台
     */
    @Operation(summary="桌台转台")
    @RequestMapping(value = "/turnTable", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject turnTable(@RequestBody TurnTableParam param) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() <= 0) {
            return getFailureResult(201, "平台账号不能执行该操作");
        }
        tableService.turnTable(param);
        return getSuccessResult(true);
    }

    /**
     * 取消商品
     */
    @Operation(summary="取消商品")
    @RequestMapping(value = "/removeGoods", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject removeGoods(@RequestBody RemoveGoodsParam param) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo.getMerchantId() == null || accountInfo.getMerchantId() <= 0) {
            return getFailureResult(201, "平台账号不能执行该操作");
        }
        orderService.removeGoods(param);
        return getSuccessResult(true);
    }

    /**
     * 获取会员可付费升级的等级列表
     */
    @Operation(summary="获取会员可付费升级的等级列表")
    @RequestMapping(value = "/gradeList/{userId}", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject getUpgradeGradeList(@PathVariable("userId") Integer userId) {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        MtUser userInfo = memberService.queryMemberById(userId);
        if (userInfo == null) {
            return getFailureResult(2000, "该会员信息不存在");
        }

        // 校验会员和店员是否同商户
        if (!accountInfo.getMerchantId().equals(userInfo.getMerchantId())) {
            return getFailureResult(2000, "该会员不属于当前商户");
        }

        // 获取可付费升级的等级列表
        List<MtUserGrade> gradeList = userGradeService.getPayUserGradeList(accountInfo.getMerchantId(), userInfo);

        // 获取当前等级信息
        MtUserGrade currentGrade = null;
        if (userInfo.getGradeId() != null && userInfo.getGradeId() > 0) {
            currentGrade = userGradeService.queryUserGradeById(accountInfo.getMerchantId(), userInfo.getGradeId(), userInfo.getId());
        }

        Map<String, Object> data = new HashMap<>();
        Map<String, Object> memberInfo = new HashMap<>();
        memberInfo.put("id", userInfo.getId());
        memberInfo.put("name", userInfo.getName());
        memberInfo.put("mobile", userInfo.getMobile());
        memberInfo.put("avatar", userInfo.getAvatar());
        memberInfo.put("currentGrade", currentGrade);
        memberInfo.put("endTime", userInfo.getEndTime());
        data.put("memberInfo", memberInfo);
        data.put("gradeList", gradeList);

        return getSuccessResult(data);
    }

    /**
     * 获取会员充值方案
     */
    @Operation(summary="获取会员充值方案")
    @RequestMapping(value = "/rechargeSetting", method = RequestMethod.GET)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject rechargeSetting() {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null) {
            return getFailureResult(1001);
        }

        List<MtSetting> settingList = settingService.getSettingList(accountInfo.getMerchantId(), SettingTypeEnum.BALANCE.getKey());
        List<RechargeRuleDto> ruleList = new ArrayList<>();
        String status = StatusEnum.DISABLE.getKey();
        String remark = "";
        for (MtSetting setting : settingList) {
            if (setting.getName().equals(BalanceSettingEnum.RECHARGE_RULE.getKey())) {
                status = setting.getStatus();
                if (StatusEnum.ENABLED.getKey().equals(setting.getStatus()) && StringUtil.isNotEmpty(setting.getValue())) {
                    String[] items = setting.getValue().split(",");
                    for (String value : items) {
                        String[] el = value.split("_");
                        if (el.length >= 2) {
                            RechargeRuleDto ruleDto = new RechargeRuleDto();
                            ruleDto.setRechargeAmount(el[0]);
                            ruleDto.setGiveAmount(el[1]);
                            if (el.length >= 3) {
                                ruleDto.setGiveCouponIds(el[2]);
                            }
                            ruleList.add(ruleDto);
                        }
                    }
                }
            } else if (setting.getName().equals(BalanceSettingEnum.RECHARGE_REMARK.getKey())) {
                remark = setting.getValue();
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("ruleList", ruleList);
        result.put("status", status);
        result.put("remark", remark);

        return getSuccessResult(result);
    }

    /**
     * 收银台提交会员充值订单
     */
    @Operation(summary="提交会员充值订单")
    @RequestMapping(value = "/doRecharge", method = RequestMethod.POST)
    @CrossOrigin
    @PreAuthorize("@pms.hasPermission('cashier:index')")
    public ResponseObject doRecharge(HttpServletRequest request, @RequestBody RechargeParam rechargeParam) throws BusinessCheckException {
        AccountInfo accountInfo = TokenUtil.getAccountInfo();
        if (accountInfo == null || accountInfo.getMerchantId() == null || accountInfo.getMerchantId() <= 0) {
            return getFailureResult(201, "平台账号不能执行该操作");
        }

        Integer memberId = rechargeParam.getMemberId() == null ? 0 : rechargeParam.getMemberId();
        if (memberId <= 0) {
            return getFailureResult(201, "请先选择要充值的会员");
        }

        MtUser memberInfo = memberService.queryMemberById(memberId);
        if (memberInfo == null) {
            return getFailureResult(201, "该会员信息不存在");
        }
        if (!accountInfo.getMerchantId().equals(memberInfo.getMerchantId())) {
            return getFailureResult(201, "该会员不属于当前商户");
        }

        // 生成充值订单，返回后由收银台发起支付（扫码枪收款等）
        MtOrder mtOrder = orderService.doRecharge(request, rechargeParam);

        Map<String, Object> result = new HashMap<>();
        result.put("orderInfo", mtOrder);

        return getSuccessResult(result);
    }
}
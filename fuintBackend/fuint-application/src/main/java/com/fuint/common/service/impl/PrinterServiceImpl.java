package com.fuint.common.service.impl;

import java.math.BigDecimal;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fuint.common.dto.goods.GoodsSpecValueDto;
import com.fuint.common.dto.order.OrderGoodsDto;
import com.fuint.common.dto.order.UserOrderDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.*;
import com.fuint.common.param.PrinterPage;
import com.fuint.common.service.MemberService;
import com.fuint.common.service.PrinterService;
import com.fuint.common.service.SettingService;
import com.fuint.common.util.HashSignUtil;
import com.fuint.common.util.NoteFormatter;
import com.fuint.common.util.PrinterUtil;
import com.fuint.common.vo.printer.*;
import com.fuint.framework.annoation.OperationServiceLog;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.repository.mapper.MtPrinterMapper;
import com.fuint.repository.model.MtPrinter;
import com.fuint.repository.model.MtSetting;
import com.fuint.repository.model.MtStore;
import com.fuint.repository.model.MtUser;
import com.fuint.utils.StringUtil;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.*;

/**
 * 打印机服务接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Service
@AllArgsConstructor(onConstructor_= {@Lazy})
public class PrinterServiceImpl extends ServiceImpl<MtPrinterMapper, MtPrinter> implements PrinterService {

    private static final Logger logger = LoggerFactory.getLogger(PrinterServiceImpl.class);

    /**
     * 云打印纸宽：统一按 58mm 排版（32字节/行），80mm 打印机同样可打，只是内容偏窄留白
     * 若整店换成 80mm 打印机，改为 NoteFormatter.PAPER_WIDTH_80 即可
     */
    private static final Integer PRINT_PAPER_WIDTH = NoteFormatter.PAPER_WIDTH_58;

    private MtPrinterMapper mtPrinterMapper;

    /**
     * 系统配置服务接口
     * */
    private SettingService settingService;

    /**
     * 会员服务接口
     * */
    private MemberService memberService;

    /**
     * 环境变量
     * */
    private Environment env;

    /**
     * 分页查询数据列表
     *
     * @param printerPage
     * @return
     */
    @Override
    public PaginationResponse<MtPrinter> queryPrinterListByPagination(PrinterPage printerPage) {
        Page<MtPrinter> pageHelper = PageHelper.startPage(printerPage.getPage(), printerPage.getPageSize());
        LambdaQueryWrapper<MtPrinter> lambdaQueryWrapper = Wrappers.lambdaQuery();
        lambdaQueryWrapper.ne(MtPrinter::getStatus, StatusEnum.DISABLE.getKey());

        String status = printerPage.getStatus();
        if (StringUtils.isNotBlank(status)) {
            lambdaQueryWrapper.eq(MtPrinter::getStatus, status);
        }
        Integer merchantId = printerPage.getMerchantId();
        if (merchantId != null && merchantId > 0) {
            lambdaQueryWrapper.eq(MtPrinter::getMerchantId, merchantId);
        }
        Integer storeId = printerPage.getStoreId();
        if (storeId != null && storeId > 0) {
            lambdaQueryWrapper.and(wq -> wq
                    .eq(MtPrinter::getStoreId, 0)
                    .or()
                    .eq(MtPrinter::getStoreId, storeId));
        }
        String sn = printerPage.getSn();
        if (StringUtils.isNotBlank(sn)) {
            lambdaQueryWrapper.eq(MtPrinter::getSn, sn);
        }
        String name = printerPage.getName();
        if (StringUtils.isNotBlank(name)) {
            lambdaQueryWrapper.like(MtPrinter::getName, name);
        }
        String autoPrint = printerPage.getAutoPrint();
        if (StringUtils.isNotBlank(autoPrint)) {
            lambdaQueryWrapper.eq(MtPrinter::getAutoPrint, autoPrint);
        }

        lambdaQueryWrapper.orderByAsc(MtPrinter::getId);
        List<MtPrinter> dataList = mtPrinterMapper.selectList(lambdaQueryWrapper);

        PageRequest pageRequest = PageRequest.of(printerPage.getPage(), printerPage.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<MtPrinter> paginationResponse = new PaginationResponse(pageImpl, MtPrinter.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);

        return paginationResponse;
    }

    /**
     * 添加打印机
     *
     * @param mtPrinter 打印机信息
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "新增打印机")
    public MtPrinter addPrinter(MtPrinter mtPrinter) throws BusinessCheckException {
        mtPrinter.setStatus(StatusEnum.ENABLED.getKey());
        mtPrinter.setUpdateTime(new Date());
        mtPrinter.setCreateTime(new Date());
        if (mtPrinter.getMerchantId() == null || mtPrinter.getMerchantId() < 1) {
            throw new BusinessCheckException("平台方帐号无法执行该操作，请使用商户帐号操作");
        }
        if (StringUtil.isEmpty(mtPrinter.getType())) {
            mtPrinter.setType(PrinterTypeEnum.ORDER.getKey());
        }
        Integer printerId = mtPrinterMapper.insert(mtPrinter);
        if (printerId > 0) {
            // 添加云打印机
            if (mtPrinter.getSn() != null && mtPrinter.getName() != null) {
                AddPrinterRequest restRequest = new AddPrinterRequest();
                createRequestHeader(mtPrinter.getMerchantId(), restRequest);
                AddPrinterRequestItem item = new AddPrinterRequestItem();
                item.setName(mtPrinter.getName());
                item.setSn(mtPrinter.getSn());
                AddPrinterRequestItem[] items = { item };
                restRequest.setItems(items);
                PrinterUtil.addPrinters(restRequest);
            }
            return mtPrinter;
        } else {
            logger.error("新增打印机数据失败.");
            throw new BusinessCheckException("新增打印机数据失败");
        }
    }

    /**
     * 打印订单
     *
     * @param orderInfo 订单信息
     * @param autoPrint 自动打印
     * @param beforePay 支付前打印
     * @param afterPay 支付后打印
     * @param goodsIds 打印的商品Id
     * @throws Exception
     * @return
     * */
    @Override
    public Boolean printOrder(UserOrderDto orderInfo, boolean autoPrint, boolean beforePay, boolean afterPay, List<Integer> goodsIds) throws Exception {
        if (orderInfo == null) {
            return false;
        }
        logger.info("云打印订单信息，订单编号：{}，所属店铺：{}", orderInfo.getOrderSn(), orderInfo.getStoreInfo().getName());
        PrintRequest printRequest = new PrintRequest();
        createRequestHeader(orderInfo.getMerchantId(), printRequest);
        if (orderInfo.getStoreInfo() == null) {
            logger.error("云打印订单失败：订单所属店铺信息为空");
            throw new BusinessCheckException("打印订单失败：订单所属店铺信息为空！");
        }

        // 获取打印机列表
        Map<String, Object> params = new HashMap<>();
        params.put("storeId", orderInfo.getStoreInfo().getId());
        params.put("status", StatusEnum.ENABLED.getKey());
        params.put("type", PrinterTypeEnum.ORDER.getKey());

        if (autoPrint) {
            params.put("autoPrint", YesOrNoEnum.YES.getKey());
        }

        if (beforePay) {
            params.put("beforePay", YesOrNoEnum.YES.getKey());
        } else if (afterPay) {
            params.put("afterPay", YesOrNoEnum.YES.getKey());
        }

        List<MtPrinter> printers = queryPrinterListByParams(params);
        logger.info("printers params = {}， size = {}", JSON.toJSONString(params), printers.size());
        if (printers == null || printers.size() < 1) {
            logger.error("云打印订单失败：该店铺还没有添加云打印机！");
            throw new BusinessCheckException("打印失败：该店铺还没有添加云打印机！");
        }

        MtStore storeInfo = orderInfo.getStoreInfo();
        for (MtPrinter mtPrinter : printers) {
            printRequest.setSn(mtPrinter.getSn());

            StringBuilder printContent = new StringBuilder();
            printContent.append("<C>").append("<B>" + storeInfo.getName() + "</B>").append("<BR></C>");
            printContent.append("<BR>");

            // 分割线
            printContent.append(StringUtils.repeat("-", NoteFormatter.getRowByteLength(PRINT_PAPER_WIDTH))).append("<BR>");

            // 订单ID、单号、桌码
            printContent.append("<L>订单ID：").append(orderInfo.getId()).append("</L>");
            printContent.append("<BR>");
            printContent.append("<L>订单号：").append(orderInfo.getOrderSn()).append("</L>");
            if (orderInfo.getTableInfo() != null && StringUtil.isNotEmpty(orderInfo.getTableInfo().getCode())) {
                printContent.append("<BR>");
                printContent.append("<R><BOLD>桌码：").append(orderInfo.getTableInfo().getCode()).append("</BOLD></R>");
            }

            // 订单状态
            String payStatus = PayStatusEnum.WAIT.getValue();
            if (orderInfo.getPayStatus().equals(PayStatusEnum.SUCCESS.getKey())) {
                payStatus = PayStatusEnum.SUCCESS.getValue();
            }
            printContent.append("<BR>");
            printContent.append("<L>").append("支付状态：").append(payStatus).append("<BR></L>");

            // 分割线
            printContent.append(StringUtils.repeat("-", NoteFormatter.getRowByteLength(PRINT_PAPER_WIDTH))).append("<BR>");

            printContent.append(NoteFormatter.formatPrintOrderItemHeader(PRINT_PAPER_WIDTH)).append("<BR>");

            // 分割线
            printContent.append(StringUtils.repeat("-", NoteFormatter.getRowByteLength(PRINT_PAPER_WIDTH))).append("<BR>");

            // 商品列表
            if (orderInfo.getGoods() != null && orderInfo.getGoods().size() > 0) {
                for (OrderGoodsDto goodsDto : orderInfo.getGoods()) {
                     List<GoodsSpecValueDto> specList = goodsDto.getSpecList();
                     String name = goodsDto.getName();
                     List<String> specValue = new ArrayList<>();
                     if (specList != null && specList.size() > 0) {
                        for (GoodsSpecValueDto spec : specList) {
                            if (StringUtil.isNotEmpty(spec.getSpecValue())) {
                                specValue.add(spec.getSpecValue());
                            }
                        }
                        if (specValue.size() > 0) {
                            name = name + "(" + String.join(",", specValue) + ")";
                        }
                     }
                     if (goodsIds != null && goodsIds.size() > 0) {
                         if (goodsIds.contains(goodsDto.getGoodsId())) {
                             printContent.append(NoteFormatter.formatPrintOrderItem(name, goodsDto.getNum(), new BigDecimal(goodsDto.getPrice()), PRINT_PAPER_WIDTH));
                         }
                     } else {
                         printContent.append(NoteFormatter.formatPrintOrderItem(name, goodsDto.getNum(), new BigDecimal(goodsDto.getPrice()), PRINT_PAPER_WIDTH));
                     }
                }
            }

            // 会员订单，打印会员信息
            if (!YesOrNoEnum.YES.getKey().equals(orderInfo.getIsVisitor()) && orderInfo.getUserId() != null && orderInfo.getUserId() > 0) {
                String memberName = "";
                String memberMobile = "";
                MtUser memberInfo = memberService.queryMemberById(orderInfo.getUserId());
                if (memberInfo != null) {
                    memberName = StringUtil.isNotEmpty(memberInfo.getName()) ? memberInfo.getName() : "";
                    memberMobile = StringUtil.isNotEmpty(memberInfo.getMobile()) ? memberInfo.getMobile() : "";
                }
                // 会员信息为空时，取订单上已带的用户信息
                if (StringUtil.isEmpty(memberName) && orderInfo.getUserInfo() != null && StringUtil.isNotEmpty(orderInfo.getUserInfo().getName())) {
                    memberName = orderInfo.getUserInfo().getName();
                }
                if (StringUtil.isEmpty(memberMobile) && orderInfo.getUserInfo() != null && StringUtil.isNotEmpty(orderInfo.getUserInfo().getMobile())) {
                    memberMobile = orderInfo.getUserInfo().getMobile();
                }
                if (StringUtil.isNotEmpty(memberName) || StringUtil.isNotEmpty(memberMobile)) {
                    // 分割线
                    printContent.append(StringUtils.repeat("-", NoteFormatter.getRowByteLength(PRINT_PAPER_WIDTH))).append("<BR>");
                    printContent.append("<L>")
                            .append("会员名称：").append(StringUtil.isNotEmpty(memberName) ? memberName : "-").append("<BR>")
                            .append("会员手机：").append(StringUtil.isNotEmpty(memberMobile) ? memberMobile : "-").append("<BR>");
                }
            }

            // 分割线
            printContent.append(StringUtils.repeat("-", NoteFormatter.getRowByteLength(PRINT_PAPER_WIDTH))).append("<BR>");

            printContent.append("<R>").append("合计：").append(orderInfo.getPayAmount()).append("元").append("<BR></R>");

            // 配送订单，打印配送信息
            if (orderInfo.getOrderMode().equals(OrderModeEnum.EXPRESS.getKey())) {
                printContent.append("<BR>");
                printContent.append(StringUtils.repeat("-", NoteFormatter.getRowByteLength(PRINT_PAPER_WIDTH))).append("<BR>");
                printContent.append("<L>")
                        .append("配送姓名：").append(orderInfo.getAddress().getName()).append("<BR>")
                        .append("联系电话：").append(orderInfo.getAddress().getMobile()).append("<BR>")
                        .append("详细地址：").append(orderInfo.getAddress().getProvinceName() + orderInfo.getAddress().getCityName() + orderInfo.getAddress().getRegionName() + orderInfo.getAddress().getDetail()).append("<BR>");
            }

            printContent.append("<BR>");
            printContent.append("<L>")
                    .append("店铺地址：").append((orderInfo.getStoreInfo().getAddress() == null) ? "无" : orderInfo.getStoreInfo().getAddress()).append("<BR>")
                    .append("联系电话：").append((orderInfo.getStoreInfo().getPhone() == null) ? "无" : orderInfo.getStoreInfo().getPhone()).append("<BR>")
                    .append("下单时间：").append(orderInfo.getCreateTime()).append("<BR>")
                    .append("订单备注：").append(StringUtil.isEmpty(orderInfo.getRemark()) ? "无" : orderInfo.getRemark()).append("<BR>");

            // 网站二维码
            String webSite = env.getProperty("website.url");
            if (StringUtil.isNotEmpty(webSite)) {
                printContent.append("<C>").append("<QR>" + webSite + "</QR>").append("</C>");
            }

            printRequest.setContent(printContent.toString());
            printRequest.setCopies(1);
            printRequest.setVoice(2);
            printRequest.setMode(0);
            ObjectRestResponse<String> result = PrinterUtil.print(printRequest);
            if (result != null && result.getCode() != 0) {
                logger.error("云打印订单失败：" + result.getMsg());
                throw new BusinessCheckException("打印失败：" + result.getMsg());
            }
        }
        return true;
    }

    /**
     * 打印标签
     *
     * @param orderInfo 订单信息
     * @param autoPrint 自动打印
     * @param beforePay 支付前打印
     * @param afterPay 支付后打印
     * @param goodsIds 打印的商品Id
     * @throws Exception
     * @return
     * */
    @Override
    public Boolean printLabel(UserOrderDto orderInfo, boolean autoPrint, boolean beforePay, boolean afterPay, List<Integer> goodsIds) throws Exception {
        if (orderInfo == null) {
            return false;
        }
        logger.info("云打印标签信息，订单编号：{}，所属店铺：{}", orderInfo.getOrderSn(), orderInfo.getStoreInfo().getName());
        PrintRequest printRequest = new PrintRequest();
        createRequestHeader(orderInfo.getMerchantId(), printRequest);
        if (orderInfo.getStoreInfo() == null) {
            logger.error("云打印标签失败：订单所属店铺信息为空");
            throw new BusinessCheckException("打印标签失败：订单所属店铺信息为空！");
        }

        // 获取打印机列表
        Map<String, Object> params = new HashMap<>();
        params.put("storeId", orderInfo.getStoreInfo().getId());
        params.put("status", StatusEnum.ENABLED.getKey());
        params.put("type", PrinterTypeEnum.LABEL.getKey());

        if (autoPrint) {
            params.put("autoPrint", YesOrNoEnum.YES.getKey());
        }

        if (beforePay) {
            params.put("beforePay", YesOrNoEnum.YES.getKey());
        } else if (afterPay) {
            params.put("afterPay", YesOrNoEnum.YES.getKey());
        }

        List<MtPrinter> printers = queryPrinterListByParams(params);
        logger.info("printers params = {}， size = {}", JSON.toJSONString(params), printers.size());
        if (printers == null || printers.size() < 1) {
            logger.error("云打印标签失败：该店铺还没有添加云打印机！");
            throw new BusinessCheckException("打印失败：该店铺还没有添加云打印机！");
        }
        for (MtPrinter mtPrinter : printers) {
             printRequest.setSn(mtPrinter.getSn());
             StringBuilder printContent = new StringBuilder();
             // 商品列表
             if (orderInfo.getGoods() != null && orderInfo.getGoods().size() > 0) {
                 for (OrderGoodsDto goodsDto : orderInfo.getGoods()) {
                      String goodsName = goodsDto.getName();
                      String tableCode = (orderInfo.getTableInfo() != null ? orderInfo.getTableInfo().getCode() : ""); // 为空时直接设为空字符串
                      String remarkOrTime = (orderInfo.getRemark() != null ? orderInfo.getRemark() : orderInfo.getPayTime());
                      String goodsSpec = "";
                      if (goodsDto.getSpecList() != null && goodsDto.getSpecList().size() > 0) {
                          for (GoodsSpecValueDto spec : goodsDto.getSpecList()) {
                              if (StringUtil.isNotEmpty(spec.getSpecValue())) {
                                  goodsSpec += spec.getSpecValue() + ",";
                              }
                          }
                      }
                      printContent.append("<PAGE><SIZE>40,30</SIZE>");
                      // 1.桌号
                      if (tableCode != null && !tableCode.isEmpty()) {
                          printContent.append("<TEXT x=\"9\" y=\"10\" font=\"9\" w=\"1\" h=\"2\" r=\"0\">#" + tableCode + "</TEXT>");
                      }
                      // 2.商品名称
                      printContent.append("<TEXT x=\"60\" y=\"80\" font=\"9\" w=\"2\" h=\"2\" r=\"0\">" + goodsName + "</TEXT>");
                      // 3.循环打印商品规格（每个规格一行）
                      if (goodsSpec != null && !goodsSpec.isEmpty()) {
                          String[] specs = goodsSpec.split("[,;，；]");
                          int startY = 110; // 第一行规格的起始高度
                          int lineHeight = 35; // 每一行规格之间的间距
                          for (int i = 0; i < specs.length; i++) {
                               int currentY = startY + (i * lineHeight);
                               // 防溢出保护，超过 y=150 就不打印了
                               if (currentY < 150) {
                                   printContent.append("<TEXT x=\"60\" y=\"" + currentY + "\" font=\"9\" w=\"1\" h=\"1\" r=\"0\">" + specs[i] + "</TEXT>");
                               }
                          }
                      }
                      // 4. 备注或支付时间
                      printContent.append("<TEXT x=\"9\" y=\"170\" font=\"9\" w=\"1\" h=\"1\" r=\"0\">" + remarkOrTime + "</TEXT>");
                      printContent.append("</PAGE>");
                 }
             }
             printRequest.setContent(printContent.toString());
             printRequest.setCopies(1);
             printRequest.setVoice(2);
             printRequest.setMode(0);
             ObjectRestResponse<String> result = PrinterUtil.printLabel(printRequest);
             if (result != null && result.getCode() != 0) {
                 logger.error("云打印标签失败：" + result.getMsg());
                 throw new BusinessCheckException("打印失败：" + result.getMsg());
             }
        }
        return true;
    }

    /**
     * 根据ID获打印机取息
     *
     * @param id 打印机ID
     * @return
     */
    @Override
    public MtPrinter queryPrinterById(Integer id) {
        return mtPrinterMapper.selectById(id);
    }

    /**
     * 根据ID删除打印机
     *
     * @param  id 打印机ID
     * @param  accountInfo 操作人
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "删除打印机")
    public void deletePrinter(Integer id, AccountInfo accountInfo) throws BusinessCheckException {
        MtPrinter mtPrinter = queryPrinterById(id);
        if (null == mtPrinter) {
            return;
        }
        // 删除云打印机
        if (StringUtil.isNotEmpty(mtPrinter.getSn())) {
            DelPrinterRequest restRequest = new DelPrinterRequest();
            createRequestHeader(mtPrinter.getMerchantId(), restRequest);
            String[] snList = { mtPrinter.getSn() };
            restRequest.setSnlist(snList);
            PrinterUtil.delPrinters(restRequest);
        }
        mtPrinter.setStatus(StatusEnum.DISABLE.getKey());
        mtPrinter.setUpdateTime(new Date());
        mtPrinterMapper.updateById(mtPrinter);
    }

    /**
     * 修改打印机数据
     *
     * @param  mtPrinter 打印机参数
     * @param accountInfo 登录帐号
     * @throws BusinessCheckException
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "更新打印机")
    public MtPrinter updatePrinter(MtPrinter mtPrinter, AccountInfo accountInfo) throws BusinessCheckException {
        MtPrinter printer = queryPrinterById(mtPrinter.getId());
        BeanUtils.copyProperties(mtPrinter, printer);
        if (mtPrinter == null) {
            throw new BusinessCheckException("该打印机状态异常");
        }
        if (printer.getMerchantId() == null || printer.getMerchantId() < 1) {
            throw new BusinessCheckException("平台方帐号无法执行该操作，请使用商户帐号操作");
        }
        if (!printer.getMerchantId().equals(accountInfo.getMerchantId())) {
            throw new BusinessCheckException("不同商户，没有操作权限");
        }

        if (mtPrinter.getSn() != null && mtPrinter.getName() != null && !mtPrinter.getStatus().equals(StatusEnum.DISABLE.getKey())) {
            UpdPrinterRequest restRequest = new UpdPrinterRequest();
            createRequestHeader(mtPrinter.getMerchantId(), restRequest);
            restRequest.setName(mtPrinter.getName());
            restRequest.setSn(mtPrinter.getSn());
            PrinterUtil.updPrinter(restRequest);
        }
        if (mtPrinter.getStatus().equals(StatusEnum.DISABLE.getKey())) {
            deletePrinter(mtPrinter.getId(), accountInfo);
        }

        mtPrinter.setUpdateTime(new Date());
        mtPrinterMapper.updateById(printer);
        return printer;
    }

   /**
    * 根据条件搜索打印机
    *
    * @param params 查询参数
    * @return
    * */
    @Override
    public List<MtPrinter> queryPrinterListByParams(Map<String, Object> params) {
        String status = params.get("status") == null ? StatusEnum.ENABLED.getKey(): params.get("status").toString();
        String storeId = params.get("storeId") == null ? "" : params.get("storeId").toString();
        String merchantId = params.get("merchantId") == null ? "" : params.get("merchantId").toString();
        String sn = params.get("sn") == null ? "" : params.get("sn").toString();
        String name = params.get("name") == null ? "" : params.get("name").toString();
        String autoPrint = params.get("autoPrint") == null ? "" : params.get("autoPrint").toString();
        String beforePay = params.get("beforePay") == null ? "" : params.get("beforePay").toString();
        String afterPay = params.get("afterPay") == null ? "" : params.get("afterPay").toString();
        String type = params.get("type") == null ? "" : params.get("type").toString();

        LambdaQueryWrapper<MtPrinter> lambdaQueryWrapper = Wrappers.lambdaQuery();
        if (StringUtils.isNotBlank(status)) {
            lambdaQueryWrapper.eq(MtPrinter::getStatus, status);
        }
        if (StringUtils.isNotBlank(merchantId)) {
            lambdaQueryWrapper.eq(MtPrinter::getMerchantId, merchantId);
        }
        if (StringUtils.isNotBlank(sn)) {
            lambdaQueryWrapper.eq(MtPrinter::getSn, sn);
        }
        if (StringUtils.isNotBlank(name)) {
            lambdaQueryWrapper.eq(MtPrinter::getName, name);
        }
        if (StringUtils.isNotBlank(storeId)) {
            lambdaQueryWrapper.and(wq -> wq
                    .eq(MtPrinter::getStoreId, 0)
                    .or()
                    .eq(MtPrinter::getStoreId, storeId));
        }
        if (StringUtils.isNotBlank(autoPrint)) {
            lambdaQueryWrapper.eq(MtPrinter::getAutoPrint, autoPrint);
        }
        if (StringUtils.isNotBlank(beforePay)) {
            lambdaQueryWrapper.eq(MtPrinter::getBeforePay, beforePay);
        }
        if (StringUtils.isNotBlank(afterPay)) {
            lambdaQueryWrapper.eq(MtPrinter::getAfterPay, afterPay);
        }
        if (StringUtils.isNotBlank(type)) {
            lambdaQueryWrapper.eq(MtPrinter::getType, type);
        }
        lambdaQueryWrapper.orderByAsc(MtPrinter::getId);

        return mtPrinterMapper.selectList(lambdaQueryWrapper);
    }

    /**
     * 同时打印订单和标签（双线程并行执行）
     *
     * @param orderInfo 订单信息
     * @param autoPrint 自动打印
     * @param beforePay 支付前打印
     * @param afterPay 支付后打印
     * @param goodsIds 打印的商品Id
     * @return 包含打印订单和标签结果的Map，key为"order"和"label"
     * @throws Exception
     */
    @Override
    public Boolean printOrderAndLabel(UserOrderDto orderInfo, boolean autoPrint, boolean beforePay, boolean afterPay, List<Integer> goodsIds) throws Exception {
        Map<String, Boolean> result = new HashMap<>();
        result.put("order", false);
        result.put("label", false);

        if (orderInfo == null) {
            return false;
        }

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> orderFuture = executor.submit(() -> printOrder(orderInfo, autoPrint, beforePay, afterPay, goodsIds));

            Future<Boolean> labelFuture = executor.submit(() -> printLabel(orderInfo, autoPrint, beforePay, afterPay, goodsIds));

            result.put("order", orderFuture.get());
            result.put("label", labelFuture.get());
        } finally {
            executor.shutdown();
        }
        if (!result.get("order") && !result.get("label")) {
            return false;
        }
        return true;
    }

    /**
     * 创建接口请求header
     *
     * @param merchantId 商户ID
     * @param request RestRequest
     * @return
     * */
    public void createRequestHeader(Integer merchantId, RestRequest request) throws BusinessCheckException {
        List<MtSetting> settings = settingService.getSettingList(merchantId, SettingTypeEnum.PRINTER.getKey());
        if (settings != null && settings.size() > 0) {
            String userName = "";
            String userKey = "";
            for (MtSetting mtSetting : settings) {
                if (mtSetting.getName().equals(PrinterSettingEnum.USER_NAME.getKey())) {
                    userName = mtSetting.getValue();
                }
                if (mtSetting.getName().equals(PrinterSettingEnum.USER_KEY.getKey())) {
                    userKey = mtSetting.getValue();
                }
            }
            if (StringUtil.isNotEmpty(userName) && StringUtil.isNotEmpty(userKey)) {
                request.setUser(userName);
                request.setTimestamp(System.currentTimeMillis() + "");
                request.setSign(HashSignUtil.sign(request.getUser() + userKey + request.getTimestamp()));
                request.setDebug("0");
            } else {
                throw new BusinessCheckException("请先设置芯烨云打印账号！");
            }
        } else {
            throw new BusinessCheckException("请先设置芯烨云打印账号！");
        }
    }
}

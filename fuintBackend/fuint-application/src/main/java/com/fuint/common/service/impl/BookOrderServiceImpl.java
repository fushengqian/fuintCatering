package com.fuint.common.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fuint.common.dto.book.BookOrderDto;
import com.fuint.common.dto.book.BookSettingDto;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.enums.BookStatusEnum;
import com.fuint.common.enums.StatusEnum;
import com.fuint.common.enums.TableUseStatusEnum;
import com.fuint.common.param.BookOrderPage;
import com.fuint.common.service.BookOrderService;
import com.fuint.common.service.BookService;
import com.fuint.common.util.DateUtil;
import com.fuint.common.util.SeqUtil;
import com.fuint.framework.annoation.OperationServiceLog;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.repository.mapper.*;
import com.fuint.repository.model.*;
import com.fuint.utils.StringUtil;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import lombok.AllArgsConstructor;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.ParseException;
import java.util.*;

/**
 * 预约订单服务接口（门店+日期+时段容量模式，不去指定桌码）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Service
@AllArgsConstructor(onConstructor_= {@Lazy})
public class BookOrderServiceImpl extends ServiceImpl<MtBookOrderMapper, MtBookOrder> implements BookOrderService {

    private static final Logger logger = LoggerFactory.getLogger(BookOrderServiceImpl.class);

    private static final String MOBILE_PATTERN = "^1[3-9]\\d{9}$";

    private MtBookOrderMapper mtBookOrderMapper;

    private MtTableMapper mtTableMapper;

    private MtTableAreaMapper mtTableAreaMapper;

    private MtStoreMapper mtStoreMapper;

    private MtOrderGoodsMapper mtOrderGoodsMapper;

    private MtGoodsMapper mtGoodsMapper;

    private BookService bookService;

    /**
     * 分页查询预约订单列表
     */
    @Override
    public PaginationResponse<BookOrderDto> queryBookOrderListByPagination(BookOrderPage bookOrderPage) {
        Page<MtBookOrder> pageHelper = PageHelper.startPage(bookOrderPage.getPage(), bookOrderPage.getPageSize());
        LambdaQueryWrapper<MtBookOrder> wrapper = Wrappers.lambdaQuery();
        wrapper.ne(MtBookOrder::getStatus, StatusEnum.DISABLE.getKey());

        if (StringUtils.isNotBlank(bookOrderPage.getMobile())) {
            wrapper.like(MtBookOrder::getMobile, bookOrderPage.getMobile());
        }
        if (StringUtils.isNotBlank(bookOrderPage.getContact())) {
            wrapper.like(MtBookOrder::getContact, bookOrderPage.getContact());
        }
        if (StringUtils.isNotBlank(bookOrderPage.getStatus())) {
            wrapper.eq(MtBookOrder::getStatus, bookOrderPage.getStatus());
        }
        if (bookOrderPage.getMerchantId() != null && bookOrderPage.getMerchantId() > 0) {
            wrapper.eq(MtBookOrder::getMerchantId, bookOrderPage.getMerchantId());
        }
        if (bookOrderPage.getStoreId() != null && bookOrderPage.getStoreId() > 0) {
            wrapper.eq(MtBookOrder::getStoreId, bookOrderPage.getStoreId());
        }
        if (bookOrderPage.getUserId() != null && bookOrderPage.getUserId() > 0) {
            wrapper.eq(MtBookOrder::getUserId, bookOrderPage.getUserId());
        }
        if (StringUtils.isNotBlank(bookOrderPage.getServiceDate())) {
            wrapper.eq(MtBookOrder::getServiceDate, bookOrderPage.getServiceDate());
        }
        if (StringUtils.isNotBlank(bookOrderPage.getPeriod())) {
            List<String> hours = "lunch".equals(bookOrderPage.getPeriod())
                    ? Arrays.asList("11", "12", "13")
                    : Arrays.asList("17", "18", "19", "20", "21");
            wrapper.and(w -> {
                for (int i = 0; i < hours.size(); i++) {
                    w.likeRight(MtBookOrder::getServiceTime, hours.get(i));
                    if (i < hours.size() - 1) {
                        w.or();
                    }
                }
            });
        }
        if (StringUtils.isNotBlank(bookOrderPage.getKeyword())) {
            String keyword = bookOrderPage.getKeyword().trim();
            wrapper.and(w -> w.like(MtBookOrder::getId, keyword)
                    .or().like(MtBookOrder::getMobile, keyword)
                    .or().like(MtBookOrder::getContact, keyword)
                    .or().like(MtBookOrder::getVerifyCode, keyword));
        }

        wrapper.orderByDesc(MtBookOrder::getId);
        List<MtBookOrder> bookOrderList = mtBookOrderMapper.selectList(wrapper);
        List<BookOrderDto> dataList = new ArrayList<>();
        if (bookOrderList != null && bookOrderList.size() > 0) {
            for (MtBookOrder mtBookOrder : bookOrderList) {
                dataList.add(buildBookOrderDto(mtBookOrder));
            }
        }

        PageRequest pageRequest = PageRequest.of(bookOrderPage.getPage(), bookOrderPage.getPageSize());
        PageImpl pageImpl = new PageImpl(dataList, pageRequest, pageHelper.getTotal());
        PaginationResponse<BookOrderDto> paginationResponse = new PaginationResponse(pageImpl, BookOrderDto.class);
        paginationResponse.setTotalPages(pageHelper.getPages());
        paginationResponse.setTotalElements(pageHelper.getTotal());
        paginationResponse.setContent(dataList);
        return paginationResponse;
    }

    /**
     * 新增预约订单（按门店+日期+时段容量校验与扣减）
     */
    @Override
    @OperationServiceLog(description = "新增预约订单")
    public MtBookOrder addBookOrder(MtBookOrder mtBookOrder) throws BusinessCheckException, ParseException {
        if (StringUtil.isNotEmpty(mtBookOrder.getRequestId())) {
            LambdaQueryWrapper<MtBookOrder> idempotentWrapper = Wrappers.lambdaQuery();
            idempotentWrapper.eq(MtBookOrder::getRequestId, mtBookOrder.getRequestId());
            List<MtBookOrder> existList = mtBookOrderMapper.selectList(idempotentWrapper);
            if (existList != null && existList.size() > 0) {
                return existList.get(0);
            }
        }
        if (mtBookOrder.getStoreId() == null || mtBookOrder.getStoreId() <= 0) {
            throw new BusinessCheckException("请选择预约门店");
        }
        MtStore store = mtStoreMapper.selectById(mtBookOrder.getStoreId());
        if (store == null || !StatusEnum.ENABLED.getKey().equals(store.getStatus())) {
            throw new BusinessCheckException("预约门店不存在或已停用");
        }
        Integer merchantId = store.getMerchantId();
        Integer storeId = store.getId();
        mtBookOrder.setMerchantId(merchantId);
        mtBookOrder.setStoreId(storeId);
        mtBookOrder.setBookId(0);

        if (mtBookOrder.getUserId() == null || mtBookOrder.getUserId() <= 0) {
            throw new BusinessCheckException("请先登录后再预约");
        }
        if (StringUtil.isEmpty(mtBookOrder.getServiceDate()) || StringUtil.isEmpty(mtBookOrder.getServiceTime())) {
            throw new BusinessCheckException("请选择预约日期和时段");
        }
        int persons = mtBookOrder.getPersons() == null ? 0 : mtBookOrder.getPersons();
        if (persons < 1 || persons > 10) {
            throw new BusinessCheckException("用餐人数需在1~10人之间，超过8人建议致电门店");
        }
        if (StringUtil.isEmpty(mtBookOrder.getContact())) {
            throw new BusinessCheckException("请填写联系人称呼");
        }
        if (StringUtil.isEmpty(mtBookOrder.getMobile()) || !mtBookOrder.getMobile().matches(MOBILE_PATTERN)) {
            throw new BusinessCheckException("请输入有效的11位手机号");
        }

        BookSettingDto setting = bookService.getBookSetting(merchantId, storeId);
        String time = bookService instanceof BookServiceImpl
                ? ((BookServiceImpl) bookService).normalizeTime(mtBookOrder.getServiceTime(), setting)
                : mtBookOrder.getServiceTime();
        mtBookOrder.setServiceTime(time);

        bookService.releaseExpired(merchantId, storeId);
        if (!bookService.isSlotBookable(merchantId, storeId, mtBookOrder.getServiceDate(), time, persons)) {
            throw new BusinessCheckException("当前时段不可预约或余位不足，请重新选择");
        }

        LambdaQueryWrapper<MtBookOrder> dupWrapper = Wrappers.lambdaQuery();
        dupWrapper.eq(MtBookOrder::getMerchantId, merchantId);
        dupWrapper.eq(MtBookOrder::getStoreId, storeId);
        dupWrapper.eq(MtBookOrder::getMobile, mtBookOrder.getMobile());
        dupWrapper.eq(MtBookOrder::getServiceDate, mtBookOrder.getServiceDate());
        dupWrapper.eq(MtBookOrder::getServiceTime, time);
        dupWrapper.in(MtBookOrder::getStatus, BookStatusEnum.getOccupiedStatusKeys());
        Long dupCount = mtBookOrderMapper.selectCount(dupWrapper);
        if (dupCount != null && dupCount > 0) {
            throw new BusinessCheckException("该手机号在此用餐时段已有预约");
        }

        int maxPerPhone = setting == null || setting.getMaxPerPhone() == null ? 3 : setting.getMaxPerPhone();
        LambdaQueryWrapper<MtBookOrder> dayWrapper = Wrappers.lambdaQuery();
        dayWrapper.eq(MtBookOrder::getMerchantId, merchantId);
        dayWrapper.eq(MtBookOrder::getStoreId, storeId);
        dayWrapper.eq(MtBookOrder::getMobile, mtBookOrder.getMobile());
        dayWrapper.eq(MtBookOrder::getServiceDate, mtBookOrder.getServiceDate());
        dayWrapper.in(MtBookOrder::getStatus, BookStatusEnum.getOccupiedStatusKeys());
        Long dayCount = mtBookOrderMapper.selectCount(dayWrapper);
        if (dayCount != null && dayCount >= maxPerPhone) {
            throw new BusinessCheckException("同一手机号当日最多预约 " + maxPerPhone + " 单");
        }

        JSONObject snapshot = new JSONObject();
        snapshot.put("daysAhead", setting == null ? 7 : setting.getDaysAhead());
        snapshot.put("leadMin", setting == null ? 30 : setting.getLeadMin());
        snapshot.put("autoReleaseMin", setting == null ? 15 : setting.getAutoReleaseMin());
        snapshot.put("cancelBeforeH", setting == null ? 2 : setting.getCancelBeforeH());
        snapshot.put("maxPerPhone", maxPerPhone);
        snapshot.put("capacity", bookService.getSlotCapacity(merchantId, storeId, setting, time));
        mtBookOrder.setRuleSnapshot(snapshot.toJSONString());

        mtBookOrder.setStatus(BookStatusEnum.CREATED.getKey());
        mtBookOrder.setUpdateTime(new Date());
        mtBookOrder.setCreateTime(new Date());
        mtBookOrder.setVerifyCode(SeqUtil.getRandomNumber(6));
        Integer id = mtBookOrderMapper.insert(mtBookOrder);
        if (id > 0) {
            return mtBookOrder;
        }
        logger.error("新增预约记录失败.");
        throw new BusinessCheckException("抱歉，新增预约记录失败！");
    }

    /**
     * 根据ID获取预约订单信息
     */
    @Override
    public MtBookOrder getBookOrderById(Integer id) {
        return mtBookOrderMapper.selectById(id);
    }

    /**
     * 获取用户预约订单信息
     */
    @Override
    public MtBookOrder getUserBookOrder(Integer bookId, Integer userId, Integer orderGoodsId) {
        Map<String, Object> params = new HashMap<>();
        params.put("bookId", bookId);
        params.put("userId", userId);
        params.put("goodsId", orderGoodsId);
        List<MtBookOrder> bookOrderList = queryBookOrderListByParams(params);
        if (bookOrderList != null && bookOrderList.size() > 0) {
            return bookOrderList.get(0);
        }
        return null;
    }

    /**
     * 根据ID获取预约订单详情
     */
    @Override
    public BookOrderDto getBookDetail(Integer id) {
        MtBookOrder mtBookOrder = mtBookOrderMapper.selectById(id);
        if (mtBookOrder == null) {
            return null;
        }
        return buildBookOrderDto(mtBookOrder);
    }

    /**
     * 修改预约订单（含状态流转校验、到店桌码分配）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @OperationServiceLog(description = "修改预约订单")
    public MtBookOrder updateBookOrder(MtBookOrder mtBookOrder, AccountInfo accountInfo) throws BusinessCheckException {
        MtBookOrder bookOrder = getBookOrderById(mtBookOrder.getId());
        if (bookOrder == null) {
            throw new BusinessCheckException("该预约订单信息异常");
        }
        if (accountInfo != null && accountInfo.getMerchantId() != null && accountInfo.getMerchantId() > 0
                && !accountInfo.getMerchantId().equals(bookOrder.getMerchantId())) {
            throw new BusinessCheckException("不同商户，无操作权限");
        }

        String oldStatus = bookOrder.getStatus();
        String newStatus = mtBookOrder.getStatus() == null ? oldStatus : mtBookOrder.getStatus();
        validateStatusTransition(oldStatus, newStatus);

        Integer assignedTableId = mtBookOrder.getBookId();
        if (assignedTableId != null && assignedTableId > 0
                && (BookStatusEnum.CONFIRM.getKey().equals(newStatus) || BookStatusEnum.ARRIVED.getKey().equals(newStatus))) {
            MtTable table = mtTableMapper.selectById(assignedTableId);
            if (table == null || !StatusEnum.ENABLED.getKey().equals(table.getStatus())
                    || !bookOrder.getMerchantId().equals(table.getMerchantId())
                    || !bookOrder.getStoreId().equals(table.getStoreId())) {
                throw new BusinessCheckException("分配的桌码不存在或不属于该门店");
            }
            bookOrder.setBookId(assignedTableId);
            if (!TableUseStatusEnum.DURING.getKey().equals(table.getUseStatus())) {
                mtTableMapper.updateUseStatus(table.getId(), TableUseStatusEnum.TAKEN.getKey(),
                        DateUtil.formatDate(new Date(), "yyyy-MM-dd HH:mm:ss"));
            }
        }

        if (mtBookOrder.getRemark() != null) {
            bookOrder.setRemark(mtBookOrder.getRemark());
        }
        if (mtBookOrder.getOperator() != null) {
            bookOrder.setOperator(mtBookOrder.getOperator());
        }
        if (mtBookOrder.getMobile() != null) {
            bookOrder.setMobile(mtBookOrder.getMobile());
        }
        if (mtBookOrder.getPersons() != null && mtBookOrder.getPersons() > 0) {
            bookOrder.setPersons(mtBookOrder.getPersons());
        }
        bookOrder.setStatus(newStatus);
        bookOrder.setUpdateTime(new Date());
        mtBookOrderMapper.updateById(bookOrder);

        // 取消/过期/完成时释放已分配桌码
        if (BookStatusEnum.CANCEL.getKey().equals(newStatus) || BookStatusEnum.EXPIRE.getKey().equals(newStatus)
                || BookStatusEnum.COMPLETE.getKey().equals(newStatus)) {
            releaseAssignedTable(bookOrder);
        }
        return bookOrder;
    }

    /**
     * 根据条件搜索预约订单
     */
    @Override
    public List<MtBookOrder> queryBookOrderListByParams(Map<String, Object> params) {
        String status = params.get("status") == null ? "" : params.get("status").toString();
        String storeId = params.get("storeId") == null ? "" : params.get("storeId").toString();
        String merchantId = params.get("merchantId") == null ? "" : params.get("merchantId").toString();
        String mobile = params.get("mobile") == null ? "" : params.get("mobile").toString();
        String contact = params.get("contact") == null ? "" : params.get("contact").toString();
        String bookId = params.get("bookId") == null ? "" : params.get("bookId").toString();
        String userId = params.get("userId") == null ? "" : params.get("userId").toString();
        String goodsId = params.get("goodsId") == null ? "" : params.get("goodsId").toString();

        LambdaQueryWrapper<MtBookOrder> wrapper = Wrappers.lambdaQuery();
        wrapper.ne(MtBookOrder::getStatus, BookStatusEnum.DELETE.getKey());
        if (StringUtils.isNotBlank(mobile)) {
            wrapper.eq(MtBookOrder::getMobile, mobile);
        }
        if (StringUtils.isNotBlank(contact)) {
            wrapper.like(MtBookOrder::getContact, contact);
        }
        if (StringUtils.isNotBlank(bookId)) {
            wrapper.eq(MtBookOrder::getBookId, bookId);
        }
        if (StringUtils.isNotBlank(userId)) {
            wrapper.eq(MtBookOrder::getUserId, userId);
        }
        if (StringUtils.isNotBlank(goodsId)) {
            wrapper.eq(MtBookOrder::getGoodsId, goodsId);
        }
        if (StringUtils.isNotBlank(status)) {
            wrapper.eq(MtBookOrder::getStatus, status);
        }
        if (StringUtils.isNotBlank(merchantId)) {
            wrapper.eq(MtBookOrder::getMerchantId, merchantId);
        }
        if (StringUtils.isNotBlank(storeId)) {
            wrapper.eq(MtBookOrder::getStoreId, storeId);
        }
        wrapper.orderByDesc(MtBookOrder::getId);
        return mtBookOrderMapper.selectList(wrapper);
    }

    /**
     * 取消预约（门店/后台）
     */
    @Override
    @Transactional
    public Boolean cancelBook(Integer id, String remark) throws BusinessCheckException {
        return cancelBook(id, remark, false);
    }

    /**
     * 取消预约
     */
    @Override
    @Transactional
    public Boolean cancelBook(Integer id, String remark, boolean checkPolicy) throws BusinessCheckException {
        MtBookOrder mtBookOrder = getBookOrderById(id);
        if (mtBookOrder == null) {
            throw new BusinessCheckException("该预约订单信息异常");
        }
        if (BookStatusEnum.CANCEL.getKey().equals(mtBookOrder.getStatus())) {
            return true;
        }
        if (!Arrays.asList(BookStatusEnum.CREATED.getKey(), BookStatusEnum.CONFIRM.getKey()).contains(mtBookOrder.getStatus())) {
            throw new BusinessCheckException("当前预约状态不可取消");
        }
        if (checkPolicy) {
            int cancelBeforeH = 2;
            if (StringUtil.isNotEmpty(mtBookOrder.getRuleSnapshot())) {
                try {
                    Integer hours = JSON.parseObject(mtBookOrder.getRuleSnapshot()).getInteger("cancelBeforeH");
                    if (hours != null) {
                        cancelBeforeH = hours;
                    }
                } catch (Exception ignored) {
                }
            }
            Date startTime = parseSlotStartTime(mtBookOrder.getServiceDate(), mtBookOrder.getServiceTime());
            if (startTime == null || (startTime.getTime() - System.currentTimeMillis()) < cancelBeforeH * 3600000L) {
                throw new BusinessCheckException("距开餐不足 " + cancelBeforeH + " 小时，请联系门店取消");
            }
        }
        if (StringUtil.isNotEmpty(remark)) {
            mtBookOrder.setRemark(mtBookOrder.getRemark() == null ? remark : mtBookOrder.getRemark() + "；" + remark);
        }
        mtBookOrder.setStatus(BookStatusEnum.CANCEL.getKey());
        mtBookOrder.setUpdateTime(new Date());
        mtBookOrderMapper.updateById(mtBookOrder);
        releaseAssignedTable(mtBookOrder);
        return true;
    }

    /**
     * 获取待确认预约单数量（全部 status=A）
     */
    @Override
    public Long getBookCount(Integer merchantId, Integer storeId, Date beginTime, Date endTime) {
        LambdaQueryWrapper<MtBookOrder> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(MtBookOrder::getMerchantId, merchantId);
        if (storeId != null && storeId > 0) {
            wrapper.eq(MtBookOrder::getStoreId, storeId);
        }
        wrapper.eq(MtBookOrder::getStatus, BookStatusEnum.CREATED.getKey());
        return mtBookOrderMapper.selectCount(wrapper);
    }

    private BookOrderDto buildBookOrderDto(MtBookOrder mtBookOrder) {
        BookOrderDto dto = new BookOrderDto();
        BeanUtils.copyProperties(mtBookOrder, dto);
        dto.setPeriod(bookService.getPeriod(mtBookOrder.getServiceTime()));
        dto.setStatusName(BookStatusEnum.getValue(mtBookOrder.getStatus()));
        if (mtBookOrder.getStoreId() != null && mtBookOrder.getStoreId() > 0) {
            MtStore store = mtStoreMapper.selectById(mtBookOrder.getStoreId());
            if (store != null) {
                dto.setStoreInfo(store);
            }
        }
        fillTableInfo(dto, mtBookOrder.getBookId());
        if (mtBookOrder.getGoodsId() != null && mtBookOrder.getGoodsId() > 0) {
            MtOrderGoods mtOrderGoods = mtOrderGoodsMapper.selectById(mtBookOrder.getGoodsId());
            if (mtOrderGoods != null) {
                MtGoods mtGoods = mtGoodsMapper.selectById(mtOrderGoods.getGoodsId());
                if (mtGoods != null) {
                    dto.setGoodsName(mtGoods.getName());
                }
            }
        }
        return dto;
    }

    /**
     * 填充到店分配的桌码/区域信息
     */
    private void fillTableInfo(BookOrderDto bookOrderDto, Integer tableId) {
        if (bookOrderDto == null || tableId == null || tableId <= 0) {
            return;
        }
        MtTable table = mtTableMapper.selectById(tableId);
        if (table == null) {
            return;
        }
        bookOrderDto.setBookName(table.getCode());
        bookOrderDto.setTableId(table.getId());
        bookOrderDto.setTableCode(table.getCode());
        bookOrderDto.setAreaId(table.getAreaId());
        if (table.getAreaId() != null && table.getAreaId() > 0) {
            MtTableArea area = mtTableAreaMapper.selectById(table.getAreaId());
            if (area != null) {
                bookOrderDto.setAreaName(area.getName());
            }
        }
    }

    private void validateStatusTransition(String oldStatus, String newStatus) throws BusinessCheckException {
        if (Objects.equals(oldStatus, newStatus)) {
            return;
        }
        if (BookStatusEnum.DELETE.getKey().equals(newStatus)
                || BookStatusEnum.EXPIRE.getKey().equals(newStatus)) {
            return;
        }
        boolean valid = (BookStatusEnum.CREATED.getKey().equals(oldStatus)
                    && Arrays.asList(BookStatusEnum.CONFIRM.getKey(), BookStatusEnum.CANCEL.getKey()).contains(newStatus))
                || (BookStatusEnum.CONFIRM.getKey().equals(oldStatus)
                    && Arrays.asList(BookStatusEnum.ARRIVED.getKey(), BookStatusEnum.COMPLETE.getKey(), BookStatusEnum.CANCEL.getKey()).contains(newStatus))
                || (BookStatusEnum.ARRIVED.getKey().equals(oldStatus)
                    && BookStatusEnum.COMPLETE.getKey().equals(newStatus));
        if (!valid) {
            throw new BusinessCheckException("预约状态流转非法：" + BookStatusEnum.getValue(oldStatus) + " → " + BookStatusEnum.getValue(newStatus));
        }
    }

    private void releaseAssignedTable(MtBookOrder bookOrder) {
        if (bookOrder.getBookId() == null || bookOrder.getBookId() <= 0) {
            return;
        }
        MtTable table = mtTableMapper.selectById(bookOrder.getBookId());
        if (table != null && TableUseStatusEnum.TAKEN.getKey().equals(table.getUseStatus())) {
            mtTableMapper.updateUseStatus(table.getId(), TableUseStatusEnum.AVAILABLE.getKey(),
                    DateUtil.formatDate(new Date(), "yyyy-MM-dd HH:mm:ss"));
        }
    }

    private Date parseSlotStartTime(String date, String time) {
        if (StringUtil.isEmpty(date) || StringUtil.isEmpty(time)) {
            return null;
        }
        String start = time.split("-")[0].trim();
        try {
            return DateUtil.parseDate(date + " " + start + ":00");
        } catch (ParseException e) {
            return null;
        }
    }
}

package com.fuint.common.dto.book;

import java.io.Serializable;
import java.util.Date;

import com.fuint.repository.model.MtStore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 预约订单Dto
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookOrderDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="自增ID")
    private Integer id;

    @Schema(description="所属商户ID")
    private Integer merchantId;

    @Schema(description="所属店铺ID")
    private Integer storeId;

    @Schema(description="所属店铺信息")
    private MtStore storeInfo;

    @Schema(description="预约项目ID")
    private Integer bookId;

    @Schema(description="预约项目名称")
    private String bookName;

    @Schema(description="预约桌码ID")
    private Integer tableId;

    @Schema(description="预约桌码编码")
    private String tableCode;

    @Schema(description="预约桌码区域ID")
    private Integer areaId;

    @Schema(description="预约桌码区域名称")
    private String areaName;

    @Schema(description="预约用户ID")
    private Integer userId;

    @Schema(description="订单商品ID")
    private Integer goodsId;

    @Schema(description="已购商品名称")
    private String goodsName;

    @Schema(description="核销码")
    private String verifyCode;

    @Schema(description="预约联系人")
    private String contact;

    @Schema(description="预约手机号")
    private String mobile;

    @Schema(description="预约日期")
    private String serviceDate;

    @Schema(description="预约时间段")
    private String serviceTime;

    @Schema(description="市别：lunch午市 / dinner晚市")
    private String period;

    @Schema(description="用餐人数")
    private Integer persons;

    @Schema(description="提交幂等键")
    private String requestId;

    @Schema(description="预约规则快照JSON")
    private String ruleSnapshot;

    @Schema(description="预约备注")
    private String remark;

    @Schema(description="预约员工ID")
    private Integer serviceStaffId;

    @Schema(description="创建时间")
    private Date createTime;

    @Schema(description="更新时间")
    private Date updateTime;

    @Schema(description="最后操作人")
    private String operator;

    @Schema(description="A：待确认；B：已确认；G：已到店；E：已完成；C：已取消；F：已过期；D：已删除")
    private String status;

    @Schema(description="状态")
    private String statusName;

}

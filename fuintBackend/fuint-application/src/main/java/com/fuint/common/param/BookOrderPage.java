package com.fuint.common.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;

/**
 * 预约订单分页请求参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookOrderPage extends PageParam implements Serializable {

    @Schema(description="用户ID")
    private Integer userId;

    @Schema(description="联系人")
    private String contact;

    @Schema(description="手机号")
    private String mobile;

    @Schema(description="状态，A待确认；B已确认；G已到店；E已完成；C已取消；F已过期；D已删除")
    private String status;

    @Schema(description="预约日期 yyyy-MM-dd")
    private String serviceDate;

    @Schema(description="市别：lunch午市 / dinner晚市")
    private String period;

    @Schema(description="关键字：预约单号/手机号/联系人/核销码")
    private String keyword;

}

package com.fuint.common.dto.book;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 预约时段库存信息（门店 + 日期 + 时段粒度，按桌数扣减）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookSlotDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="时段唯一标识，格式 HH:mm-HH:mm")
    private String time;

    @Schema(description="开始时间 HH:mm")
    private String startTime;

    @Schema(description="结束时间 HH:mm")
    private String endTime;

    @Schema(description="市别：lunch午市 / dinner晚市")
    private String period;

    @Schema(description="可预约桌数")
    private Integer capacity = 0;

    @Schema(description="已占用桌数")
    private Integer used = 0;

    @Schema(description="剩余桌数")
    private Integer left = 0;

    @Schema(description="会员端是否可预约")
    private Boolean available = false;

    @Schema(description="不可预约原因")
    private String disabledReason;

}

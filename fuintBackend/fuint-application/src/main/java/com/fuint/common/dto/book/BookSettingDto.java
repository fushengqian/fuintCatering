package com.fuint.common.dto.book;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 门店预约配置（存于 mt_setting，type=book，name=setting）
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookSettingDto implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description="是否启用预约")
    private Boolean enabled = true;

    @Schema(description="允许预约未来N天（含当天）")
    private Integer daysAhead = 7;

    @Schema(description="提前预约时限（分钟，距时段开始时间）")
    private Integer leadMin = 30;

    @Schema(description="待确认自动释放时间（分钟）")
    private Integer autoReleaseMin = 15;

    @Schema(description="取消截止（开餐前小时）")
    private Integer cancelBeforeH = 2;

    @Schema(description="单手机号单日限单数")
    private Integer maxPerPhone = 3;

    @Schema(description="允许预约的星期，1=周一 ... 7=周日")
    private List<Integer> weekDays = new ArrayList<>();

    @Schema(description="可预约时段及每时段可预约桌数，格式 startTime/endTime/num")
    private List<BookTimeDto> times = new ArrayList<>();

}

package com.fuint.common.param;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;

/**
 * 可否预约请求参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookableParam implements Serializable {

    @Schema(description="预约ID（保留兼容）")
    private Integer bookId;

    @Schema(description="门店ID")
    private Integer storeId;

    @Schema(description="用户ID")
    private Integer userId;

    @Schema(description="预约日期 yyyy-MM-dd")
    private String date;

    @Schema(description="预约时段 HH:mm-HH:mm")
    private String time;

    @Schema(description="用餐人数")
    private Integer persons = 1;

}

package com.fuint.module.merchantApi.request;

import com.fuint.common.param.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;

/**
 * 预约列表请求参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookListRequest extends PageParam implements Serializable {

    @Schema(description="商户ID")
    private Integer merchantId;

    @Schema(description="店铺ID")
    private Integer storeId;

    @Schema(description="状态")
    private String status;

    @Schema(description="预约日期 yyyy-MM-dd")
    private String serviceDate;

    @Schema(description="市别：lunch午市 / dinner晚市")
    private String period;

    @Schema(description="关键字：单号/手机号/联系人/核销码")
    private String keyword;

}

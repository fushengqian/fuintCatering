package com.fuint.module.merchantApi.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.io.Serializable;

/**
 * 预约确认请求参数
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
@Data
public class BookConfirmParam implements Serializable {

    @Schema(description="预约ID")
    private Integer bookId;

    @Schema(description="状态")
    private String status;

    @Schema(description="到店核销时分配的桌码ID")
    private Integer tableId;

    @Schema(description="备注")
    private String remark;

}

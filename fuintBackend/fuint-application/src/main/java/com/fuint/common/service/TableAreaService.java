package com.fuint.common.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fuint.common.dto.system.AccountInfo;
import com.fuint.common.param.TableAreaPage;
import com.fuint.framework.exception.BusinessCheckException;
import com.fuint.framework.pagination.PaginationResponse;
import com.fuint.repository.model.MtTableArea;
import java.util.List;

/**
 * 桌码区域业务接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface TableAreaService extends IService<MtTableArea> {

    /**
     * 分页查询列表
     *
     * @param tableAreaPage
     * @return
     */
    PaginationResponse<MtTableArea> queryTableAreaListByPagination(TableAreaPage tableAreaPage);

    /**
     * 获取启用的桌码区域列表（供桌码筛选/收银预览使用）
     */
    List<MtTableArea> getActiveAreaList(Integer merchantId, Integer storeId);

    /**
     * 添加桌码区域
     *
     * @param  mtTableArea
     * @throws BusinessCheckException
     * @return
     */
    MtTableArea addTableArea(MtTableArea mtTableArea) throws BusinessCheckException;

    /**
     * 根据ID获取桌码区域信息
     *
     * @param id ID
     * @return
     */
    MtTableArea queryTableAreaById(Integer id);

    /**
     * 更新桌码区域
     * @param  mtTableArea
     * @param  accountInfo
     * @throws BusinessCheckException
     * @return
     * */
    MtTableArea updateTableArea(MtTableArea mtTableArea, AccountInfo accountInfo) throws BusinessCheckException;

}

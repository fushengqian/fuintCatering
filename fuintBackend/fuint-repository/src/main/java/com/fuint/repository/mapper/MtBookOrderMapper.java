package com.fuint.repository.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuint.repository.model.MtBookOrder;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 *  预约订单 Mapper 接口
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public interface MtBookOrderMapper extends BaseMapper<MtBookOrder> {

    List<String> getBookList(@Param("storeId") Integer storeId, @Param("date") String date, @Param("time") String time);

    MtBookOrder getBookOrderByUserId(@Param("userId") Integer userId, @Param("bookId") Integer bookId, @Param("date") String date, @Param("time") String time);

}

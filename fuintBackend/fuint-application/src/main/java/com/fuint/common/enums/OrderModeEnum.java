package com.fuint.common.enums;

import com.fuint.common.dto.common.ParamDto;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 订单模式：堂食、到店自取、外卖配送
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public enum OrderModeEnum {
    DINE_IN("dineIn", "堂食"),
    PICKUP("pickup", "到店自取"),
    EXPRESS("express", "外卖配送"),
    /** 历史数据中的“自取”，等价于堂食，仅用于兼容旧订单，不在下拉选项中展示 */
    ONESELF("oneself", "自取(旧)");

    private String key;

    private String value;

    OrderModeEnum(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    /** 前端下拉/筛选使用的三种模式（不含历史遗留的 oneself） */
    public static List<ParamDto> getOrderModeList() {
        return Arrays.stream(new OrderModeEnum[]{DINE_IN, PICKUP, EXPRESS})
                .map(status -> new ParamDto(status.getKey(), status.getValue(), status.getValue()))
                .collect(Collectors.toList());
    }

    /** 兼容历史值：空值、oneself 统一归一为堂食 */
    public static String normalize(String mode) {
        if (mode == null || mode.isEmpty() || ONESELF.getKey().equals(mode)) {
            return DINE_IN.getKey();
        }
        return mode;
    }

    /** 到店订单（堂食+到店自取+历史 oneself）的模式列表，供查询使用 */
    public static List<String> getStoreModeKeys() {
        return Arrays.asList(DINE_IN.getKey(), PICKUP.getKey(), ONESELF.getKey());
    }

    /** 堂食和到店自取都属于到店订单（含历史 oneself） */
    public static boolean isStore(String mode) {
        return DINE_IN.getKey().equals(mode) || PICKUP.getKey().equals(mode) || ONESELF.getKey().equals(mode);
    }

    public static boolean isExpress(String mode) {
        return EXPRESS.getKey().equals(mode);
    }
}

package com.fuint.common.enums;

import com.fuint.common.dto.common.ParamDto;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 预约订单状态枚举
 * A待确认 → B已确认 → G已到店 → E已完成；C已取消；F已过期（超时未确认自动释放）；D已删除
 *
 * Created by FSQ
 * CopyRight https://www.fuint.cn
 */
public enum BookStatusEnum {
    CREATED("A", "待确认"),
    CONFIRM("B", "已确认"),
    ARRIVED("G", "已到店"),
    COMPLETE("E", "已完成"),
    CANCEL("C", "已取消"),
    EXPIRE("F", "已过期"),
    DELETE("D", "已删除");

    private String key;

    private String value;

    BookStatusEnum(String key, String value) {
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

    public static String getValue(String key) {
        final BookStatusEnum[] values = BookStatusEnum.values();
        for (BookStatusEnum value : values) {
            if (key.equals(value.getKey())) {
                return value.getValue();
            }
        }
        return null;
    }

    /**
     * 占用库存的有效状态：待确认、已确认、已到店、已完成
     */
    public static List<String> getOccupiedStatusKeys() {
        return Arrays.asList(CREATED.getKey(), CONFIRM.getKey(), ARRIVED.getKey(), COMPLETE.getKey());
    }

    public static List<ParamDto> getBookStatusList(String... excludedKeys) {
        List<String> excludedKeySet = Arrays.asList(excludedKeys);
        return Arrays.stream(BookStatusEnum.values())
                .filter(status -> !excludedKeySet.contains(status.getKey()))
                .map(status -> new ParamDto(status.getKey(), status.getValue(), status.getValue()))
                .collect(Collectors.toList());
    }
}

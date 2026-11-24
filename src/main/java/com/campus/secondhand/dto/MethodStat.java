package com.campus.secondhand.dto;

import java.math.BigDecimal;

/**
 * 交易方式 / 成色等分类统计
 */
public record MethodStat(
        String name,
        long count,
        BigDecimal gmv
) {
}

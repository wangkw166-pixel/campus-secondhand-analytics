package com.campus.secondhand.dto;

import java.math.BigDecimal;

/**
 * 校区维度统计
 */
public record CampusStat(
        String name,
        long count,
        BigDecimal gmv,
        BigDecimal avgPrice
) {
}

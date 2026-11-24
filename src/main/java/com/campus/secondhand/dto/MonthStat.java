package com.campus.secondhand.dto;

import java.math.BigDecimal;

/**
 * 月度趋势点
 *
 * @param label 形如 2026-03
 */
public record MonthStat(
        String label,
        long count,
        BigDecimal gmv,
        BigDecimal avgPrice
) {
}

package com.campus.secondhand.dto;

import java.math.BigDecimal;

/**
 * 品类维度统计
 *
 * @param name        品类名称
 * @param count       成交量
 * @param gmv         成交额
 * @param avgPrice    平均成交价
 * @param avgDiscount 平均折扣率
 * @param share       成交量占比（%）
 */
public record CategoryStat(
        String name,
        long count,
        BigDecimal gmv,
        BigDecimal avgPrice,
        double avgDiscount,
        double share
) {
}

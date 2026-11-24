package com.campus.secondhand.dto;

import java.math.BigDecimal;

/**
 * 核心指标看板数据
 *
 * @param goodsTotal    商品挂牌总数
 * @param soldCount     已成交商品数
 * @param onSaleCount   在售商品数
 * @param tradeCount    成交记录数
 * @param gmv           成交总额（GMV）
 * @param avgDealPrice  平均成交价
 * @param sellThroughRate 成交转化率（已售 / 挂牌总数）
 * @param avgDealDays   平均成交周期（天）
 * @param avgDiscount   平均折扣率（成交价 / 原价）
 * @param categoryCount 覆盖品类数
 */
public record KpiVO(
        long goodsTotal,
        long soldCount,
        long onSaleCount,
        long tradeCount,
        BigDecimal gmv,
        BigDecimal avgDealPrice,
        double sellThroughRate,
        double avgDealDays,
        double avgDiscount,
        int categoryCount
) {
}

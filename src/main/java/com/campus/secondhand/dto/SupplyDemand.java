package com.campus.secondhand.dto;

import java.math.BigDecimal;

/**
 * 品类供需对比：挂牌量 vs 成交量
 */
public record SupplyDemand(
        String name,
        long listing,
        long sold,
        double dealRate,
        BigDecimal avgListingPrice,
        BigDecimal avgDealPrice
) {
}

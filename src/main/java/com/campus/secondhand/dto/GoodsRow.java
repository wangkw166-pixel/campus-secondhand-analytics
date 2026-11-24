package com.campus.secondhand.dto;

import com.campus.secondhand.entity.Goods;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品明细行（列表展示用，避免直接暴露实体）
 */
public record GoodsRow(
        Long id,
        String title,
        String category,
        String condition,
        String campus,
        BigDecimal originalPrice,
        BigDecimal price,
        String status,
        String statusText,
        LocalDateTime publishTime,
        Integer viewCount,
        String sellerName
) {
    public static GoodsRow of(Goods g) {
        String text = switch (g.getStatus() == null ? "" : g.getStatus()) {
            case "SOLD" -> "已成交";
            case "ON_SALE" -> "在售";
            case "OFF_SHELF" -> "已下架";
            default -> "未知";
        };
        return new GoodsRow(g.getId(), g.getTitle(), g.getCategory(), g.getCondition(), g.getCampus(),
                g.getOriginalPrice(), g.getPrice(), g.getStatus(), text, g.getPublishTime(),
                g.getViewCount(), g.getSellerName());
    }
}

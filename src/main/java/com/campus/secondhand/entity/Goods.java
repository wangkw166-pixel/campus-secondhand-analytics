package com.campus.secondhand.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 二手商品（挂牌信息）
 */
@Entity
@Table(name = "t_goods", indexes = {
        @Index(name = "idx_goods_category", columnList = "category"),
        @Index(name = "idx_goods_campus", columnList = "campus"),
        @Index(name = "idx_goods_publish", columnList = "publish_time")
})
public class Goods {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 商品标题 */
    @Column(nullable = false, length = 120)
    private String title;

    /** 所属品类 */
    @Column(nullable = false, length = 32)
    private String category;

    /** 商品原价（入手价） */
    @Column(name = "original_price", precision = 10, scale = 2)
    private BigDecimal originalPrice;

    /** 卖家挂牌价 */
    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    /** 成色：全新 / 99新 / 95新 / 9成新 / 8成新 / 7成及以下（condition 为 MySQL 保留字，故映射为 item_condition） */
    @Column(name = "item_condition", length = 16)
    private String condition;

    /** 所在校区 */
    @Column(length = 32)
    private String campus;

    /** 卖家昵称 */
    @Column(name = "seller_name", length = 32)
    private String sellerName;

    /** 发布时间 */
    @Column(name = "publish_time")
    private LocalDateTime publishTime;

    /** 状态：ON_SALE 在售 / SOLD 已售 / OFF_SHELF 已下架 */
    @Column(length = 16)
    private String status;

    /** 浏览量 */
    @Column(name = "view_count")
    private Integer viewCount;

    /** 收藏量 */
    @Column(name = "favorite_count")
    private Integer favoriteCount;

    @Column(length = 255)
    private String description;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public String getSellerName() {
        return sellerName;
    }

    public void setSellerName(String sellerName) {
        this.sellerName = sellerName;
    }

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public Integer getFavoriteCount() {
        return favoriteCount;
    }

    public void setFavoriteCount(Integer favoriteCount) {
        this.favoriteCount = favoriteCount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

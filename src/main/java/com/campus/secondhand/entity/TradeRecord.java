package com.campus.secondhand.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 成交记录（一笔交易对应一个已售商品）
 */
@Entity
@Table(name = "t_trade", indexes = {
        @Index(name = "idx_trade_time", columnList = "deal_time"),
        @Index(name = "idx_trade_goods", columnList = "goods_id")
})
public class TradeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联商品 */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goods_id")
    private Goods goods;

    /** 买家昵称 */
    @Column(name = "buyer_name", length = 32)
    private String buyerName;

    /** 实际成交价 */
    @Column(name = "deal_price", precision = 10, scale = 2)
    private BigDecimal dealPrice;

    /** 成交时间 */
    @Column(name = "deal_time")
    private LocalDateTime dealTime;

    /** 交易方式：面交 / 快递 / 自提 */
    @Column(name = "trade_method", length = 16)
    private String tradeMethod;

    /** 交易校区 */
    @Column(length = 32)
    private String campus;

    /** 面交地点（如：图书馆门口、三食堂、宿舍楼下） */
    @Column(length = 64)
    private String location;

    /** 买家评价（1-5 星） */
    private Integer rating;

    /** 从发布到成交的耗时（天） */
    @Column(name = "deal_days")
    private Integer dealDays;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Goods getGoods() {
        return goods;
    }

    public void setGoods(Goods goods) {
        this.goods = goods;
    }

    public String getBuyerName() {
        return buyerName;
    }

    public void setBuyerName(String buyerName) {
        this.buyerName = buyerName;
    }

    public BigDecimal getDealPrice() {
        return dealPrice;
    }

    public void setDealPrice(BigDecimal dealPrice) {
        this.dealPrice = dealPrice;
    }

    public LocalDateTime getDealTime() {
        return dealTime;
    }

    public void setDealTime(LocalDateTime dealTime) {
        this.dealTime = dealTime;
    }

    public String getTradeMethod() {
        return tradeMethod;
    }

    public void setTradeMethod(String tradeMethod) {
        this.tradeMethod = tradeMethod;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public Integer getDealDays() {
        return dealDays;
    }

    public void setDealDays(Integer dealDays) {
        this.dealDays = dealDays;
    }
}

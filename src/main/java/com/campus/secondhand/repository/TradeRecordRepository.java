package com.campus.secondhand.repository;

import com.campus.secondhand.entity.TradeRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface TradeRecordRepository extends JpaRepository<TradeRecord, Long> {

    /** 总量 / 成交额 / 均价 / 平均周期 一次取回 */
    @Query("""
            select count(t), coalesce(sum(t.dealPrice), 0), coalesce(avg(t.dealPrice), 0),
                   coalesce(avg(t.dealDays), 0)
            from TradeRecord t
            """)
    List<Object[]> summary();

    /** 品类维度：成交量、成交额、均价、挂牌原价合计（用于计算整体折扣率） */
    @Query("""
            select t.goods.category, count(t), sum(t.dealPrice), avg(t.dealPrice), sum(t.goods.originalPrice)
            from TradeRecord t
            group by t.goods.category
            order by count(t) desc
            """)
    List<Object[]> categoryStats();

    @Query("""
            select t.campus, count(t), sum(t.dealPrice), avg(t.dealPrice)
            from TradeRecord t
            group by t.campus
            order by count(t) desc
            """)
    List<Object[]> campusStats();

    @Query("""
            select t.tradeMethod, count(t), sum(t.dealPrice)
            from TradeRecord t
            group by t.tradeMethod
            order by count(t) desc
            """)
    List<Object[]> methodStats();

    @Query("""
            select year(t.dealTime), month(t.dealTime), count(t), sum(t.dealPrice), avg(t.dealPrice)
            from TradeRecord t
            group by year(t.dealTime), month(t.dealTime)
            order by year(t.dealTime), month(t.dealTime)
            """)
    List<Object[]> monthlyStats();

    @Query("select t.goods.category, t.dealPrice from TradeRecord t")
    List<Object[]> priceByCategory();

    @Query("select t.dealTime from TradeRecord t")
    List<LocalDateTime> findAllDealTimes();

    @Query("select t.dealPrice, t.goods.originalPrice, t.goods.category from TradeRecord t")
    List<Object[]> priceVsOriginal();

    @Query("""
            select t.dealDays, count(t)
            from TradeRecord t
            group by t.dealDays
            order by t.dealDays
            """)
    List<Object[]> dealDaysDistribution();

    @Query("""
            select t.location, count(t)
            from TradeRecord t
            group by t.location
            order by count(t) desc
            """)
    List<Object[]> locationRanking(Pageable pageable);

    @Query("""
            select t.campus, t.goods.category, count(t)
            from TradeRecord t
            group by t.campus, t.goods.category
            """)
    List<Object[]> campusCategoryMatrix();

    @Query("select t.rating, count(t) from TradeRecord t group by t.rating order by t.rating")
    List<Object[]> ratingDistribution();
}

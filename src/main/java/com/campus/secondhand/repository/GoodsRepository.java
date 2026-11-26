package com.campus.secondhand.repository;

import com.campus.secondhand.entity.Goods;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface GoodsRepository extends JpaRepository<Goods, Long>, JpaSpecificationExecutor<Goods> {

    long countByStatus(String status);

    @Query("select distinct g.category from Goods g where g.category is not null order by g.category")
    List<String> findDistinctCategories();

    @Query("select distinct g.campus from Goods g where g.campus is not null order by g.campus")
    List<String> findDistinctCampuses();

    /** 在售商品的挂牌总价值 */
    @Query("select coalesce(sum(g.price), 0) from Goods g where g.status = 'ON_SALE'")
    BigDecimal sumOnSalePrice();

    /** 品类 × 成色 的商品数量（堆叠柱状图） */
    @Query("""
            select g.category, g.condition, count(g)
            from Goods g
            group by g.category, g.condition
            """)
    List<Object[]> categoryConditionMatrix();

    /** 各品类挂牌均价与挂牌量 */
    @Query("""
            select g.category, count(g), avg(g.price)
            from Goods g
            group by g.category
            """)
    List<Object[]> categoryListingStat();
}

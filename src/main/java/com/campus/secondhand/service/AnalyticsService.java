package com.campus.secondhand.service;

import com.campus.secondhand.dto.*;
import com.campus.secondhand.repository.GoodsRepository;
import com.campus.secondhand.repository.TradeRecordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 统计分析服务：所有图表数据都从这里产出
 *
 * 设计说明：
 * - 计数、求和、均值等聚合下推到数据库（JPQL group by），避免全表加载；
 * - 分位数、时段热力、价格分桶等 SQL 表达繁琐的指标在内存中计算（数据量在万级以内，耗时可忽略）。
 */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final GoodsRepository goodsRepository;
    private final TradeRecordRepository tradeRepository;

    public AnalyticsService(GoodsRepository goodsRepository, TradeRecordRepository tradeRepository) {
        this.goodsRepository = goodsRepository;
        this.tradeRepository = tradeRepository;
    }

    // ==================== 1. 核心指标 ====================

    public KpiVO kpi() {
        long goodsTotal = goodsRepository.count();
        long sold = goodsRepository.countByStatus("SOLD");
        long onSale = goodsRepository.countByStatus("ON_SALE");

        Object[] s = tradeRepository.summary().get(0);
        long tradeCount = toLong(s[0]);
        BigDecimal gmv = toDecimal(s[1]);
        BigDecimal avgPrice = toDecimal(s[2]);
        double avgDays = toDouble(s[3]);

        double avgDiscount = 0;
        List<Object[]> pricePairs = tradeRepository.priceVsOriginal();
        double ratioSum = 0;
        int ratioCount = 0;
        for (Object[] row : pricePairs) {
            double deal = toDouble(row[0]);
            double original = toDouble(row[1]);
            if (original > 0) {
                ratioSum += deal / original;
                ratioCount++;
            }
        }
        if (ratioCount > 0) {
            avgDiscount = ratioSum / ratioCount;
        }

        return new KpiVO(
                goodsTotal, sold, onSale, tradeCount,
                gmv.setScale(2, RoundingMode.HALF_UP),
                avgPrice.setScale(2, RoundingMode.HALF_UP),
                goodsTotal == 0 ? 0 : round1(sold * 100.0 / goodsTotal),
                round1(avgDays),
                round4(avgDiscount),
                goodsRepository.findDistinctCategories().size()
        );
    }

    // ==================== 2. 品类分析 ====================

    public List<CategoryStat> categoryStats() {
        List<Object[]> rows = tradeRepository.categoryStats();
        long total = 0;
        for (Object[] row : rows) {
            total += toLong(row[1]);
        }
        List<CategoryStat> list = new ArrayList<>();
        for (Object[] row : rows) {
            long count = toLong(row[1]);
            BigDecimal gmv = toDecimal(row[2]);
            BigDecimal avgPrice = toDecimal(row[3]).setScale(2, RoundingMode.HALF_UP);
            BigDecimal originalSum = toDecimal(row[4]);
            double discount = originalSum.compareTo(BigDecimal.ZERO) > 0
                    ? gmv.doubleValue() / originalSum.doubleValue() : 0;
            list.add(new CategoryStat((String) row[0], count, gmv.setScale(2, RoundingMode.HALF_UP),
                    avgPrice, round4(discount), total == 0 ? 0 : round1(count * 100.0 / total)));
        }
        return list;
    }

    /** 品类供需：挂牌量、成交量、成交率、均价对比 */
    public List<SupplyDemand> categorySupplyDemand() {
        Map<String, long[]> listing = new HashMap<>();
        Map<String, BigDecimal> listingPrice = new HashMap<>();
        for (Object[] row : goodsRepository.categoryListingStat()) {
            listing.put((String) row[0], new long[]{toLong(row[1])});
            listingPrice.put((String) row[0], toDecimal(row[2]));
        }
        List<SupplyDemand> list = new ArrayList<>();
        for (CategoryStat cs : categoryStats()) {
            long[] l = listing.getOrDefault(cs.name(), new long[]{0});
            long sold = cs.count();
            list.add(new SupplyDemand(cs.name(), l[0], sold,
                    l[0] == 0 ? 0 : round1(sold * 100.0 / l[0]),
                    listingPrice.getOrDefault(cs.name(), BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    cs.avgPrice()));
        }
        list.sort((a, b) -> Long.compare(b.listing(), a.listing()));
        return list;
    }

    /** 品类 × 成色 的商品数量矩阵，用于堆叠柱状图 */
    public Map<String, Object> categoryCondition() {
        List<String> categories = new ArrayList<>();
        LinkedHashSet<String> conditions = new LinkedHashSet<>(
                List.of("全新", "99新", "95新", "9成新", "8成新", "7成及以下"));
        Map<String, Map<String, Long>> matrix = new LinkedHashMap<>();
        for (Object[] row : goodsRepository.categoryConditionMatrix()) {
            String category = (String) row[0];
            String condition = (String) row[1];
            long count = toLong(row[2]);
            categories.add(category);
            matrix.computeIfAbsent(category, k -> new LinkedHashMap<>()).merge(condition, count, Long::sum);
        }
        List<String> distinctCategories = new ArrayList<>(new LinkedHashSet<>(categories));
        List<Map<String, Object>> series = new ArrayList<>();
        for (String condition : conditions) {
            List<Long> data = new ArrayList<>();
            for (String category : distinctCategories) {
                data.add(matrix.getOrDefault(category, Map.of()).getOrDefault(condition, 0L));
            }
            series.add(Map.of("name", condition, "data", data));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categories", distinctCategories);
        result.put("conditions", new ArrayList<>(conditions));
        result.put("series", series);
        return result;
    }

    // ==================== 3. 价格分析 ====================

    /** 成交价区间分布 */
    public List<NameValue> priceDistribution() {
        double[] edges = {0, 50, 100, 200, 300, 500, 800, 1200, 2000, 3500, Double.MAX_VALUE};
        String[] labels = {"0-50", "50-100", "100-200", "200-300", "300-500", "500-800",
                "800-1200", "1200-2000", "2000-3500", "3500+"};
        long[] counts = new long[labels.length];
        for (Object[] row : tradeRepository.priceVsOriginal()) {
            double price = toDouble(row[0]);
            for (int i = 0; i < edges.length - 1; i++) {
                if (price >= edges[i] && price < edges[i + 1]) {
                    counts[i]++;
                    break;
                }
            }
        }
        List<NameValue> list = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            list.add(new NameValue(labels[i], counts[i]));
        }
        return list;
    }

    /** 各品类成交价箱线图（仅统计样本量 >= 8 的品类） */
    public List<BoxStat> categoryPriceBox() {
        Map<String, List<Double>> grouped = new LinkedHashMap<>();
        for (Object[] row : tradeRepository.priceByCategory()) {
            grouped.computeIfAbsent((String) row[0], k -> new ArrayList<>()).add(toDouble(row[1]));
        }
        List<BoxStat> list = new ArrayList<>();
        for (Map.Entry<String, List<Double>> e : grouped.entrySet()) {
            List<Double> values = e.getValue();
            if (values.size() < 8) {
                continue;
            }
            Collections.sort(values);
            double min = values.get(0);
            double max = values.get(values.size() - 1);
            double q1 = percentile(values, 0.25);
            double median = percentile(values, 0.5);
            double q3 = percentile(values, 0.75);
            list.add(new BoxStat(e.getKey(), new double[]{
                    round2(min), round2(q1), round2(median), round2(q3), round2(max)}));
        }
        list.sort((a, b) -> Double.compare(b.values()[2], a.values()[2]));
        return list;
    }

    /** 折扣率分布（成交价 / 原价） */
    public List<NameValue> discountDistribution() {
        double[] edges = {0, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.01};
        String[] labels = {"3折以下", "3-4折", "4-5折", "5-6折", "6-7折", "7-8折", "8-9折", "9折以上"};
        long[] counts = new long[labels.length];
        for (Object[] row : tradeRepository.priceVsOriginal()) {
            double original = toDouble(row[1]);
            if (original <= 0) {
                continue;
            }
            double ratio = toDouble(row[0]) / original;
            for (int i = 0; i < edges.length - 1; i++) {
                if (ratio >= edges[i] && ratio < edges[i + 1]) {
                    counts[i]++;
                    break;
                }
            }
        }
        List<NameValue> list = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            list.add(new NameValue(labels[i], counts[i]));
        }
        return list;
    }

    /** 挂牌价 - 成交价 散点抽样（最多 300 个点） */
    public List<double[]> priceScatter(int limit) {
        List<Object[]> rows = tradeRepository.priceVsOriginal();
        List<double[]> points = new ArrayList<>();
        int step = Math.max(1, rows.size() / Math.max(1, limit));
        for (int i = 0; i < rows.size() && points.size() < limit; i += step) {
            Object[] row = rows.get(i);
            points.add(new double[]{toDouble(row[1]), toDouble(row[0])});
        }
        return points;
    }

    // ==================== 4. 时间分析 ====================

    /** 近 18 个月成交趋势（缺失月份补 0） */
    public List<MonthStat> monthlyTrend() {
        Map<String, MonthStat> map = new LinkedHashMap<>();
        for (Object[] row : tradeRepository.monthlyStats()) {
            int year = (int) toLong(row[0]);
            int month = (int) toLong(row[1]);
            String label = String.format("%d-%02d", year, month);
            map.put(label, new MonthStat(label, toLong(row[2]),
                    toDecimal(row[3]).setScale(2, RoundingMode.HALF_UP),
                    toDecimal(row[4]).setScale(2, RoundingMode.HALF_UP)));
        }
        List<MonthStat> list = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 17; i >= 0; i--) {
            LocalDateTime m = now.minusMonths(i);
            String label = String.format("%d-%02d", m.getYear(), m.getMonthValue());
            list.add(map.getOrDefault(label,
                    new MonthStat(label, 0, BigDecimal.ZERO, BigDecimal.ZERO)));
        }
        return list;
    }

    /** 星期 × 小时 成交热力图（完整 7×24 网格） */
    public List<HeatCell> weekdayHourHeatmap() {
        long[][] grid = new long[7][24];
        for (LocalDateTime time : tradeRepository.findAllDealTimes()) {
            if (time == null) {
                continue;
            }
            DayOfWeek dow = time.getDayOfWeek();
            grid[dow.getValue() - 1][time.getHour()]++;
        }
        List<HeatCell> cells = new ArrayList<>(168);
        for (int d = 0; d < 7; d++) {
            for (int h = 0; h < 24; h++) {
                cells.add(new HeatCell(d + 1, h, grid[d][h]));
            }
        }
        return cells;
    }

    /** 24 小时成交分布 */
    public List<NameValue> hourDistribution() {
        long[] hours = new long[24];
        for (LocalDateTime time : tradeRepository.findAllDealTimes()) {
            if (time != null) {
                hours[time.getHour()]++;
            }
        }
        List<NameValue> list = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            list.add(new NameValue(String.format("%02d:00", h), hours[h]));
        }
        return list;
    }

    /** 成交周期分布（发布 -> 成交的天数） */
    public List<NameValue> dealDaysDistribution() {
        String[] labels = {"1-3 天", "4-7 天", "8-15 天", "16-30 天", "30 天以上"};
        long[] counts = new long[labels.length];
        for (Object[] row : tradeRepository.dealDaysDistribution()) {
            int days = (int) toLong(row[0]);
            long count = toLong(row[1]);
            if (days <= 3) {
                counts[0] += count;
            } else if (days <= 7) {
                counts[1] += count;
            } else if (days <= 15) {
                counts[2] += count;
            } else if (days <= 30) {
                counts[3] += count;
            } else {
                counts[4] += count;
            }
        }
        List<NameValue> list = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            list.add(new NameValue(labels[i], counts[i]));
        }
        return list;
    }

    // ==================== 5. 校区 / 交易方式 ====================

    public List<CampusStat> campusStats() {
        List<CampusStat> list = new ArrayList<>();
        for (Object[] row : tradeRepository.campusStats()) {
            list.add(new CampusStat((String) row[0], toLong(row[1]),
                    toDecimal(row[2]).setScale(2, RoundingMode.HALF_UP),
                    toDecimal(row[3]).setScale(2, RoundingMode.HALF_UP)));
        }
        return list;
    }

    public List<MethodStat> methodStats() {
        List<MethodStat> list = new ArrayList<>();
        for (Object[] row : tradeRepository.methodStats()) {
            list.add(new MethodStat((String) row[0], toLong(row[1]),
                    toDecimal(row[2]).setScale(2, RoundingMode.HALF_UP)));
        }
        return list;
    }

    public List<NameValue> locationRanking(int limit) {
        List<NameValue> list = new ArrayList<>();
        for (Object[] row : tradeRepository.locationRanking(PageRequest.of(0, limit))) {
            list.add(new NameValue((String) row[0], toLong(row[1])));
        }
        return list;
    }

    /** 校区 × 品类 成交热力图 */
    public Map<String, Object> campusCategoryHeatmap() {
        List<String> campuses = goodsRepository.findDistinctCampuses();
        List<String> categories = goodsRepository.findDistinctCategories();
        Map<String, Integer> campusIdx = new HashMap<>();
        Map<String, Integer> categoryIdx = new HashMap<>();
        for (int i = 0; i < campuses.size(); i++) {
            campusIdx.put(campuses.get(i), i);
        }
        for (int i = 0; i < categories.size(); i++) {
            categoryIdx.put(categories.get(i), i);
        }
        List<int[]> data = new ArrayList<>();
        long max = 0;
        for (Object[] row : tradeRepository.campusCategoryMatrix()) {
            String campus = (String) row[0];
            String category = (String) row[1];
            long count = toLong(row[2]);
            Integer ci = campusIdx.get(campus);
            Integer gi = categoryIdx.get(category);
            if (ci == null || gi == null) {
                continue;
            }
            data.add(new int[]{gi, ci, (int) count});
            max = Math.max(max, count);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("campuses", campuses);
        result.put("categories", categories);
        result.put("data", data);
        result.put("max", max);
        return result;
    }

    /** 买家评价分布 */
    public List<NameValue> ratingDistribution() {
        Map<Integer, Long> map = new TreeMap<>();
        for (Object[] row : tradeRepository.ratingDistribution()) {
            map.put((int) toLong(row[0]), toLong(row[1]));
        }
        List<NameValue> list = new ArrayList<>();
        for (int star = 1; star <= 5; star++) {
            list.add(new NameValue(star + " 星", map.getOrDefault(star, 0L)));
        }
        return list;
    }

    // ==================== 工具方法 ====================

    private static double percentile(List<Double> sorted, double p) {
        if (sorted.isEmpty()) {
            return 0;
        }
        double pos = p * (sorted.size() - 1);
        int lower = (int) Math.floor(pos);
        int upper = (int) Math.ceil(pos);
        if (lower == upper) {
            return sorted.get(lower);
        }
        double weight = pos - lower;
        return sorted.get(lower) * (1 - weight) + sorted.get(upper) * weight;
    }

    private static long toLong(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }

    private static double toDouble(Object o) {
        return o == null ? 0 : ((Number) o).doubleValue();
    }

    private static BigDecimal toDecimal(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        if (o instanceof BigDecimal bd) {
            return bd;
        }
        return BigDecimal.valueOf(((Number) o).doubleValue());
    }

    private static double round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static double round4(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}

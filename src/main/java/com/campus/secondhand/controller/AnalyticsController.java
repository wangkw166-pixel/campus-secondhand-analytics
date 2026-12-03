package com.campus.secondhand.controller;

import com.campus.secondhand.common.ApiResponse;
import com.campus.secondhand.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统计分析接口（全部返回 ECharts 可直接消费的结构）
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    /** 首页总览：一次请求返回大屏首屏所需的全部数据 */
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kpi", analyticsService.kpi());
        data.put("monthly", analyticsService.monthlyTrend());
        data.put("category", analyticsService.categoryStats());
        data.put("campus", analyticsService.campusStats());
        data.put("method", analyticsService.methodStats());
        data.put("dealDays", analyticsService.dealDaysDistribution());
        return ApiResponse.ok(data);
    }

    @GetMapping("/kpi")
    public ApiResponse<?> kpi() {
        return ApiResponse.ok(analyticsService.kpi());
    }

    @GetMapping("/category")
    public ApiResponse<?> category() {
        return ApiResponse.ok(analyticsService.categoryStats());
    }

    @GetMapping("/category/supply-demand")
    public ApiResponse<?> supplyDemand() {
        return ApiResponse.ok(analyticsService.categorySupplyDemand());
    }

    @GetMapping("/category/condition")
    public ApiResponse<?> categoryCondition() {
        return ApiResponse.ok(analyticsService.categoryCondition());
    }

    @GetMapping("/price/distribution")
    public ApiResponse<?> priceDistribution() {
        return ApiResponse.ok(analyticsService.priceDistribution());
    }

    @GetMapping("/price/box")
    public ApiResponse<?> priceBox() {
        return ApiResponse.ok(analyticsService.categoryPriceBox());
    }

    @GetMapping("/price/discount")
    public ApiResponse<?> discount() {
        return ApiResponse.ok(analyticsService.discountDistribution());
    }

    @GetMapping("/price/scatter")
    public ApiResponse<?> scatter(@RequestParam(defaultValue = "300") int limit) {
        return ApiResponse.ok(analyticsService.priceScatter(limit));
    }

    @GetMapping("/time/monthly")
    public ApiResponse<?> monthly() {
        return ApiResponse.ok(analyticsService.monthlyTrend());
    }

    @GetMapping("/time/heatmap")
    public ApiResponse<?> heatmap() {
        return ApiResponse.ok(analyticsService.weekdayHourHeatmap());
    }

    @GetMapping("/time/hour")
    public ApiResponse<?> hour() {
        return ApiResponse.ok(analyticsService.hourDistribution());
    }

    @GetMapping("/time/deal-days")
    public ApiResponse<?> dealDays() {
        return ApiResponse.ok(analyticsService.dealDaysDistribution());
    }

    @GetMapping("/campus")
    public ApiResponse<?> campus() {
        return ApiResponse.ok(analyticsService.campusStats());
    }

    @GetMapping("/campus/heatmap")
    public ApiResponse<?> campusHeatmap() {
        return ApiResponse.ok(analyticsService.campusCategoryHeatmap());
    }

    @GetMapping("/method")
    public ApiResponse<?> method() {
        return ApiResponse.ok(analyticsService.methodStats());
    }

    @GetMapping("/location")
    public ApiResponse<?> location(@RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.ok(analyticsService.locationRanking(limit));
    }

    @GetMapping("/rating")
    public ApiResponse<?> rating() {
        return ApiResponse.ok(analyticsService.ratingDistribution());
    }
}

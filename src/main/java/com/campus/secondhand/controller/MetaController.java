package com.campus.secondhand.controller;

import com.campus.secondhand.common.ApiResponse;
import com.campus.secondhand.repository.GoodsRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 元数据接口：为前端筛选下拉框提供选项
 */
@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final GoodsRepository goodsRepository;

    public MetaController(GoodsRepository goodsRepository) {
        this.goodsRepository = goodsRepository;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> meta() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("categories", goodsRepository.findDistinctCategories());
        data.put("campuses", goodsRepository.findDistinctCampuses());
        data.put("conditions", List.of("全新", "99新", "95新", "9成新", "8成新", "7成及以下"));
        data.put("methods", List.of("面交", "自提", "快递"));
        data.put("statuses", List.of(
                Map.of("value", "ON_SALE", "label", "在售"),
                Map.of("value", "SOLD", "label", "已成交"),
                Map.of("value", "OFF_SHELF", "label", "已下架")
        ));
        return ApiResponse.ok(data);
    }
}

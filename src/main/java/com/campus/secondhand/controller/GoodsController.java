package com.campus.secondhand.controller;

import com.campus.secondhand.common.ApiResponse;
import com.campus.secondhand.dto.GoodsRow;
import com.campus.secondhand.dto.PageResult;
import com.campus.secondhand.entity.Goods;
import com.campus.secondhand.service.GoodsService;
import org.springframework.web.bind.annotation.*;

/**
 * 商品明细接口
 */
@RestController
@RequestMapping("/api/goods")
public class GoodsController {

    private final GoodsService goodsService;

    public GoodsController(GoodsService goodsService) {
        this.goodsService = goodsService;
    }

    @GetMapping
    public ApiResponse<PageResult<GoodsRow>> list(@RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String category,
                                                 @RequestParam(required = false) String campus,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(goodsService.search(keyword, category, campus, status, page, size));
    }

    @PostMapping
    public ApiResponse<Goods> create(@RequestBody Goods goods) {
        return ApiResponse.ok(goodsService.create(goods));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        goodsService.delete(id);
        return ApiResponse.ok();
    }
}

package com.campus.secondhand.controller;

import com.campus.secondhand.common.ApiResponse;
import com.campus.secondhand.service.DataGenService;
import com.campus.secondhand.service.GoodsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 数据管理接口：模拟数据生成、重置、CSV 导入导出
 */
@RestController
@RequestMapping("/api/data")
public class DataController {

    private final DataGenService dataGenService;
    private final GoodsService goodsService;

    public DataController(DataGenService dataGenService, GoodsService goodsService) {
        this.dataGenService = dataGenService;
        this.goodsService = goodsService;
    }

    /** 重新生成模拟数据（会清空现有数据） */
    @PostMapping("/generate")
    public ApiResponse<Map<String, Object>> generate(@RequestParam(defaultValue = "2400") int count) {
        return ApiResponse.ok(dataGenService.generate(count));
    }

    /** 清空全部数据 */
    @PostMapping("/reset")
    public ApiResponse<Void> reset() {
        dataGenService.clearAll();
        return ApiResponse.ok();
    }

    /** 导入 CSV */
    @PostMapping("/import")
    public ApiResponse<Map<String, Object>> importCsv(@RequestParam("file") MultipartFile file)
            throws IOException {
        return ApiResponse.ok(goodsService.importCsv(file));
    }

    /** 下载导入模板 */
    @GetMapping("/template")
    public ResponseEntity<byte[]> template() {
        String csv = "\uFEFF标题,品类,原价,挂牌价,成色,校区,卖家,发布时间,状态,浏览量\n"
                + "95新 机械键盘 87键 红轴,数码电子,399,220,95新,东校区,阿泽,2026-03-12 19:30:00,在售,56\n"
                + "高等数学 第七版 上下册,图书教材,79,25,8成新,西校区,小满,2026-03-15 10:20:00,已成交,132\n";
        return download(csv.getBytes(StandardCharsets.UTF_8), "商品导入模板.csv");
    }

    /** 导出全部商品数据 */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        return download(goodsService.exportCsv(), "校园二手商品数据.csv");
    }

    private ResponseEntity<byte[]> download(byte[] bytes, String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"data.csv\"; filename*=UTF-8''" + encoded)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }
}

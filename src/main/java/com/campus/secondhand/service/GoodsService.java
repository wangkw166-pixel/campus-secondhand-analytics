package com.campus.secondhand.service;

import com.campus.secondhand.dto.GoodsRow;
import com.campus.secondhand.dto.PageResult;
import com.campus.secondhand.entity.Goods;
import com.campus.secondhand.repository.GoodsRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 商品查询 / 维护 / CSV 导入导出
 */
@Service
public class GoodsService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> CSV_HEADER =
            List.of("标题", "品类", "原价", "挂牌价", "成色", "校区", "卖家", "发布时间", "状态", "浏览量");

    private final GoodsRepository goodsRepository;

    public GoodsService(GoodsRepository goodsRepository) {
        this.goodsRepository = goodsRepository;
    }

    /** 多条件分页检索 */
    @Transactional(readOnly = true)
    public PageResult<GoodsRow> search(String keyword, String category, String campus, String status,
                                       int page, int size) {
        int safePage = Math.max(0, page - 1);
        int safeSize = Math.min(100, Math.max(5, size));

        Specification<Goods> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("sellerName")), like)
                ));
            }
            if (hasText(category)) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (hasText(campus)) {
                predicates.add(cb.equal(root.get("campus"), campus));
            }
            if (hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Goods> result = goodsRepository.findAll(spec,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "publishTime")));

        List<GoodsRow> rows = result.getContent().stream().map(GoodsRow::of).toList();
        return new PageResult<>(result.getTotalElements(), safePage + 1, safeSize, result.getTotalPages(), rows);
    }

    @Transactional
    public Goods create(Goods goods) {
        if (!hasText(goods.getTitle()) || !hasText(goods.getCategory())) {
            throw new IllegalArgumentException("标题和品类不能为空");
        }
        if (goods.getPublishTime() == null) {
            goods.setPublishTime(LocalDateTime.now());
        }
        if (goods.getStatus() == null) {
            goods.setStatus("ON_SALE");
        }
        if (goods.getViewCount() == null) {
            goods.setViewCount(0);
        }
        if (goods.getFavoriteCount() == null) {
            goods.setFavoriteCount(0);
        }
        return goodsRepository.save(goods);
    }

    @Transactional
    public void delete(Long id) {
        if (!goodsRepository.existsById(id)) {
            throw new IllegalArgumentException("商品不存在：" + id);
        }
        goodsRepository.deleteById(id);
    }

    /** 导入 CSV，返回统计结果 */
    @Transactional
    public Map<String, Object> importCsv(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要导入的 CSV 文件");
        }
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        if (content.contains("\uFFFD")) {
            // UTF-8 解码出现乱码时按 GBK 重试（兼容 Excel 导出的中文 CSV）
            content = new String(file.getBytes(), "GBK");
        }
        content = content.replace("\uFEFF", "");

        List<Goods> batch = new ArrayList<>();
        int lineNo = 0;
        int skipped = 0;
        Map<String, Integer> header = null;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)),
                        StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                List<String> cells = splitCsvLine(line);
                if (header == null) {
                    header = buildHeaderIndex(cells);
                    continue;
                }
                Goods goods = parseRow(cells, header);
                if (goods == null) {
                    skipped++;
                } else {
                    batch.add(goods);
                }
            }
        }
        if (header == null) {
            throw new IllegalArgumentException("CSV 文件为空或缺少表头");
        }
        goodsRepository.saveAll(batch);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("imported", batch.size());
        result.put("skipped", skipped);
        result.put("totalLines", Math.max(0, lineNo - 1));
        return result;
    }

    /** 导出全部商品为 CSV（带 BOM，Excel 直接打开不乱码） */
    @Transactional(readOnly = true)
    public byte[] exportCsv() {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append(String.join(",", CSV_HEADER)).append("\n");
        for (Goods g : goodsRepository.findAll(Sort.by(Sort.Direction.DESC, "publishTime"))) {
            sb.append(escape(g.getTitle())).append(',')
                    .append(escape(g.getCategory())).append(',')
                    .append(g.getOriginalPrice() == null ? "" : g.getOriginalPrice()).append(',')
                    .append(g.getPrice() == null ? "" : g.getPrice()).append(',')
                    .append(escape(g.getCondition())).append(',')
                    .append(escape(g.getCampus())).append(',')
                    .append(escape(g.getSellerName())).append(',')
                    .append(g.getPublishTime() == null ? "" : g.getPublishTime().format(TIME_FMT)).append(',')
                    .append(statusText(g.getStatus())).append(',')
                    .append(g.getViewCount() == null ? 0 : g.getViewCount())
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ==================== CSV 解析细节 ====================

    private Map<String, Integer> buildHeaderIndex(List<String> headerCells) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headerCells.size(); i++) {
            map.put(headerCells.get(i).trim(), i);
        }
        if (!map.containsKey("标题") && !map.containsKey("title")) {
            throw new IllegalArgumentException("CSV 表头需包含「标题」列，可参考导出的模板文件");
        }
        return map;
    }

    private Goods parseRow(List<String> cells, Map<String, Integer> header) {
        String title = cell(cells, header, "标题", "title");
        if (!hasText(title)) {
            return null;
        }
        Goods g = new Goods();
        g.setTitle(title);
        g.setCategory(defaultIfBlank(cell(cells, header, "品类", "category"), "其他"));
        g.setOriginalPrice(parseDecimal(cell(cells, header, "原价", "originalPrice")));
        g.setPrice(parseDecimal(cell(cells, header, "挂牌价", "price")));
        g.setCondition(defaultIfBlank(cell(cells, header, "成色", "condition"), "9成新"));
        g.setCampus(defaultIfBlank(cell(cells, header, "校区", "campus"), "东校区"));
        g.setSellerName(defaultIfBlank(cell(cells, header, "卖家", "sellerName"), "匿名用户"));
        g.setStatus(parseStatus(cell(cells, header, "状态", "status")));
        g.setViewCount((int) Math.max(0, parseDecimal(cell(cells, header, "浏览量", "viewCount")).doubleValue()));
        g.setFavoriteCount(0);
        g.setDescription("CSV 批量导入商品");

        String time = cell(cells, header, "发布时间", "publishTime");
        LocalDateTime publishTime = LocalDateTime.now();
        if (hasText(time)) {
            try {
                publishTime = LocalDateTime.parse(time.trim().replace('/', '-'), TIME_FMT);
            } catch (Exception ignored) {
                // 时间格式不规范时使用当前时间，保证导入不中断
            }
        }
        g.setPublishTime(publishTime);
        if (g.getPrice() == null && g.getOriginalPrice() != null) {
            g.setPrice(g.getOriginalPrice().multiply(new BigDecimal("0.6")));
        }
        if (g.getOriginalPrice() == null) {
            g.setOriginalPrice(g.getPrice() == null ? BigDecimal.ZERO : g.getPrice());
        }
        return g;
    }

    private static String cell(List<String> cells, Map<String, Integer> header, String... names) {
        for (String name : names) {
            Integer idx = header.get(name);
            if (idx != null && idx < cells.size()) {
                String v = cells.get(idx).trim();
                if (!v.isEmpty()) {
                    return v;
                }
            }
        }
        return "";
    }

    private static BigDecimal parseDecimal(String v) {
        if (!hasText(v)) {
            return null;
        }
        try {
            return new BigDecimal(v.replace("¥", "").replace(",", "").trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String parseStatus(String v) {
        if (!hasText(v)) {
            return "ON_SALE";
        }
        return switch (v.trim()) {
            case "已成交", "已售", "SOLD", "sold" -> "SOLD";
            case "已下架", "OFF_SHELF", "off_shelf" -> "OFF_SHELF";
            default -> "ON_SALE";
        };
    }

    private static String statusText(String status) {
        if (status == null) {
            return "在售";
        }
        return switch (status) {
            case "SOLD" -> "已成交";
            case "OFF_SHELF" -> "已下架";
            default -> "在售";
        };
    }

    /** 支持双引号包裹字段的简易 CSV 拆分 */
    private static List<String> splitCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                cells.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        cells.add(sb.toString());
        return cells;
    }

    private static String escape(String v) {
        if (v == null) {
            return "";
        }
        return v.contains(",") || v.contains("\"") || v.contains("\n")
                ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String defaultIfBlank(String v, String def) {
        return hasText(v) ? v : def;
    }
}

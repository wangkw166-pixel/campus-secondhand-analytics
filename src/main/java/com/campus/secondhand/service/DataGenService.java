package com.campus.secondhand.service;

import com.campus.secondhand.entity.Goods;
import com.campus.secondhand.entity.TradeRecord;
import com.campus.secondhand.repository.GoodsRepository;
import com.campus.secondhand.repository.TradeRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 模拟数据生成器
 *
 * 为了让统计结果具备「真实业务特征」，生成规则刻意贴近校园二手交易规律：
 * 1. 时间分布：开学季（9/10 月）与毕业季（6 月）是交易高峰，寒暑假明显回落；
 * 2. 时段分布：午休（12-13 点）与晚间（18-22 点）是成交高峰；
 * 3. 价格规律：成交价 = 原价 × 成色系数 × 议价系数，成色越好折扣越高；
 * 4. 品类规律：数码电子客单价最高、图书教材成交量最大且折扣最低；
 * 5. 交易方式：校园场景以面交为主，其次自提，快递占比最低。
 */
@Service
public class DataGenService {

    private static final Logger log = LoggerFactory.getLogger(DataGenService.class);

    /** 品类 -> 商品标题模板 */
    private static final Map<String, String[]> CATEGORY_TITLES = new LinkedHashMap<>();
    /** 品类 -> 原价基准区间 {min, max} */
    private static final Map<String, double[]> CATEGORY_PRICE = new LinkedHashMap<>();
    /** 品类 -> 成交量权重 */
    private static final Map<String, Double> CATEGORY_WEIGHT = new LinkedHashMap<>();

    static {
        CATEGORY_TITLES.put("数码电子", new String[]{
                "iPhone 13 128G 国行", "小米平板 5 Pro 6+128G", "机械键盘 87 键 红轴", "Kindle Paperwhite 4",
                "AirPods Pro 2 降噪耳机", "罗技 MX Master 3 无线鼠标", "24 寸显示器 1080P", "Switch OLED 续航版",
                "华为 Watch GT3 运动手表", "iPad 第九代 64G WiFi 版", "移动硬盘 1TB USB3.0", "索尼 A6000 微单套机"});
        CATEGORY_PRICE.put("数码电子", new double[]{199, 6800});
        CATEGORY_WEIGHT.put("数码电子", 1.55);

        CATEGORY_TITLES.put("图书教材", new String[]{
                "高等数学 第七版 上下册", "数据结构与算法分析 C 语言描述", "考研英语真题 2005-2025", "计算机网络 自顶向下方法",
                "Java 核心技术 卷 I", "线性代数 同济第六版", "概率论与数理统计", "英语四六级真题集",
                "操作系统概念 第九版", "数据库系统概论 第五版", "考研政治核心考案", "大学物理 上册"});
        CATEGORY_PRICE.put("图书教材", new double[]{8, 168});
        CATEGORY_WEIGHT.put("图书教材", 1.85);

        CATEGORY_TITLES.put("生活用品", new String[]{
                "宿舍小冰箱 50L", "落地衣架 可折叠", "台灯 护眼 LED", "电热水壶 1.5L",
                "收纳箱 大号三件套", "宿舍床帘 遮光款", "吹风机 负离子", "加湿器 静音款",
                "折叠桌 床上用小桌板", "晾衣架 不锈钢"});
        CATEGORY_PRICE.put("生活用品", new double[]{15, 460});
        CATEGORY_WEIGHT.put("生活用品", 1.30);

        CATEGORY_TITLES.put("运动户外", new String[]{
                "羽毛球拍 尤尼克斯", "篮球 斯伯丁 7 号", "跑步机 家用折叠", "瑜伽垫 加厚防滑",
                "自行车 捷安特 山地车", "滑板 双翘专业板", "帐篷 双人自动速开", "哑铃 可调节 20kg",
                "足球 5 号 比赛用球", "运动手环 计步防水"});
        CATEGORY_PRICE.put("运动户外", new double[]{25, 1600});
        CATEGORY_WEIGHT.put("运动户外", 0.95);

        CATEGORY_TITLES.put("美妆个护", new String[]{
                "兰蔻小黑瓶 30ml", "雅诗兰黛小棕瓶 50ml", "电动牙刷 飞利浦", "洗发水套装 去屑",
                "面膜 补水保湿 20 片", "口红 迪奥 999", "防晒霜 SPF50+", "卷发棒 陶瓷涂层"});
        CATEGORY_PRICE.put("美妆个护", new double[]{19, 900});
        CATEGORY_WEIGHT.put("美妆个护", 0.75);

        CATEGORY_TITLES.put("服饰鞋包", new String[]{
                "羽绒服 男款 L 码", "运动鞋 耐克 42 码", "双肩包 电脑背包", "牛仔裤 女款 27 码",
                "卫衣 宽松 加绒", "帆布鞋 匡威 37 码", "连衣裙 夏季新款", "棒球帽 遮阳"});
        CATEGORY_PRICE.put("服饰鞋包", new double[]{15, 1200});
        CATEGORY_WEIGHT.put("服饰鞋包", 1.05);

        CATEGORY_TITLES.put("乐器文娱", new String[]{
                "民谣吉他 41 寸", "电子琴 61 键", "尤克里里 23 寸", "画板 素描套装",
                "手绘板 Wacom CTL-472", "小提琴 4/4 初学", "桌游 狼人杀 全套", "拼图 1000 片"});
        CATEGORY_PRICE.put("乐器文娱", new double[]{30, 2200});
        CATEGORY_WEIGHT.put("乐器文娱", 0.60);

        CATEGORY_TITLES.put("代步工具", new String[]{
                "电动车 48V 锂电池", "折叠自行车 20 寸", "电动滑板车 便携", "自行车 通勤款 26 寸",
                "头盔 3C 认证", "电动车充电器 原装"});
        CATEGORY_PRICE.put("代步工具", new double[]{60, 3200});
        CATEGORY_WEIGHT.put("代步工具", 0.70);
    }

    private static final String[] CAMPUSES = {"东校区", "西校区", "南校区", "北校区", "新校区"};
    private static final double[] CAMPUS_WEIGHT = {1.45, 1.25, 0.95, 0.85, 0.70};

    private static final String[] CONDITIONS = {"全新", "99新", "95新", "9成新", "8成新", "7成及以下"};
    private static final double[] CONDITION_WEIGHT = {0.05, 0.20, 0.29, 0.24, 0.16, 0.06};
    /** 成色 -> 挂牌价相对原价的系数 */
    private static final double[] CONDITION_FACTOR = {0.86, 0.76, 0.66, 0.56, 0.46, 0.34};

    private static final String[] METHODS = {"面交", "自提", "快递"};
    private static final double[] METHOD_WEIGHT = {0.68, 0.22, 0.10};

    private static final String[] LOCATIONS = {"图书馆门口", "三食堂门口", "宿舍楼下", "菜鸟驿站", "教学楼大厅",
            "体育馆门口", "校园超市", "南门公交站", "快递服务中心", "学生活动中心"};

    private static final String[] NICKNAMES = {"阿泽", "小满", "Lemon", "橘子汽水", "图书馆钉子户", "早八人",
            "卷不动了", "深夜写代码", "二手搬运工", "爱吃辣条", "人间清醒", "考研人小张", "计科李同学",
            "会飞的鱼", "柚子茶", "三点一线", "宿舍长", "努力上岸", "白菜价出", "南门小卖部"};

    /** 月份权重：3 月开学、6 月毕业季、9-10 月开学季为高峰 */
    private static final double[] MONTH_WEIGHT = {
            0.55, 0.45, 1.55, 1.05, 1.00, 1.50, 0.62, 0.70, 1.95, 1.55, 1.10, 0.85};

    /** 时段权重：0-23 点 */
    private static final double[] HOUR_WEIGHT = {
            0.10, 0.05, 0.03, 0.02, 0.02, 0.03, 0.06, 0.18, 0.42, 0.58, 0.66, 0.72,
            1.00, 0.92, 0.62, 0.55, 0.60, 0.72, 0.95, 1.00, 0.98, 0.88, 0.55, 0.26};

    private final GoodsRepository goodsRepository;
    private final TradeRecordRepository tradeRepository;
    private final Random random = new Random(20261125L);

    @Value("${app.data.init-goods:2400}")
    private int initGoods;

    public DataGenService(GoodsRepository goodsRepository, TradeRecordRepository tradeRepository) {
        this.goodsRepository = goodsRepository;
        this.tradeRepository = tradeRepository;
    }

    /** 数据库为空时自动灌入样本数据 */
    @Transactional
    public void generateIfEmpty() {
        if (goodsRepository.count() > 0) {
            log.info("检测到已有数据，跳过初始化");
            return;
        }
        generate(initGoods);
    }

    /**
     * 重新生成全量数据
     *
     * @param goodsCount 商品数量，交易记录约为其 62%
     */
    @Transactional
    public Map<String, Object> generate(int goodsCount) {
        if (goodsCount < 50 || goodsCount > 50000) {
            throw new IllegalArgumentException("商品数量需在 50 ~ 50000 之间");
        }
        long start = System.currentTimeMillis();
        clearAll();

        LocalDateTime now = LocalDateTime.now();
        List<String> categoryPool = weightedPool(new ArrayList<>(CATEGORY_WEIGHT.keySet()),
                new ArrayList<>(CATEGORY_WEIGHT.values()));
        List<String> campusPool = weightedPool(List.of(CAMPUSES), toList(CAMPUS_WEIGHT));
        List<String> conditionPool = weightedPool(List.of(CONDITIONS), toList(CONDITION_WEIGHT));
        List<String> methodPool = weightedPool(List.of(METHODS), toList(METHOD_WEIGHT));

        List<Goods> goodsList = new ArrayList<>(goodsCount);
        List<TradeRecord> tradeList = new ArrayList<>(goodsCount);

        for (int i = 0; i < goodsCount; i++) {
            String category = categoryPool.get(random.nextInt(categoryPool.size()));
            String campus = campusPool.get(random.nextInt(campusPool.size()));
            int conditionIdx = CONDITIONS_INDEX.get(conditionPool.get(random.nextInt(conditionPool.size())));

            double[] priceRange = CATEGORY_PRICE.get(category);
            // 原价在对数区间内取值，避免低价商品过度集中
            double original = priceRange[0] * Math.pow(priceRange[1] / priceRange[0], random.nextDouble());
            original = Math.round(original / 5.0) * 5.0;
            if (original < 5) {
                original = 5;
            }
            // 挂牌价 = 原价 × 成色系数 × 随机浮动
            double listing = original * CONDITION_FACTOR[conditionIdx] * (0.92 + random.nextDouble() * 0.16);

            Goods g = new Goods();
            g.setCategory(category);
            g.setTitle(buildTitle(category, CONDITIONS[conditionIdx]));
            g.setOriginalPrice(money(original));
            g.setPrice(money(listing));
            g.setCondition(CONDITIONS[conditionIdx]);
            g.setCampus(campus);
            g.setSellerName(NICKNAMES[random.nextInt(NICKNAMES.length)]);
            g.setViewCount(5 + random.nextInt(120) + (int) (original / 40));
            g.setFavoriteCount(0 + random.nextInt(Math.max(2, g.getViewCount() / 8)));
            g.setDescription(CONDITIONS[conditionIdx] + "，" + campus + "当面验货，非诚勿扰。");

            // 状态分布：62% 已成交、33% 在售、5% 已下架
            double r = random.nextDouble();
            int dealDays = randomDealDays();
            LocalDateTime dealTime = randomDealTime(now);
            if (r < 0.62) {
                g.setStatus("SOLD");
                g.setPublishTime(dealTime.minusDays(dealDays).minusHours(random.nextInt(12)));
                tradeList.add(buildTrade(g, dealTime, campus, methodPool, conditionIdx));
            } else if (r < 0.95) {
                g.setStatus("ON_SALE");
                g.setPublishTime(now.minusDays(random.nextInt(60)).minusHours(random.nextInt(24)));
            } else {
                g.setStatus("OFF_SHELF");
                g.setPublishTime(now.minusDays(60L + random.nextInt(240)));
            }
            goodsList.add(g);
        }

        goodsRepository.saveAll(goodsList);
        tradeRepository.saveAll(tradeList);

        long cost = System.currentTimeMillis() - start;
        log.info("模拟数据生成完成：商品 {} 条，成交 {} 条，耗时 {} ms", goodsList.size(), tradeList.size(), cost);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("goods", goodsList.size());
        result.put("trades", tradeList.size());
        result.put("costMs", cost);
        return result;
    }

    @Transactional
    public void clearAll() {
        tradeRepository.deleteAllInBatch();
        goodsRepository.deleteAllInBatch();
    }

    // ==================== 内部方法 ====================

    private static final Map<String, Integer> CONDITIONS_INDEX = Map.of(
            "全新", 0, "99新", 1, "95新", 2, "9成新", 3, "8成新", 4, "7成及以下", 5);

    private TradeRecord buildTrade(Goods g, LocalDateTime dealTime, String campus,
                                   List<String> methodPool, int conditionIdx) {
        TradeRecord t = new TradeRecord();
        t.setGoods(g);
        t.setBuyerName(NICKNAMES[random.nextInt(NICKNAMES.length)]);
        // 成交价 = 挂牌价 × 议价系数（成色越差、单价越高，议价空间越大）
        double bargain = 1.0 - random.nextDouble() * (0.05 + conditionIdx * 0.015);
        t.setDealPrice(money(g.getPrice().doubleValue() * bargain));
        t.setDealTime(dealTime);
        t.setTradeMethod(methodPool.get(random.nextInt(methodPool.size())));
        t.setCampus(campus);
        t.setLocation(LOCATIONS[random.nextInt(LOCATIONS.length)]);
        t.setDealDays((int) java.time.Duration.between(g.getPublishTime(), dealTime).toDays());
        t.setRating(weightedRating());
        return t;
    }

    private int weightedRating() {
        double r = random.nextDouble();
        if (r < 0.48) {
            return 5;
        } else if (r < 0.78) {
            return 4;
        } else if (r < 0.90) {
            return 3;
        } else if (r < 0.96) {
            return 2;
        }
        return 1;
    }

    private int randomDealDays() {
        double r = random.nextDouble();
        if (r < 0.38) {
            return 1 + random.nextInt(3);
        } else if (r < 0.63) {
            return 4 + random.nextInt(4);
        } else if (r < 0.83) {
            return 8 + random.nextInt(8);
        } else if (r < 0.95) {
            return 16 + random.nextInt(15);
        }
        return 31 + random.nextInt(30);
    }

    /** 按「月份权重 + 时段权重」随机生成成交时间，覆盖最近 18 个月 */
    private LocalDateTime randomDealTime(LocalDateTime now) {
        int monthOffset = 0;
        double total = 0;
        double[] weights = new double[18];
        for (int i = 0; i < 18; i++) {
            int month = now.minusMonths(i).getMonthValue();
            weights[i] = MONTH_WEIGHT[month - 1] * (1.0 - i * 0.012);
            total += weights[i];
        }
        double pick = random.nextDouble() * total;
        double acc = 0;
        for (int i = 0; i < 18; i++) {
            acc += weights[i];
            if (pick <= acc) {
                monthOffset = i;
                break;
            }
        }
        YearMonth ym = YearMonth.from(now.minusMonths(monthOffset));
        int day = 1 + random.nextInt(ym.lengthOfMonth());
        int hour = pickWeightedIndex(HOUR_WEIGHT);
        int minute = random.nextInt(60);
        LocalDateTime time = ym.atDay(day).atTime(hour, minute);
        return time.isAfter(now) ? now.minusHours(1 + random.nextInt(30)) : time;
    }

    private String buildTitle(String category, String condition) {
        String[] pool = CATEGORY_TITLES.get(category);
        String base = pool[random.nextInt(pool.length)];
        // 部分商品标题带成色前缀，贴近真实挂牌习惯
        return random.nextDouble() < 0.55 ? condition + " " + base : base;
    }

    private static int pickWeightedIndex(double[] weights) {
        double total = 0;
        for (double w : weights) {
            total += w;
        }
        double pick = java.util.concurrent.ThreadLocalRandom.current().nextDouble() * total;
        double acc = 0;
        for (int i = 0; i < weights.length; i++) {
            acc += weights[i];
            if (pick <= acc) {
                return i;
            }
        }
        return weights.length - 1;
    }

    /** 按权重把名称展开成候选池，抽取时直接随机取即可 */
    private static List<String> weightedPool(List<String> names, List<Double> weights) {
        List<String> pool = new ArrayList<>();
        double min = weights.stream().mapToDouble(Double::doubleValue).min().orElse(1);
        for (int i = 0; i < names.size(); i++) {
            int repeat = (int) Math.round(weights.get(i) / min * 10);
            for (int k = 0; k < Math.max(1, repeat); k++) {
                pool.add(names.get(i));
            }
        }
        return pool;
    }

    private static List<Double> toList(double[] arr) {
        List<Double> list = new ArrayList<>(arr.length);
        for (double v : arr) {
            list.add(v);
        }
        return list;
    }

    private static BigDecimal money(double v) {
        return BigDecimal.valueOf(Math.max(0.5, v)).setScale(2, RoundingMode.HALF_UP);
    }
}

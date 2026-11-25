-- =====================================================================
-- 校园二手交易数据分析与可视化系统 - MySQL 建库建表脚本
-- 适用版本：MySQL 5.7 / 8.x
-- 说明：项目默认使用 H2 内嵌库，无需执行本脚本；
--       若切换到 MySQL（spring.profiles.active=mysql），可先执行本脚本建库。
--       即使不执行，Hibernate 的 ddl-auto=update 也会自动建表。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS campus_secondhand
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE campus_secondhand;

-- ---------------------------------------------------------------------
-- 1. 二手商品表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS t_trade;
DROP TABLE IF EXISTS t_goods;

CREATE TABLE t_goods
(
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title          VARCHAR(120) NOT NULL COMMENT '商品标题',
    category       VARCHAR(32)  NOT NULL COMMENT '所属品类',
    original_price DECIMAL(10, 2) DEFAULT NULL COMMENT '商品原价',
    price          DECIMAL(10, 2) DEFAULT NULL COMMENT '卖家挂牌价',
    item_condition VARCHAR(16)    DEFAULT NULL COMMENT '成色：全新/99新/95新/9成新/8成新/7成及以下',
    campus         VARCHAR(32)    DEFAULT NULL COMMENT '所在校区',
    seller_name    VARCHAR(32)    DEFAULT NULL COMMENT '卖家昵称',
    publish_time   DATETIME       DEFAULT NULL COMMENT '发布时间',
    status         VARCHAR(16)    DEFAULT NULL COMMENT '状态：ON_SALE/SOLD/OFF_SHELF',
    view_count     INT            DEFAULT 0 COMMENT '浏览量',
    favorite_count INT            DEFAULT 0 COMMENT '收藏量',
    description    VARCHAR(255)   DEFAULT NULL COMMENT '商品描述',
    PRIMARY KEY (id),
    KEY idx_goods_category (category),
    KEY idx_goods_campus (campus),
    KEY idx_goods_publish (publish_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='二手商品表';

-- ---------------------------------------------------------------------
-- 2. 成交记录表
-- ---------------------------------------------------------------------
CREATE TABLE t_trade
(
    id           BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    goods_id     BIGINT NOT NULL COMMENT '关联商品 ID',
    buyer_name   VARCHAR(32)    DEFAULT NULL COMMENT '买家昵称',
    deal_price   DECIMAL(10, 2) DEFAULT NULL COMMENT '实际成交价',
    deal_time    DATETIME       DEFAULT NULL COMMENT '成交时间',
    trade_method VARCHAR(16)    DEFAULT NULL COMMENT '交易方式：面交/自提/快递',
    campus       VARCHAR(32)    DEFAULT NULL COMMENT '交易校区',
    location     VARCHAR(64)    DEFAULT NULL COMMENT '面交地点',
    rating       INT            DEFAULT NULL COMMENT '买家评价 1-5 星',
    deal_days    INT            DEFAULT NULL COMMENT '成交周期（天）',
    PRIMARY KEY (id),
    KEY idx_trade_time (deal_time),
    KEY idx_trade_goods (goods_id),
    CONSTRAINT fk_trade_goods FOREIGN KEY (goods_id) REFERENCES t_goods (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='成交记录表';

-- ---------------------------------------------------------------------
-- 3. 常用分析 SQL 示例（可直接在 MySQL 客户端执行，与系统接口口径一致）
-- ---------------------------------------------------------------------

-- 3.1 核心指标
-- SELECT COUNT(*) AS goods_total,
--        SUM(status = 'SOLD') AS sold_count,
--        ROUND(SUM(t.deal_price), 2) AS gmv,
--        ROUND(AVG(t.deal_price), 2) AS avg_deal_price
-- FROM t_goods g LEFT JOIN t_trade t ON t.goods_id = g.id;

-- 3.2 品类维度：成交量、成交额、均价、折扣率
-- SELECT g.category,
--        COUNT(t.id) AS trade_count,
--        ROUND(SUM(t.deal_price), 2) AS gmv,
--        ROUND(AVG(t.deal_price), 2) AS avg_price,
--        ROUND(SUM(t.deal_price) / SUM(g.original_price), 4) AS discount
-- FROM t_trade t JOIN t_goods g ON g.id = t.goods_id
-- GROUP BY g.category ORDER BY trade_count DESC;

-- 3.3 月度成交趋势
-- SELECT DATE_FORMAT(t.deal_time, '%Y-%m') AS month,
--        COUNT(*) AS trade_count, ROUND(SUM(t.deal_price), 2) AS gmv
-- FROM t_trade t GROUP BY month ORDER BY month;

-- 3.4 星期 × 小时成交热力
-- SELECT DAYOFWEEK(t.deal_time) AS weekday, HOUR(t.deal_time) AS hour, COUNT(*) AS cnt
-- FROM t_trade t GROUP BY weekday, hour;

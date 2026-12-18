# 校园二手交易数据分析与可视化系统

> 一个开箱即用的校园二手交易数据分析平台：**Spring Boot 3.3 + Spring Data JPA + ECharts 5.5**
> 内置 2400 条模拟商品与约 1480 条成交记录，启动即可看到完整分析大屏。

![总览](docs/preview-overview.png)

---

## 一、项目简介

本项目面向高校校园二手交易场景（教材、数码、生活用品、代步工具等），完成从「数据采集 → 数据存储 → 统计分析 → 可视化呈现」的完整链路：

- **后端**：Spring Boot 3.3.5，分层结构（Controller / Service / Repository / Entity），统一返回结构与全局异常处理；
- **数据库**：默认 **H2 文件数据库**（零安装、零配置，数据持久化在 `data/` 目录），可一键切换 **MySQL 8**；
- **前端**：原生 HTML + CSS + JavaScript，ECharts 5.5 本地引入（**不依赖 CDN，断网也能演示**），浅色商务风界面（Ant Design 蓝主色 + 白底卡片 + 顶部固定导航），适合投屏与打印；
- **数据**：首次启动自动生成 2400 条商品 / 1458 条成交记录，生成规则贴近真实校园交易规律（开学季高峰、午晚活跃、成色折价等）。

---

## 二、快速开始

### 环境要求

| 项目 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21（本机已验证 21.0.10） | 必须，Spring Boot 3.x 要求 17+ |
| Maven | 3.9.x | 已内置 `mvnw` 包装器，无需单独安装 |
| 数据库 | 无需安装 | 默认使用 H2 内嵌库 |
| 浏览器 | Chrome / Edge | 用于访问大屏 |

### 方式一：IDEA 运行（推荐）

1. `File → Open`，选择目录 `E:\实训\campus-secondhand-analytics`；
2. 等待右下角 Maven 依赖下载完成（已配置阿里云镜像，首次约 1~3 分钟）；
3. 打开 `src/main/java/com/campus/secondhand/SecondhandApplication.java`，点击绿色三角运行；
4. 控制台出现 `启动成功` 后，浏览器访问 <http://localhost:8080>。

### 方式二：双击启动

直接双击项目根目录的 **`start.bat`**（会自动检查 jar，没有则先打包）。

### 方式三：命令行

```bash
cd E:\实训\campus-secondhand-analytics

# 开发模式运行
mvnw.cmd spring-boot:run

# 或打包后运行
mvnw.cmd -DskipTests package
java -jar target\campus-secondhand-analytics.jar
```

> 常用地址：可视化大屏 <http://localhost:8080>
> H2 数据库控制台 <http://localhost:8080/h2-console>（JDBC URL：`jdbc:h2:file:./data/secondhand`，用户名 `sa`，密码留空）

---

## 三、功能模块

| 模块 | 分析内容 | 使用图表 |
| --- | --- | --- |
| **数据总览** | 6 项核心指标（挂牌量、成交量、GMV、转化率、折扣率、成交周期）、18 个月成交趋势、品类占比、校区排行、交易方式、成交周期分布、**自动洞察结论** | 柱线组合图、玫瑰图、环形图、条形图 |
| **品类分析** | 品类成交额与成交量双轴对比、挂牌 vs 成交的供需关系、品类 × 成色结构、品类平均折扣率 | 双轴柱线图、堆叠柱状图、条形图 |
| **价格分析** | 成交价区间分布、各品类价格箱线图、折扣率分布、挂牌价与成交价散点关系 | 箱线图（对数轴）、散点图、直方图 |
| **时间分析** | 星期 × 小时成交热力图、24 小时成交曲线、月度成交量趋势 | 热力图、面积图、柱状图 |
| **校区分布** | 校区成交额排行、校区 × 品类偏好热力、面交地点 TOP10、买家评价分布 | 热力图、条形图 |
| **商品明细** | 关键词（标题/卖家）、品类、校区、状态多条件检索 + 分页浏览 | 数据表格 |
| **数据管理** | 模拟数据重新生成（50~50000 条）、CSV 批量导入、模板下载、数据导出、一键清空 | 表单 + 操作日志 |

### 自动洞察

总览页底部会根据当前数据实时生成 6 条业务结论，例如：

- 图书教材是成交量最高的品类（287 单，占 19.7%），客单价仅 ¥30.07，属于高频低价品类；
- 数码电子贡献了 57.8% 的成交额，客单价 ¥1040.19，是 GMV 核心来源；
- 成交峰值出现在 9 月（152 单），开学季与毕业季周期特征明显；
- 平均成交周期 9.3 天，64% 的订单在 7 天内成交；
- 面交占全部订单 68%，校园场景仍以「见面验货」为主。

---

## 四、项目结构

```
campus-secondhand-analytics
├── pom.xml                          Maven 依赖与构建配置
├── mvnw / mvnw.cmd                  Maven Wrapper（免安装 Maven）
├── start.bat                        双击启动脚本
├── sql/mysql-schema.sql             MySQL 建库建表脚本 + 分析 SQL 示例
├── data/                            H2 数据文件（首次启动自动生成）
└── src/main
    ├── java/com/campus/secondhand
    │   ├── SecondhandApplication.java   启动类
    │   ├── common/                      统一响应、全局异常处理
    │   ├── config/DataInitializer.java  启动时自动灌入模拟数据
    │   ├── entity/                      Goods（商品）、TradeRecord（成交）
    │   ├── repository/                  JPA 仓储（JPQL 聚合查询）
    │   ├── dto/                         接口返回对象（record）
    │   ├── service/
    │   │   ├── AnalyticsService.java    统计核心：KPI、品类、价格、时间、校区
    │   │   ├── DataGenService.java      模拟数据生成器（含业务分布规则）
    │   │   └── GoodsService.java        商品检索、CSV 导入导出
    │   └── controller/                  4 个 REST 控制器
    └── resources
        ├── application.yml              H2 默认配置
        ├── application-mysql.yml        MySQL 配置
        └── static/                      前端大屏
            ├── index.html
            ├── css/app.css
            ├── js/app.js
            └── lib/echarts.min.js       本地 ECharts（离线可用）
```

---

## 五、接口清单

统一返回结构：`{ "code": 200, "message": "success", "data": ... }`

### 统计分析 `/api/analytics`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/overview` | 总览页聚合数据（KPI + 趋势 + 品类 + 校区 + 交易方式 + 成交周期） |
| GET | `/kpi` | 核心指标 |
| GET | `/category` | 品类成交量、成交额、均价、折扣率、占比 |
| GET | `/category/supply-demand` | 品类挂牌量与成交量对比、成交率 |
| GET | `/category/condition` | 品类 × 成色矩阵（堆叠柱状图） |
| GET | `/price/distribution` | 成交价区间分布 |
| GET | `/price/box` | 各品类成交价箱线数据（min/Q1/中位数/Q3/max） |
| GET | `/price/discount` | 折扣率区间分布 |
| GET | `/price/scatter?limit=300` | 挂牌价 vs 成交价散点抽样 |
| GET | `/time/monthly` | 近 18 个月成交趋势 |
| GET | `/time/heatmap` | 星期 × 小时成交热力（7×24 完整网格） |
| GET | `/time/hour` | 24 小时成交分布 |
| GET | `/time/deal-days` | 成交周期分布 |
| GET | `/campus` | 校区成交额、成交量、均价 |
| GET | `/campus/heatmap` | 校区 × 品类成交矩阵 |
| GET | `/method` | 交易方式构成 |
| GET | `/location?limit=10` | 面交地点排行 |
| GET | `/rating` | 买家评价星级分布 |

### 商品与数据 `/api/goods`、`/api/data`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/goods?keyword=&category=&campus=&status=&page=1&size=10` | 商品分页检索 |
| POST | `/api/goods` | 新增商品（JSON） |
| DELETE | `/api/goods/{id}` | 删除商品 |
| GET | `/api/meta` | 品类、校区、成色、状态等下拉选项 |
| POST | `/api/data/generate?count=2400` | 重新生成模拟数据（会清空现有数据） |
| POST | `/api/data/reset` | 清空全部数据 |
| POST | `/api/data/import` | CSV 导入（multipart，字段 `file`） |
| GET | `/api/data/template` | 下载 CSV 导入模板 |
| GET | `/api/data/export` | 导出全部商品 CSV（带 BOM，Excel 不乱码） |

---

## 六、数据模型

### t_goods（二手商品）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| title | VARCHAR(120) | 商品标题 |
| category | VARCHAR(32) | 品类（8 类） |
| original_price | DECIMAL(10,2) | 商品原价 |
| price | DECIMAL(10,2) | 卖家挂牌价 |
| item_condition | VARCHAR(16) | 成色（`condition` 是 MySQL 保留字，故改名） |
| campus | VARCHAR(32) | 校区 |
| seller_name | VARCHAR(32) | 卖家昵称 |
| publish_time | DATETIME | 发布时间 |
| status | VARCHAR(16) | `ON_SALE` / `SOLD` / `OFF_SHELF` |
| view_count / favorite_count | INT | 浏览量 / 收藏量 |

### t_trade（成交记录）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| goods_id | BIGINT | 关联商品（外键） |
| buyer_name | VARCHAR(32) | 买家昵称 |
| deal_price | DECIMAL(10,2) | 实际成交价 |
| deal_time | DATETIME | 成交时间 |
| trade_method | VARCHAR(16) | 面交 / 自提 / 快递 |
| campus / location | VARCHAR | 交易校区 / 面交地点 |
| rating | INT | 买家评价 1~5 星 |
| deal_days | INT | 成交周期（发布到成交的天数） |

---

## 七、切换到 MySQL（可选）

项目默认使用 H2，答辩若要求 MySQL，按以下三步切换：

1. 执行建库脚本：

   ```bash
   mysql -u root -p < sql/mysql-schema.sql
   ```

2. 修改 `src/main/resources/application-mysql.yml` 中的 `username` / `password`；

3. 以 mysql 配置文件启动：

   ```bash
   java -jar target\campus-secondhand-analytics.jar --spring.profiles.active=mysql
   ```

   或在 IDEA 的 `Run/Debug Configurations → Active profiles` 中填写 `mysql`。

> 切换后首次启动会自动生成模拟数据（`app.data.auto-generate=true`）。

---

## 八、模拟数据的业务规则（统计口径说明）

为了让分析结果具备真实业务特征，生成器刻意设计了以下分布：

| 维度 | 规则 |
| --- | --- |
| 时间 | 覆盖最近 18 个月；3 月、6 月（毕业季）、9-10 月（开学季）为高峰，寒暑假回落 |
| 时段 | 12-13 点（午休）与 18-22 点（晚间）成交最密集，凌晨最低 |
| 价格 | 挂牌价 = 原价 × 成色系数（0.86 → 0.34）× 随机浮动；成交价 = 挂牌价 × 议价系数 |
| 品类 | 图书教材成交量最大但客单价最低；数码电子客单价最高、GMV 占比最大 |
| 状态 | 62% 已成交、33% 在售、5% 已下架 |
| 交易方式 | 面交 68%、自提 22%、快递 10% |
| 评价 | 5 星 48%、4 星 30%，整体口碑偏正面 |

---

## 九、常见问题

**1. 8080 端口被占用**

```bash
java -jar target\campus-secondhand-analytics.jar --server.port=8081
```

**2. 想恢复初始数据**

删除项目根目录下的 `data/` 文件夹后重启，或在大屏「数据管理」页点击「重新生成数据」。

**3. 首次启动很慢**

Maven 需要下载依赖，已配置阿里云镜像（`C:\Users\Lenovo\.m2\settings.xml`），通常 1~3 分钟。

**4. 控制台中文乱码**

IDEA 中设置 `Help → Edit Custom VM Options` 添加 `-Dfile.encoding=UTF-8`；或直接看浏览器页面，不影响功能。

**5. 想改数据规模**

`application.yml` 中 `app.data.init-goods`（默认 2400），或在「数据管理」页直接输入数量重新生成。

---

## 十、Git 仓库与源码托管

本项目已初始化本地 Git 仓库，提交历史按四周实训阶段组织，共 20 次提交，提交信息采用 `type: 描述` 规范（`feat` / `fix` / `style` / `docs` / `chore`）。

**远程仓库地址**：https://gitee.com/你的账号/campus-secondhand-analytics（占位，推送后替换为真实地址）

**推送步骤**：

1. 在 Gitee 或 GitHub 创建一个**空仓库**（不要勾选 README、.gitignore、许可证初始化）；
2. 双击项目根目录的 `push-to-remote.bat`，粘贴仓库地址后回车，脚本会自动配置 `origin` 并推送全部提交；
3. 推送成功后把仓库地址回填到本文件及任务书、实训报告。

详细图文步骤、Token 说明与手动推送命令见 `docs/仓库推送操作说明.md`。

**本地常用命令**：

```bash
git log --oneline --reverse          # 查看完整提交历史
git status                           # 查看工作区状态
git remote -v                        # 查看远程仓库
git push -u origin master            # 推送到远程
```

源码压缩包：`campus-secondhand-analytics-源码.zip`（含全部已跟踪文件，便于离线提交）。

---

## 十一、可扩展方向

- 接入真实交易数据（爬虫 / 开放接口 / 校园平台导出 CSV）；
- 增加用户行为分析（浏览-收藏-成交漏斗、商品生命周期）；
- 引入定时任务做日/周报，输出 Excel 或邮件推送；
- 增加价格预测模型（同品类历史成交价回归），给出「建议挂牌价」；
- 权限体系（管理员 / 卖家）与商品审核流程；
- 大屏适配投屏（1920×1080 免滚动布局）。

---

**技术栈**：Spring Boot 3.3.5 · Spring Data JPA · Hibernate 6.5 · H2 2.2 / MySQL 8 · ECharts 5.5.1 · Java 21

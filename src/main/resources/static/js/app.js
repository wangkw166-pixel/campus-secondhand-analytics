/* =========================================================================
 * 校园二手交易数据分析与可视化系统 —— 前端逻辑
 * 说明：所有图表数据均来自后端 /api/analytics/** 接口，ECharts 本地引入（无 CDN 依赖）
 * ========================================================================= */

const API = '/api';

/* ---------------------------- 主题与通用配置 ---------------------------- */
const C = {
    text: '#334155',
    muted: '#64748b',
    axis: 'rgba(100,116,139,.28)',
    split: '#eef2f8',
    panel: '#ffffff',
    label: '#475569'
};
const PALETTE = ['#1677ff', '#7c3aed', '#10b981', '#f59e0b', '#ec4899',
    '#06b6d4', '#f97316', '#6366f1', '#14b8a6', '#a855f7'];

const charts = {};
const state = {
    view: 'overview',
    loaded: {},
    meta: null,
    goods: { page: 1, size: 10, total: 0, pages: 0 }
};

const el = (id) => document.getElementById(id);

function chart(id) {
    if (!charts[id]) {
        charts[id] = echarts.init(el(id), null, { renderer: 'canvas' });
    }
    return charts[id];
}

function draw(id, option) {
    const instance = chart(id);
    instance.setOption(option, true);
    return instance;
}

function tip(extra) {
    return Object.assign({
        backgroundColor: 'rgba(255,255,255,.98)',
        borderColor: '#e2e8f0',
        borderWidth: 1,
        padding: [9, 13],
        textStyle: { color: '#1f2937', fontSize: 12 },
        extraCssText: 'border-radius:9px;box-shadow:0 8px 24px -6px rgba(16,24,40,.18);'
    }, extra || {});
}

function catAxis(data, extra) {
    return Object.assign({
        type: 'category',
        data: data,
        axisLine: { lineStyle: { color: C.axis } },
        axisTick: { show: false },
        axisLabel: { color: C.muted, fontSize: 11 }
    }, extra || {});
}

function valAxis(extra) {
    return Object.assign({
        type: 'value',
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: C.muted, fontSize: 11 },
        splitLine: { lineStyle: { color: C.split, type: 'dashed' } }
    }, extra || {});
}

function grad(c1, c2, vertical) {
    return new echarts.graphic.LinearGradient(
        0, 0, vertical === false ? 1 : 0, vertical === false ? 0 : 1,
        [{ offset: 0, color: c1 }, { offset: 1, color: c2 }]);
}

const legendStyle = {
    textStyle: { color: C.muted, fontSize: 11 },
    itemWidth: 10,
    itemHeight: 10,
    icon: 'roundRect'
};

/* ---------------------------- 格式化工具 ---------------------------- */
function fmtNum(v) {
    const n = Number(v || 0);
    if (n >= 100000000) return (n / 100000000).toFixed(2) + ' 亿';
    if (n >= 10000) return (n / 10000).toFixed(n >= 100000 ? 1 : 2) + ' 万';
    return n.toLocaleString('zh-CN');
}

function fmtMoney(v) {
    return '¥' + fmtNum(v);
}

function pct(v, digits) {
    return Number(v || 0).toFixed(digits === undefined ? 1 : digits) + '%';
}

async function get(path) {
    const res = await fetch(API + path);
    const json = await res.json();
    if (json.code !== 200) throw new Error(json.message || '请求失败');
    return json.data;
}

async function post(path) {
    const res = await fetch(API + path, { method: 'POST' });
    const json = await res.json();
    if (json.code !== 200) throw new Error(json.message || '操作失败');
    return json.data;
}

function toast(msg, isError) {
    const t = el('toast');
    t.textContent = msg;
    t.className = 'toast show' + (isError ? ' error' : '');
    clearTimeout(t._timer);
    t._timer = setTimeout(() => { t.className = 'toast'; }, 2600);
}

/* ---------------------------- 视图切换 ---------------------------- */
const VIEW_META = {
    overview: { title: '数据总览', desc: '校园二手交易核心指标与整体趋势', render: renderOverview },
    category: { title: '品类分析', desc: '各品类成交规模、供需关系与成色结构', render: renderCategory },
    price: { title: '价格分析', desc: '成交价分布、品类价格区间与折扣规律', render: renderPrice },
    time: { title: '时间分析', desc: '成交的时段规律与季节周期', render: renderTime },
    campus: { title: '校区分布', desc: '校区交易规模、品类偏好与热门交易点位', render: renderCampus },
    detail: { title: '商品明细', desc: '商品挂牌数据检索与分页浏览', render: renderDetail },
    data: { title: '数据管理', desc: '模拟数据生成、CSV 导入导出与数据重置', render: renderData }
};

document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.addEventListener('click', () => switchView(btn.dataset.view));
});

function switchView(view) {
    if (!VIEW_META[view]) view = 'overview';
    state.view = view;
    if (location.hash !== '#' + view) {
        history.replaceState(null, '', '#' + view);
    }
    document.querySelectorAll('.nav-item').forEach((b) => {
        b.classList.toggle('active', b.dataset.view === view);
    });
    document.querySelectorAll('.view').forEach((v) => {
        v.classList.toggle('active', v.id === 'view-' + view);
    });
    const meta = VIEW_META[view];
    el('viewTitle').textContent = meta.title;
    el('viewDesc').textContent = meta.desc;
    meta.render().catch((e) => {
        console.error(e);
        toast('加载失败：' + e.message, true);
    });
}

window.addEventListener('resize', () => {
    Object.values(charts).forEach((c) => {
        if (c.getDom().offsetParent !== null) c.resize();
    });
});

/* =========================================================================
 * 1. 数据总览
 * ========================================================================= */
async function renderOverview() {
    const d = await get('/analytics/overview');
    renderKpi(d.kpi);
    renderTrend(d.monthly);
    renderCategoryPie(d.category);
    renderCampusRank(d.campus);
    renderMethodDonut(d.method);
    renderDealDays(d.dealDays, 'chartDealDays');
    renderInsights(d);
}

/* 自动洞察：把图表里的关键事实翻译成一句话结论 */
function renderInsights(d) {
    const k = d.kpi;
    if (!k.tradeCount) {
        el('insightGrid').innerHTML = '<div class="insight-item"><span class="idx">!</span><div>当前没有成交数据，请到「数据管理」生成模拟数据或导入 CSV。</div></div>';
        return;
    }
    const byCount = [...d.category].sort((a, b) => b.count - a.count);
    const byGmv = [...d.category].sort((a, b) => b.gmv - a.gmv);
    const topCount = byCount[0];
    const topGmv = byGmv[0];
    const gmvShare = k.gmv ? (topGmv.gmv / k.gmv * 100).toFixed(1) : '0';
    const peak = [...d.monthly].sort((a, b) => b.count - a.count)[0];
    const fast = d.dealDays.slice(0, 2).reduce((s, x) => s + x.value, 0);
    const fastRate = Math.round(fast / k.tradeCount * 100);
    const face = d.method.find((m) => m.name === '面交');
    const faceRate = face ? Math.round(face.count / k.tradeCount * 100) : 0;
    const topCampus = [...d.campus].sort((a, b) => b.count - a.count)[0];

    const items = [
        `<b>${topCount.name}</b> 是成交量最高的品类，共 ${topCount.count} 单（占 ${pct(topCount.share)}），
         但客单价仅 ${fmtMoney(topCount.avgPrice)}，属于典型的高频低价品类。`,
        `<b>${topGmv.name}</b> 贡献了 <b>${gmvShare}%</b> 的成交额，客单价 ${fmtMoney(topGmv.avgPrice)}，
         是平台 GMV 的核心来源，适合作为运营重点。`,
        `成交峰值出现在 <b>${peak.label}</b>（${peak.count} 单），开学季与毕业季的周期性波动明显，
         建议在 3 月、6 月、9-10 月提前做流量与活动准备。`,
        `平均成交周期 <b>${Number(k.avgDealDays).toFixed(1)} 天</b>，其中 ${fastRate}% 的订单在 7 天内成交，
         说明定价合理的商品流转速度很快。`,
        `<b>${topCampus.name}</b> 交易最活跃（${topCampus.count} 单），面交占全部订单的 ${faceRate}%，
         校园场景仍以「见面验货」为主，自提与快递为补充。`,
        `整体平均折扣 <b>${(k.avgDiscount * 10).toFixed(2)} 折</b>，成色越好折扣越高，
         卖家可参考同品类折扣区间定价以缩短成交周期。`
    ];
    el('insightGrid').innerHTML = items
        .map((t, i) => `<div class="insight-item"><span class="idx">${i + 1}</span><div>${t}</div></div>`)
        .join('');
}

function renderKpi(k) {
    const cards = [
        {
            label: '商品挂牌总量', value: fmtNum(k.goodsTotal), unit: '件',
            foot: '在售 ' + fmtNum(k.onSaleCount) + ' 件', color: '#1677ff'
        },
        {
            label: '成交订单', value: fmtNum(k.tradeCount), unit: '单',
            foot: '已售商品 ' + fmtNum(k.soldCount) + ' 件', color: '#7c3aed'
        },
        {
            label: '成交总额 GMV', value: fmtMoney(k.gmv), unit: '',
            foot: '平均单价 ' + fmtMoney(k.avgDealPrice), color: '#10b981'
        },
        {
            label: '成交转化率', value: pct(k.sellThroughRate), unit: '',
            foot: '已售 / 挂牌总量', color: '#f59e0b'
        },
        {
            label: '平均折扣率', value: (k.avgDiscount * 10).toFixed(2), unit: '折',
            foot: '成交价相对原价', color: '#ec4899'
        },
        {
            label: '平均成交周期', value: Number(k.avgDealDays).toFixed(1), unit: '天',
            foot: '覆盖 ' + k.categoryCount + ' 个品类', color: '#06b6d4'
        }
    ];
    el('kpiRow').innerHTML = cards.map((c) => `
        <div class="kpi" style="--accent:${c.color}">
            <div class="k-label"><span>${c.label}</span><em>LIVE</em></div>
            <div class="k-value">${c.value}${c.unit ? '<small>' + c.unit + '</small>' : ''}</div>
            <div class="k-foot">${c.foot}</div>
        </div>`).join('');
}

function renderTrend(monthly) {
    const labels = monthly.map((m) => m.label.slice(2));
    draw('chartTrend', {
        tooltip: tip({
            trigger: 'axis',
            axisPointer: { type: 'line', lineStyle: { color: 'rgba(22,119,255,.35)' } },
            formatter: (ps) => {
                const idx = ps[0].dataIndex;
                const m = monthly[idx];
                return `<b>${m.label}</b><br/>成交量：${m.count} 单<br/>成交额：${fmtMoney(m.gmv)}<br/>平均单价：${fmtMoney(m.avgPrice)}`;
            }
        }),
        legend: Object.assign({ data: ['成交量', '成交额'], top: 0, left: 'center' }, legendStyle),
        grid: { left: 46, right: 58, top: 46, bottom: 26 },
        xAxis: catAxis(labels, { boundaryGap: true, axisLabel: { color: C.muted, fontSize: 10.5, interval: 1 } }),
        yAxis: [
            valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 } }),
            valAxis({
                name: '元', nameTextStyle: { color: C.muted, fontSize: 10 },
                splitLine: { show: false },
                axisLabel: { color: C.muted, fontSize: 10, formatter: (v) => (v >= 10000 ? v / 10000 + '万' : v) }
            })
        ],
        series: [
            {
                name: '成交量', type: 'bar', barWidth: '46%',
                data: monthly.map((m) => m.count),
                itemStyle: { borderRadius: [4, 4, 0, 0], color: grad('#5aa9ff', '#dbeafe') }
            },
            {
                name: '成交额', type: 'line', yAxisIndex: 1, smooth: true,
                symbol: 'circle', symbolSize: 5,
                data: monthly.map((m) => m.gmv),
                lineStyle: { width: 2.4, color: '#7c3aed' },
                itemStyle: { color: '#7c3aed' },
                areaStyle: { color: grad('rgba(124,58,237,.20)', 'rgba(124,58,237,0)') }
            }
        ]
    });
}

function renderCategoryPie(category) {
    draw('chartCategoryPie', {
        color: PALETTE,
        tooltip: tip({
            trigger: 'item',
            formatter: (p) => `${p.marker} ${p.name}<br/>成交 ${p.value} 单（${p.percent}%）`
        }),
        legend: Object.assign({
            orient: 'vertical', right: 4, top: 'center', itemGap: 9,
            textStyle: { color: C.muted, fontSize: 11 }
        }, { icon: 'circle', itemWidth: 8, itemHeight: 8 }),
        series: [{
            type: 'pie',
            radius: ['42%', '68%'],
            center: ['33%', '52%'],
            roseType: 'radius',
            itemStyle: { borderColor: '#ffffff', borderWidth: 2, borderRadius: 4 },
            label: { show: false },
            labelLine: { show: false },
            data: category.map((c) => ({ name: c.name, value: c.count }))
        }]
    });
}

function renderCampusRank(campus) {
    const list = [...campus].sort((a, b) => a.count - b.count);
    draw('chartCampusBar', {
        tooltip: tip({
            trigger: 'axis',
            axisPointer: { type: 'shadow' },
            formatter: (ps) => `${ps[0].name}<br/>成交 ${ps[0].value} 单<br/>成交额 ${fmtMoney(list[ps[0].dataIndex].gmv)}`
        }),
        grid: { left: 62, right: 34, top: 12, bottom: 18 },
        xAxis: valAxis({ axisLabel: { show: false }, splitLine: { show: false } }),
        yAxis: catAxis(list.map((c) => c.name), { axisLine: { show: false } }),
        series: [{
            type: 'bar', barWidth: 13,
            data: list.map((c) => c.count),
            label: { show: true, position: 'right', color: C.label, fontSize: 11 },
            itemStyle: { borderRadius: [0, 7, 7, 0], color: grad('#cfe3ff', '#1677ff', false) }
        }]
    });
}

function renderMethodDonut(method) {
    const total = method.reduce((s, m) => s + m.count, 0);
    draw('chartMethod', {
        color: ['#1677ff', '#7c3aed', '#10b981'],
        tooltip: tip({ trigger: 'item', formatter: (p) => `${p.marker} ${p.name}<br/>${p.value} 单（${p.percent}%）` }),
        legend: Object.assign({ bottom: 2, left: 'center' }, legendStyle),
        graphic: [{
            type: 'text', left: 'center', top: '38%',
            style: { text: total + '', fill: '#0f172a', fontSize: 24, fontWeight: 700, textAlign: 'center' }
        }, {
            type: 'text', left: 'center', top: '54%',
            style: { text: '成交订单', fill: C.muted, fontSize: 11, textAlign: 'center' }
        }],
        series: [{
            type: 'pie', radius: ['54%', '74%'], center: ['50%', '44%'],
            itemStyle: { borderColor: '#ffffff', borderWidth: 3 },
            label: { show: false },
            data: method.map((m) => ({ name: m.name, value: m.count }))
        }]
    });
}

function renderDealDays(data, chartId) {
    draw(chartId, {
        tooltip: tip({ trigger: 'axis', axisPointer: { type: 'shadow' } }),
        grid: { left: 42, right: 16, top: 22, bottom: 24 },
        xAxis: catAxis(data.map((d) => d.name)),
        yAxis: valAxis(),
        series: [{
            type: 'bar', barWidth: '44%',
            data: data.map((d, i) => ({
                value: d.value,
                itemStyle: { borderRadius: [5, 5, 0, 0], color: grad(PALETTE[i % PALETTE.length], '#ffffff') }
            })),
            label: { show: true, position: 'top', color: C.muted, fontSize: 10 }
        }]
    });
}

/* =========================================================================
 * 2. 品类分析
 * ========================================================================= */
async function renderCategory() {
    const [list, supply, condition] = await Promise.all([
        get('/analytics/category'),
        get('/analytics/category/supply-demand'),
        get('/analytics/category/condition')
    ]);

    const sorted = [...list].sort((a, b) => b.gmv - a.gmv);
    draw('chartCatAmount', {
        tooltip: tip({
            trigger: 'axis',
            axisPointer: { type: 'shadow' },
            formatter: (ps) => {
                const item = sorted[ps[0].dataIndex];
                return `<b>${item.name}</b><br/>成交额：${fmtMoney(item.gmv)}<br/>成交量：${item.count} 单<br/>` +
                    `均价：${fmtMoney(item.avgPrice)}<br/>占比：${pct(item.share)}`;
            }
        }),
        legend: Object.assign({ data: ['成交额', '成交量'], top: 0, right: 8 }, legendStyle),
        grid: { left: 62, right: 46, top: 40, bottom: 52 },
        xAxis: catAxis(sorted.map((c) => c.name), {
            axisLabel: { color: C.muted, fontSize: 11, interval: 0, rotate: 22 }
        }),
        yAxis: [
            valAxis({ name: '元', nameTextStyle: { color: C.muted, fontSize: 10 }, axisLabel: { color: C.muted, fontSize: 10, formatter: (v) => v >= 10000 ? v / 10000 + '万' : v } }),
            valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 }, splitLine: { show: false } })
        ],
        series: [
            {
                name: '成交额', type: 'bar', barWidth: '42%',
                data: sorted.map((c) => c.gmv),
                itemStyle: { borderRadius: [5, 5, 0, 0], color: grad('#5aa9ff', '#dbeafe') }
            },
            {
                name: '成交量', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6,
                data: sorted.map((c) => c.count),
                lineStyle: { width: 2.2, color: '#f59e0b' },
                itemStyle: { color: '#f59e0b' }
            }
        ]
    });

    // 折扣率（越小表示折价越多）
    const byDiscount = [...list].sort((a, b) => a.avgDiscount - b.avgDiscount);
    draw('chartDiscountByCat', {
        tooltip: tip({
            trigger: 'axis', axisPointer: { type: 'shadow' },
            formatter: (ps) => `${ps[0].name}<br/>平均折扣：${(ps[0].value / 10).toFixed(2)} 折`
        }),
        grid: { left: 66, right: 44, top: 12, bottom: 18 },
        xAxis: valAxis({ min: 20, max: 85, axisLabel: { show: false }, splitLine: { show: false } }),
        yAxis: catAxis(byDiscount.map((c) => c.name), { axisLine: { show: false } }),
        series: [{
            type: 'bar', barWidth: 12,
            data: byDiscount.map((c) => Number((c.avgDiscount * 100).toFixed(1))),
            label: { show: true, position: 'right', color: C.label, fontSize: 10, formatter: (p) => (p.value / 10).toFixed(1) + '折' },
            itemStyle: { borderRadius: [0, 6, 6, 0], color: grad('#ddd6fe', '#7c3aed', false) }
        }]
    });

    // 供需对比
    draw('chartSupplyDemand', {
        tooltip: tip({
            trigger: 'axis', axisPointer: { type: 'shadow' },
            formatter: (ps) => {
                const item = supply[ps[0].dataIndex];
                return `<b>${item.name}</b><br/>挂牌：${item.listing} 件<br/>成交：${item.sold} 单<br/>成交率：${pct(item.dealRate)}<br/>挂牌均价：${fmtMoney(item.avgListingPrice)}`;
            }
        }),
        legend: Object.assign({ data: ['挂牌量', '成交量', '成交率'], top: 0, right: 8 }, legendStyle),
        grid: { left: 48, right: 48, top: 40, bottom: 52 },
        xAxis: catAxis(supply.map((s) => s.name), { axisLabel: { color: C.muted, fontSize: 11, interval: 0, rotate: 22 } }),
        yAxis: [
            valAxis({ name: '件', nameTextStyle: { color: C.muted, fontSize: 10 } }),
            valAxis({ name: '%', max: 100, splitLine: { show: false }, nameTextStyle: { color: C.muted, fontSize: 10 } })
        ],
        series: [
            { name: '挂牌量', type: 'bar', barWidth: '30%', data: supply.map((s) => s.listing), itemStyle: { borderRadius: [4, 4, 0, 0], color: '#93c5fd' } },
            { name: '成交量', type: 'bar', barWidth: '30%', data: supply.map((s) => s.sold), itemStyle: { borderRadius: [4, 4, 0, 0], color: '#6ee7b7' } },
            { name: '成交率', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 6, data: supply.map((s) => s.dealRate), lineStyle: { color: '#f59e0b', width: 2 }, itemStyle: { color: '#f59e0b' } }
        ]
    });

    // 品类 × 成色 堆叠
    draw('chartConditionStack', {
        color: ['#1677ff', '#06b6d4', '#10b981', '#f59e0b', '#f97316', '#ec4899'],
        tooltip: tip({ trigger: 'axis', axisPointer: { type: 'shadow' } }),
        legend: Object.assign({ top: 0, left: 'center', itemGap: 12 }, legendStyle),
        grid: { left: 48, right: 16, top: 42, bottom: 52 },
        xAxis: catAxis(condition.categories, { axisLabel: { color: C.muted, fontSize: 11, interval: 0, rotate: 22 } }),
        yAxis: valAxis({ name: '件', nameTextStyle: { color: C.muted, fontSize: 10 } }),
        series: condition.series.map((s, i) => ({
            name: s.name, type: 'bar', stack: 'total', barWidth: '48%',
            data: s.data,
            itemStyle: { borderColor: '#ffffff', borderWidth: 1, borderRadius: i === condition.series.length - 1 ? [4, 4, 0, 0] : 0 }
        }))
    });
}

/* =========================================================================
 * 3. 价格分析
 * ========================================================================= */
async function renderPrice() {
    const [dist, box, discount, scatter] = await Promise.all([
        get('/analytics/price/distribution'),
        get('/analytics/price/box'),
        get('/analytics/price/discount'),
        get('/analytics/price/scatter?limit=320')
    ]);

    draw('chartPriceDist', {
        tooltip: tip({ trigger: 'axis', axisPointer: { type: 'shadow' } }),
        grid: { left: 46, right: 18, top: 26, bottom: 30 },
        xAxis: catAxis(dist.map((d) => d.name), { axisLabel: { color: C.muted, fontSize: 10.5, interval: 0, rotate: 20 } }),
        yAxis: valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 } }),
        series: [{
            type: 'bar', barWidth: '52%',
            data: dist.map((d, i) => ({
                value: d.value,
                itemStyle: { borderRadius: [5, 5, 0, 0], color: grad(PALETTE[i % PALETTE.length], '#ffffff') }
            })),
            label: { show: true, position: 'top', color: C.muted, fontSize: 10 }
        }]
    });

    draw('chartDiscountDist', {
        tooltip: tip({ trigger: 'axis', axisPointer: { type: 'shadow' } }),
        grid: { left: 42, right: 16, top: 26, bottom: 30 },
        xAxis: catAxis(discount.map((d) => d.name), { axisLabel: { color: C.muted, fontSize: 10.5, interval: 0, rotate: 24 } }),
        yAxis: valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 } }),
        series: [{
            type: 'bar', barWidth: '52%',
            data: discount.map((d) => d.value),
            itemStyle: { borderRadius: [5, 5, 0, 0], color: grad('#34d399', '#d1fae5') },
            label: { show: true, position: 'top', color: C.muted, fontSize: 10 }
        }]
    });

    // 箱线图
    draw('chartPriceBox', {
        tooltip: tip({
            trigger: 'item',
            formatter: (p) => {
                const v = p.data;
                return `<b>${p.name}</b><br/>最大值：${fmtMoney(v[4])}<br/>上四分位：${fmtMoney(v[3])}<br/>中位数：${fmtMoney(v[2])}<br/>下四分位：${fmtMoney(v[1])}<br/>最小值：${fmtMoney(v[0])}`;
            }
        }),
        grid: { left: 62, right: 20, top: 34, bottom: 62 },
        xAxis: catAxis(box.map((b) => b.category), { axisLabel: { color: C.muted, fontSize: 11, interval: 0, rotate: 22 } }),
        yAxis: valAxis({
            type: 'log',
            name: '成交价 / 元（对数刻度）', nameGap: 14, nameTextStyle: { color: C.muted, fontSize: 10 },
            axisLabel: { color: C.muted, fontSize: 10, formatter: (v) => (v >= 1000 ? v / 1000 + 'k' : v) }
        }),
        series: [{
            type: 'boxplot',
            data: box.map((b) => b.values),
            boxWidth: [12, 34],
            itemStyle: { color: 'rgba(22,119,255,.14)', borderColor: '#1677ff', borderWidth: 1.4 },
            emphasis: { itemStyle: { color: 'rgba(22,119,255,.28)', borderColor: '#0958d9' } }
        }]
    });

    // 散点
    const maxVal = Math.max(...scatter.map((p) => Math.max(p[0], p[1])), 100);
    draw('chartScatter', {
        tooltip: tip({
            trigger: 'item',
            formatter: (p) => p.seriesType === 'line' ? '等值线（成交价 = 挂牌价）'
                : `挂牌价：${fmtMoney(p.value[0])}<br/>成交价：${fmtMoney(p.value[1])}`
        }),
        grid: { left: 66, right: 24, top: 24, bottom: 44 },
        xAxis: valAxis({
            name: '挂牌价（元）', nameLocation: 'middle', nameGap: 26,
            nameTextStyle: { color: C.muted, fontSize: 11 },
            axisLabel: { color: C.muted, fontSize: 10, formatter: (v) => (v >= 1000 ? v / 1000 + 'k' : v) }
        }),
        yAxis: valAxis({
            name: '成交价（元）', nameTextStyle: { color: C.muted, fontSize: 11 },
            axisLabel: { color: C.muted, fontSize: 10, formatter: (v) => (v >= 1000 ? v / 1000 + 'k' : v) }
        }),
        series: [
            {
                type: 'scatter', symbolSize: 6,
                data: scatter,
                itemStyle: { color: 'rgba(22,119,255,.45)', borderColor: 'rgba(22,119,255,.85)', borderWidth: 0.5 },
                emphasis: { itemStyle: { color: '#0958d9' } }
            },
            {
                type: 'line', showSymbol: false, silent: true,
                data: [[0, 0], [maxVal, maxVal]],
                lineStyle: { color: 'rgba(244,63,94,.7)', width: 1.2, type: 'dashed' }
            }
        ]
    });
}

/* =========================================================================
 * 4. 时间分析
 * ========================================================================= */
async function renderTime() {
    const [heat, hour, monthly] = await Promise.all([
        get('/analytics/time/heatmap'),
        get('/analytics/time/hour'),
        get('/analytics/time/monthly')
    ]);

    const weekdays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];
    const hours = Array.from({ length: 24 }, (_, i) => String(i).padStart(2, '0'));
    const max = Math.max(...heat.map((c) => c.count), 1);

    draw('chartHeatmap', {
        tooltip: tip({
            formatter: (p) => `${weekdays[p.value[1]]} ${hours[p.value[0]]}:00<br/>成交 ${p.value[2]} 单`
        }),
        grid: { left: 58, right: 26, top: 16, bottom: 68 },
        xAxis: catAxis(hours, { splitArea: { show: true, areaStyle: { color: ['rgba(15,23,42,.012)', 'transparent'] } } }),
        yAxis: catAxis(weekdays, { splitArea: { show: true, areaStyle: { color: ['rgba(15,23,42,.012)', 'transparent'] } } }),
        visualMap: {
            min: 0, max: max, calculable: true, orient: 'horizontal',
            left: 'center', bottom: 4, itemWidth: 12, itemHeight: 110,
            textStyle: { color: C.muted, fontSize: 10 },
            inRange: { color: ['#f4f8ff', '#dbeafe', '#93c5fd', '#3b82f6', '#1d4ed8'] }
        },
        series: [{
            type: 'heatmap',
            data: heat.map((c) => [c.hour, c.weekday - 1, c.count]),
            itemStyle: { borderColor: '#ffffff', borderWidth: 1.4, borderRadius: 2 },
            emphasis: { itemStyle: { borderColor: '#0958d9', borderWidth: 1.4, shadowBlur: 8, shadowColor: 'rgba(22,119,255,.45)' } }
        }]
    });

    draw('chartHour', {
        tooltip: tip({ trigger: 'axis', formatter: (ps) => `${ps[0].name} 成交 ${ps[0].value} 单` }),
        grid: { left: 44, right: 18, top: 24, bottom: 26 },
        xAxis: catAxis(hour.map((h) => h.name), { axisLabel: { color: C.muted, fontSize: 10, interval: 2 } }),
        yAxis: valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 } }),
        series: [{
            type: 'line', smooth: true, showSymbol: false,
            data: hour.map((h) => h.value),
            lineStyle: { width: 2.4, color: '#1677ff' },
            areaStyle: { color: grad('rgba(22,119,255,.26)', 'rgba(22,119,255,0)') },
            markPoint: {
                symbolSize: 42, itemStyle: { color: '#f59e0b' },
                label: { color: '#fff', fontSize: 10 },
                data: [{ type: 'max', name: '峰值' }]
            }
        }]
    });

    draw('chartMonthlyBar', {
        tooltip: tip({
            trigger: 'axis',
            formatter: (ps) => `${ps[0].name}<br/>成交 ${ps[0].value} 单`
        }),
        grid: { left: 44, right: 18, top: 24, bottom: 34 },
        xAxis: catAxis(monthly.map((m) => m.label.slice(2)), { axisLabel: { color: C.muted, fontSize: 10, interval: 1, rotate: 24 } }),
        yAxis: valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 } }),
        series: [{
            type: 'bar', barWidth: '58%',
            data: monthly.map((m) => m.count),
            itemStyle: { borderRadius: [4, 4, 0, 0], color: grad('#a78bfa', '#ede9fe') }
        }]
    });
}

/* =========================================================================
 * 5. 校区分布
 * ========================================================================= */
async function renderCampus() {
    const [campus, heat, location, rating] = await Promise.all([
        get('/analytics/campus'),
        get('/analytics/campus/heatmap'),
        get('/analytics/location?limit=10'),
        get('/analytics/rating')
    ]);

    const sorted = [...campus].sort((a, b) => a.gmv - b.gmv);
    draw('chartCampusGmv', {
        tooltip: tip({
            trigger: 'axis', axisPointer: { type: 'shadow' },
            formatter: (ps) => `${ps[0].name}<br/>成交额：${fmtMoney(ps[0].value)}`
        }),
        grid: { left: 62, right: 40, top: 14, bottom: 20 },
        xAxis: valAxis({ axisLabel: { show: false }, splitLine: { show: false } }),
        yAxis: catAxis(sorted.map((c) => c.name), { axisLine: { show: false } }),
        series: [{
            type: 'bar', barWidth: 16,
            data: sorted.map((c) => c.gmv),
            label: { show: true, position: 'right', color: C.label, fontSize: 10.5, formatter: (p) => fmtMoney(p.value) },
            itemStyle: { borderRadius: [0, 7, 7, 0], color: grad('#a7f3d0', '#10b981', false) }
        }]
    });

    draw('chartCampusHeat', {
        tooltip: tip({
            formatter: (p) => `${heat.campuses[p.value[0]]} · ${heat.categories[p.value[1]]}<br/>成交 ${p.value[2]} 单`
        }),
        grid: { left: 88, right: 22, top: 16, bottom: 82 },
        xAxis: catAxis(heat.campuses, { splitArea: { show: true, areaStyle: { color: ['rgba(15,23,42,.012)', 'transparent'] } } }),
        yAxis: catAxis(heat.categories, { axisLabel: { color: C.muted, fontSize: 10.5 } }),
        visualMap: {
            min: 0, max: heat.max || 1, calculable: true, orient: 'horizontal',
            left: 'center', bottom: 4, itemWidth: 12, itemHeight: 110,
            textStyle: { color: C.muted, fontSize: 10 },
            inRange: { color: ['#f4f9ff', '#e0efff', '#bfe0ff', '#8cc4ff', '#4f9cf7'] }
        },
        series: [{
            type: 'heatmap',
            data: heat.data.map((d) => [d[1], d[0], d[2]]),
            itemStyle: { borderColor: '#ffffff', borderWidth: 1.4, borderRadius: 2 },
            label: { show: true, color: '#1e3a5f', fontSize: 9.5 }
        }]
    });

    const loc = [...location].reverse();
    draw('chartLocation', {
        tooltip: tip({ trigger: 'axis', axisPointer: { type: 'shadow' } }),
        grid: { left: 96, right: 44, top: 12, bottom: 18 },
        xAxis: valAxis({ axisLabel: { show: false }, splitLine: { show: false } }),
        yAxis: catAxis(loc.map((l) => l.name), { axisLine: { show: false }, axisLabel: { color: C.muted, fontSize: 11 } }),
        series: [{
            type: 'bar', barWidth: 12,
            data: loc.map((l) => l.value),
            label: { show: true, position: 'right', color: C.label, fontSize: 10 },
            itemStyle: { borderRadius: [0, 6, 6, 0], color: grad('#dbeafe', '#1677ff', false) }
        }]
    });

    draw('chartRating', {
        tooltip: tip({ trigger: 'axis', axisPointer: { type: 'shadow' } }),
        grid: { left: 44, right: 18, top: 26, bottom: 28 },
        xAxis: catAxis(rating.map((r) => r.name)),
        yAxis: valAxis({ name: '单', nameTextStyle: { color: C.muted, fontSize: 10 } }),
        series: [{
            type: 'bar', barWidth: '46%',
            data: rating.map((r) => r.value),
            itemStyle: { borderRadius: [6, 6, 0, 0], color: grad('#fbbf24', '#fef3c7') },
            label: { show: true, position: 'top', color: C.muted, fontSize: 10 }
        }]
    });
}

/* =========================================================================
 * 6. 商品明细
 * ========================================================================= */
async function renderDetail() {
    if (!state.meta) {
        state.meta = await get('/meta');
        fillSelect('fCategory', state.meta.categories);
        fillSelect('fCampus', state.meta.campuses);
        fillSelect('fStatus', state.meta.statuses.map((s) => s.label), state.meta.statuses.map((s) => s.value));
    }
    await loadGoods(1);
}

function fillSelect(id, labels, values) {
    const select = el(id);
    const first = select.options[0].outerHTML;
    select.innerHTML = first + labels.map((label, i) =>
        `<option value="${values ? values[i] : label}">${label}</option>`).join('');
}

async function loadGoods(page) {
    const params = new URLSearchParams();
    const kw = el('fKeyword').value.trim();
    if (kw) params.set('keyword', kw);
    if (el('fCategory').value) params.set('category', el('fCategory').value);
    if (el('fCampus').value) params.set('campus', el('fCampus').value);
    if (el('fStatus').value) params.set('status', el('fStatus').value);
    params.set('page', page);
    params.set('size', state.goods.size);

    const data = await get('/goods?' + params.toString());
    state.goods.page = data.page;
    state.goods.total = data.total;
    state.goods.pages = data.pages;

    el('goodsBody').innerHTML = data.rows.length === 0
        ? '<tr><td colspan="10" style="text-align:center;padding:40px;color:#94a3b8">暂无匹配数据</td></tr>'
        : data.rows.map((g) => `
            <tr>
                <td>${g.id}</td>
                <td class="title-cell" title="${escapeHtml(g.title)}">${escapeHtml(g.title)}</td>
                <td>${g.category || '-'}</td>
                <td>${g.condition || '-'}</td>
                <td>${g.campus || '-'}</td>
                <td class="num">${g.originalPrice != null ? Number(g.originalPrice).toFixed(2) : '-'}</td>
                <td class="num" style="color:#1677ff">${g.price != null ? Number(g.price).toFixed(2) : '-'}</td>
                <td><span class="tag ${g.status === 'SOLD' ? 'sold' : g.status === 'OFF_SHELF' ? 'off' : 'on-sale'}">${g.statusText}</span></td>
                <td>${(g.publishTime || '').replace('T', ' ').slice(0, 16)}</td>
                <td class="num">${g.viewCount || 0}</td>
            </tr>`).join('');

    el('pageInfo').textContent = `共 ${data.total} 条 · 第 ${data.page} / ${Math.max(1, data.pages)} 页`;
    el('prevPage').disabled = data.page <= 1;
    el('nextPage').disabled = data.page >= data.pages;
}

function escapeHtml(s) {
    return String(s == null ? '' : s)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

el('searchBtn').addEventListener('click', () => loadGoods(1).catch((e) => toast(e.message, true)));
el('resetBtn').addEventListener('click', () => {
    el('fKeyword').value = '';
    el('fCategory').value = '';
    el('fCampus').value = '';
    el('fStatus').value = '';
    loadGoods(1).catch((e) => toast(e.message, true));
});
el('fKeyword').addEventListener('keydown', (e) => {
    if (e.key === 'Enter') loadGoods(1).catch((err) => toast(err.message, true));
});
el('prevPage').addEventListener('click', () => {
    if (state.goods.page > 1) loadGoods(state.goods.page - 1).catch((e) => toast(e.message, true));
});
el('nextPage').addEventListener('click', () => {
    if (state.goods.page < state.goods.pages) loadGoods(state.goods.page + 1).catch((e) => toast(e.message, true));
});

/* =========================================================================
 * 7. 数据管理
 * ========================================================================= */
async function renderData() {
    const kpi = await get('/analytics/kpi');
    log(`当前数据量：商品 ${kpi.goodsTotal} 件，成交 ${kpi.tradeCount} 单，成交总额 ${fmtMoney(kpi.gmv)}`);
}

function log(text) {
    const time = new Date().toLocaleTimeString('zh-CN', { hour12: false });
    el('opLog').textContent = `[${time}] ${text}`;
}

el('genBtn').addEventListener('click', async () => {
    const count = Number(el('genCount').value);
    if (!count || count < 50 || count > 50000) {
        toast('商品数量需在 50 ~ 50000 之间', true);
        return;
    }
    if (!confirm(`将清空现有数据并重新生成 ${count} 条商品记录，是否继续？`)) return;
    el('genBtn').disabled = true;
    log('正在生成模拟数据…');
    try {
        const r = await post(`/data/generate?count=${count}`);
        log(`生成完成：商品 ${r.goods} 件，成交 ${r.trades} 单，耗时 ${r.costMs} ms`);
        toast('数据生成完成');
        refreshAll();
    } catch (e) {
        log('生成失败：' + e.message);
        toast(e.message, true);
    } finally {
        el('genBtn').disabled = false;
    }
});

el('clearBtn').addEventListener('click', async () => {
    if (!confirm('确定要清空全部商品与成交数据吗？此操作不可恢复。')) return;
    try {
        await post('/data/reset');
        log('已清空全部数据，可重新生成或导入 CSV');
        toast('数据已清空');
        refreshAll();
    } catch (e) {
        toast(e.message, true);
    }
});

el('importBtn').addEventListener('click', async () => {
    const file = el('csvFile').files[0];
    if (!file) {
        toast('请先选择 CSV 文件', true);
        return;
    }
    const form = new FormData();
    form.append('file', file);
    log('正在导入 ' + file.name + ' …');
    try {
        const res = await fetch(API + '/data/import', { method: 'POST', body: form });
        const json = await res.json();
        if (json.code !== 200) throw new Error(json.message);
        log(`导入完成：成功 ${json.data.imported} 条，跳过 ${json.data.skipped} 条，共 ${json.data.totalLines} 行`);
        toast('导入完成');
        state.meta = null;
        refreshAll();
    } catch (e) {
        log('导入失败：' + e.message);
        toast(e.message, true);
    }
});

/* =========================================================================
 * 全局刷新
 * ========================================================================= */
function refreshAll() {
    const meta = VIEW_META[state.view];
    meta.render().catch((e) => toast(e.message, true));
    if (state.view !== 'data') renderData().catch(() => {});
}

el('refreshBtn').addEventListener('click', () => {
    refreshAll();
    toast('已刷新当前视图');
});

/* =========================================================================
 * 启动（支持 #overview / #price 等地址直达）
 * ========================================================================= */
window.addEventListener('hashchange', () => {
    const view = location.hash.replace('#', '');
    if (VIEW_META[view] && view !== state.view) switchView(view);
});

switchView(location.hash.replace('#', '') || 'overview');

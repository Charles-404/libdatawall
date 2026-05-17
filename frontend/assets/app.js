const API_BASE = "http://127.0.0.1:8080";
const screenFrame = document.getElementById("screenFrame");
const overviewGrid = document.getElementById("overviewGrid");
const statusList = document.getElementById("statusList");
const refreshButton = document.getElementById("refreshButton");
const modeLabel = document.getElementById("modeLabel");
const lastUpdated = document.getElementById("lastUpdated");
const clockText = document.getElementById("clockText");
const spotlightBookName = document.getElementById("spotlightBookName");
const spotlightBookCount = document.getElementById("spotlightBookCount");
const spotlightRank = document.getElementById("spotlightRank");
const spotlightHeadline = document.getElementById("spotlightHeadline");
const spotlightMetrics = document.getElementById("spotlightMetrics");
const spotlightPagination = document.getElementById("spotlightPagination");
const spotlightPrev = document.getElementById("spotlightPrev");
const spotlightNext = document.getElementById("spotlightNext");
const spotlightCover = document.getElementById("spotlightCover");
const spotlightContent = document.getElementById("spotlightContent");
const spotlightHeadlineTrack = document.getElementById("spotlightHeadlineTrack");
const readerRankList = document.getElementById("readerRankList");
const readerRankSwitch = document.getElementById("readerRankSwitch");
const newBooksList = document.getElementById("newBooksList");

let borrowTrendChart;
let topBooksChart;
let collectionChart;
let collectionLocationChart;
let spotlightBooks = [];
let spotlightIndex = 0;
let spotlightTimerId = null;
let readerRankings = { weekly: [], monthly: [] };
let activeReaderRankPeriod = "weekly";
let readerRankTimerId = null;
let overviewBorrowCards = [];
let overviewBorrowCardIndex = 0;
let overviewBorrowTimerId = null;
const TOP_BOOK_LABEL_VISIBLE_CHARS = 7;

function fitScreen() {
    const scale = Math.min(window.innerWidth / 1920, window.innerHeight / 1080);
    screenFrame.style.transform = `scale(${scale})`;
}

function normalizeDateTimeValue(value) {
    if (Array.isArray(value) && value.length >= 6) {
        const [year, month, day, hour, minute, second] = value;
        return new Date(year, month - 1, day, hour, minute, second);
    }
    return new Date(value);
}

function formatDateTime(value) {
    if (!value) return "--";
    const date = normalizeDateTimeValue(value);
    if (Number.isNaN(date.getTime())) return String(value);
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")} ${String(date.getHours()).padStart(2, "0")}:${String(date.getMinutes()).padStart(2, "0")}:${String(date.getSeconds()).padStart(2, "0")}`;
}

function updateClock() {
    clockText.textContent = formatDateTime(new Date());
}

function showToast(message) {
    const current = document.querySelector(".toast");
    if (current) current.remove();
    const toast = document.createElement("div");
    toast.className = "toast";
    toast.textContent = message;
    screenFrame.appendChild(toast);
    window.setTimeout(() => toast.remove(), 3200);
}

async function request(path) {
    const response = await fetch(`${API_BASE}${path}`);
    if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
    }
    const payload = await response.json();
    if (payload.code !== 0) {
        throw new Error(payload.message || "接口请求失败");
    }
    return payload.data;
}

function renderOverview(cards) {
    overviewGrid.innerHTML = "";

    const todayBorrowCard = cards.find((card) => card.metricCode === "todayBorrowCount");
    const monthlyBorrowCard = cards.find((card) => card.metricCode === "monthlyBorrowCount");
    overviewBorrowCards = [todayBorrowCard, monthlyBorrowCard].filter(Boolean);
    overviewBorrowCardIndex = 0;

    cards.forEach((card) => {
        if (card.metricCode === "monthlyBorrowCount") {
            return;
        }

        if (card.metricCode === "todayBorrowCount" && overviewBorrowCards.length) {
            const item = document.createElement("article");
            item.className = "overview-card overview-card-rotating";
            item.innerHTML = `
                <div class="overview-rotation-head">
                    <div class="overview-rotation-title" id="overviewBorrowTitle"></div>
                    <div class="overview-rotation-dots">
                        ${overviewBorrowCards.map((_, index) => `
                            <span class="overview-rotation-dot${index === 0 ? " active" : ""}" data-overview-dot="${index}"></span>
                        `).join("")}
                    </div>
                </div>
                <div class="overview-rotation-body" id="overviewBorrowBody"></div>
            `;
            overviewGrid.appendChild(item);
            renderOverviewBorrowCard(0);
            restartOverviewBorrowTimer();
            return;
        }

        const item = document.createElement("article");
        item.className = "overview-card";
        item.innerHTML = `
            <div>
                <div class="metric-name">${card.metricName}</div>
            </div>
            <div class="metric-value">${card.value}<span class="metric-unit">${card.unit}</span></div>
        `;
        overviewGrid.appendChild(item);
    });
}

function renderOverviewBorrowCard(index) {
    const container = document.getElementById("overviewBorrowBody");
    const title = document.getElementById("overviewBorrowTitle");
    if (!container || !title || !overviewBorrowCards.length) {
        return;
    }

    overviewBorrowCardIndex = (index + overviewBorrowCards.length) % overviewBorrowCards.length;
    const activeCard = overviewBorrowCards[overviewBorrowCardIndex];

    container.classList.remove("is-animating");
    void container.offsetWidth;
    container.classList.add("is-animating");

    title.innerHTML = `
        <div class="metric-name">${activeCard.metricName}</div>
    `;

    container.innerHTML = `
        <div class="overview-rotation-copy">
            <div class="overview-rotation-value">${activeCard.value}<span class="metric-unit">${activeCard.unit}</span></div>
        </div>
    `;

    overviewGrid.querySelectorAll("[data-overview-dot]").forEach((dot, dotIndex) => {
        dot.classList.toggle("active", dotIndex === overviewBorrowCardIndex);
    });
}

function restartOverviewBorrowTimer() {
    if (overviewBorrowTimerId) {
        window.clearInterval(overviewBorrowTimerId);
        overviewBorrowTimerId = null;
    }

    if (overviewBorrowCards.length <= 1) {
        return;
    }

    overviewBorrowTimerId = window.setInterval(() => {
        renderOverviewBorrowCard(overviewBorrowCardIndex + 1);
    }, 4500);
}

function renderSpotlightPagination(total, activeIndex) {
    spotlightPagination.innerHTML = "";
    for (let index = 0; index < total; index += 1) {
        const dot = document.createElement("span");
        dot.className = `spotlight-dot${index === activeIndex ? " active" : ""}`;
        spotlightPagination.appendChild(dot);
    }
}

function renderSpotlight(topBooks, activeIndex = 0) {
    const featured = topBooks[activeIndex];
    if (!featured) {
        spotlightRank.textContent = "TOP --";
        spotlightBookName.textContent = "暂无热门图书数据";
        spotlightHeadlineTrack.textContent = "暂无热门图书数据";
        spotlightBookCount.textContent = "-- 次借阅";
        spotlightMetrics.innerHTML = "";
        spotlightPagination.innerHTML = "";
        updateSpotlightHeadlineMarquee();
        return;
    }

    spotlightRank.textContent = `TOP ${String(activeIndex + 1).padStart(2, "0")}`;
    spotlightBookName.textContent = featured.name;
    spotlightHeadlineTrack.textContent = featured.name;
    spotlightBookCount.textContent = `${featured.value} 次借阅`;
    renderSpotlightPagination(topBooks.length, activeIndex);

    spotlightMetrics.innerHTML = [
        { label: "作者", value: featured.author || "未知作者" },
        { label: "出版社", value: featured.publisher || "未知出版社" }
    ].map((item) => `
        <article class="spotlight-metric-card spotlight-metric-card-primary">
            <span>${item.label}</span>
            <strong>${item.value}</strong>
        </article>
    `).join("");

    updateSpotlightHeadlineMarquee();
}

function updateSpotlightHeadlineMarquee() {
    if (!spotlightHeadline || !spotlightHeadlineTrack) {
        return;
    }

    spotlightHeadline.classList.remove("is-marquee");
    spotlightHeadline.style.removeProperty("--marquee-distance");
    spotlightHeadline.style.removeProperty("--marquee-duration");

    const overflow = spotlightHeadlineTrack.scrollWidth - spotlightHeadline.clientWidth;
    if (overflow <= 6) {
        return;
    }

    spotlightHeadline.classList.add("is-marquee");
    spotlightHeadline.style.setProperty("--marquee-distance", `${Math.ceil(overflow + 24)}px`);
    spotlightHeadline.style.setProperty("--marquee-duration", `${Math.max(8, Math.round((overflow + 24) / 28))}s`);
}

function triggerSpotlightAnimation() {
    spotlightCover.classList.remove("is-animating");
    spotlightContent.classList.remove("is-animating");
    void spotlightCover.offsetWidth;
    spotlightCover.classList.add("is-animating");
    spotlightContent.classList.add("is-animating");
}

function updateSpotlight(index, animated = true) {
    if (!spotlightBooks.length) {
        renderSpotlight([], 0);
        return;
    }
    spotlightIndex = (index + spotlightBooks.length) % spotlightBooks.length;
    renderSpotlight(spotlightBooks, spotlightIndex);
    if (animated) {
        triggerSpotlightAnimation();
    }
}

function restartSpotlightTimer() {
    if (spotlightTimerId) {
        window.clearInterval(spotlightTimerId);
        spotlightTimerId = null;
    }
    if (spotlightBooks.length <= 1) {
        return;
    }
    spotlightTimerId = window.setInterval(() => {
        updateSpotlight(spotlightIndex + 1, true);
    }, 4000);
}

function startSpotlightRotation(topBooks, overviewCards) {
    spotlightBooks = topBooks.slice(0, 5);
    updateSpotlight(0, false);
    restartSpotlightTimer();
}

function initCharts() {
    borrowTrendChart = echarts.init(document.getElementById("borrowTrendChart"));
    topBooksChart = echarts.init(document.getElementById("topBooksChart"));
    collectionChart = echarts.init(document.getElementById("collectionChart"));
    collectionLocationChart = echarts.init(document.getElementById("collectionLocationChart"));
}

function renderBorrowTrend(borrowData, returnData = []) {
    const labels = borrowData.map((item) => item.name);
    const returnValueMap = new Map(returnData.map((item) => [item.name, item.value]));

    borrowTrendChart.setOption({
        animationDuration: 900,
        grid: { left: 40, right: 20, top: 24, bottom: 28 },
        tooltip: { trigger: "axis" },
        legend: {
            top: 0,
            right: 0,
            textStyle: { color: "#c5d8e8" }
        },
        xAxis: {
            type: "category",
            data: labels,
            axisLine: { lineStyle: { color: "#58738b" } },
            axisLabel: { color: "#c9d8e6" }
        },
        yAxis: {
            type: "value",
            splitLine: { lineStyle: { color: "rgba(255,255,255,0.08)" } },
            axisLabel: { color: "#9bb5ca" }
        },
        series: [
            {
                name: "借阅",
                type: "line",
                data: borrowData.map((item) => item.value),
                smooth: true,
                symbolSize: 8,
                lineStyle: { width: 4, color: "#74d3ff" },
                areaStyle: {
                    color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                        { offset: 0, color: "rgba(116,211,255,0.35)" },
                        { offset: 1, color: "rgba(116,211,255,0.02)" }
                    ])
                },
                itemStyle: { color: "#74d3ff" }
            },
            {
                name: "还书",
                type: "line",
                data: labels.map((label) => returnValueMap.get(label) || 0),
                smooth: true,
                symbolSize: 7,
                lineStyle: { width: 3, color: "#ff9f6e" },
                itemStyle: { color: "#ffd166" }
            }
        ]
    });
}

function renderTopBooks(data) {
    if (!data.length) {
        renderTopBookLabels([]);
        topBooksChart.setOption({
            title: {
                text: "暂无排行数据",
                left: "center",
                top: "middle",
                textStyle: { color: "#9bb5ca", fontSize: 18, fontWeight: 400 }
            },
            series: []
        }, true);
        return;
    }

    const displayData = data.slice(0, 5).reverse();

    topBooksChart.setOption({
        animationDuration: 900,
        grid: { left: 164, right: 24, top: 16, bottom: 18 },
        tooltip: { trigger: "axis", axisPointer: { type: "shadow" } },
        xAxis: {
            type: "value",
            axisLabel: { color: "#9bb5ca" },
            splitLine: { lineStyle: { color: "rgba(255,255,255,0.08)" } }
        },
        yAxis: {
            type: "category",
            data: displayData.map((item) => item.name),
            axisLabel: { show: false },
            axisTick: { show: false },
            axisLine: { show: false }
        },
        series: [{
            type: "bar",
            data: displayData.map((item) => item.value),
            barWidth: 18,
            itemStyle: {
                borderRadius: [0, 10, 10, 0],
                color: new echarts.graphic.LinearGradient(1, 0, 0, 0, [
                    { offset: 0, color: "#ffcb6b" },
                    { offset: 1, color: "#ff915e" }
                ])
            }
        }]
    });
    renderTopBookLabels(displayData);
}

function renderTopBookLabels(data) {
    const container = document.getElementById("topBooksChart");
    if (!container) {
        return;
    }

    let labelLayer = container.querySelector(".top-books-label-layer");
    if (!data.length) {
        labelLayer?.remove();
        return;
    }

    if (!labelLayer) {
        labelLayer = document.createElement("div");
        labelLayer.className = "top-books-label-layer";
        container.appendChild(labelLayer);
    }

    labelLayer.innerHTML = data.map((item, index) => {
        const title = item.name || "未知题名";
        const shouldMarquee = title.length > TOP_BOOK_LABEL_VISIBLE_CHARS;
        const duration = `${Math.max(7, Math.round(title.length * 0.9))}s`;
        return `
            <div class="top-books-label-row" style="--label-index:${index};">
                <div class="top-books-label-viewport${shouldMarquee ? " is-marquee" : ""}" style="--label-duration:${duration};" title="${title}">
                    <span class="top-books-label-track">${title}</span>
                </div>
            </div>
        `;
    }).join("");
}

function formatLegendLabel(name, maxLength = 8) {
    if (!name) return "--";
    return name.length > maxLength ? `${name.slice(0, maxLength)}...` : name;
}

function renderDonutChart(chart, data, options = {}) {
    const {
        colors = [],
        emptyText = "暂无数据",
        centerTitle = "",
        tooltipFormatter
    } = options;

    if (!data.length) {
        chart.setOption({
            title: {
                text: emptyText,
                left: "center",
                top: "middle",
                textStyle: { color: "#9bb5ca", fontSize: 18, fontWeight: 400 }
            },
            series: []
        }, true);
        return;
    }

    const total = data.reduce((sum, item) => sum + (Number(item.value) || 0), 0);
    chart.setOption({
        animationDuration: 900,
        tooltip: {
            trigger: "item",
            formatter(params) {
                if (typeof tooltipFormatter === "function") {
                    return tooltipFormatter(params);
                }
                return `${params.name}<br/>数量：${formatRankNumber(params.value)}`;
            }
        },
        legend: {
            type: "scroll",
            bottom: 0,
            left: "center",
            icon: "roundRect",
            itemWidth: 12,
            itemHeight: 12,
            pageIconColor: "#74d3ff",
            pageIconInactiveColor: "rgba(255,255,255,0.28)",
            pageTextStyle: { color: "#9bb5ca" },
            textStyle: {
                color: "#c5d8e8",
                fontSize: 12
            },
            formatter(name) {
                return formatLegendLabel(name);
            }
        },
        graphic: [
            {
                type: "text",
                left: "center",
                top: "33%",
                style: {
                    text: centerTitle,
                    fill: "#8faec6",
                    fontSize: 12,
                    fontWeight: 500,
                    textAlign: "center"
                }
            },
            {
                type: "text",
                left: "center",
                top: "42%",
                style: {
                    text: formatRankNumber(total),
                    fill: "#f3f7fb",
                    fontSize: 24,
                    fontWeight: 700,
                    textAlign: "center"
                }
            }
        ],
        series: [{
            type: "pie",
            radius: ["52%", "74%"],
            center: ["50%", "40%"],
            avoidLabelOverlap: true,
            minAngle: 6,
            label: { show: false },
            labelLine: { show: false },
            itemStyle: {
                borderColor: "#081726",
                borderWidth: 4
            },
            emphasis: {
                scale: true,
                scaleSize: 6
            },
            data,
            color: colors
        }]
    }, true);
}

function renderCollectionDistribution(data) {
    renderDonutChart(collectionChart, data || [], {
        colors: ["#74d3ff", "#ffc857", "#61d6a0", "#ff8e72"],
        emptyText: "暂无馆藏分类数据",
        centerTitle: "分类总量",
        tooltipFormatter(params) {
            return `${params.name}<br/>馆藏量：${formatRankNumber(params.value)} 册`;
        }
    });
}

function renderCollectionLocationStats(data) {
    const displayData = (data || []).slice(0, 6).map((item) => ({
        name: item.locationName,
        value: item.collectionCount,
        departmentName: item.departmentName
    }));

    if (!displayData.length) {
        collectionLocationChart.setOption({
            title: {
                text: "暂无馆藏地址数据",
                left: "center",
                top: "middle",
                textStyle: { color: "#9bb5ca", fontSize: 18, fontWeight: 400 }
            },
            xAxis: { show: false },
            yAxis: { show: false },
            series: []
        }, true);
        return;
    }

    collectionLocationChart.setOption({
        animationDuration: 900,
        tooltip: {
            trigger: "item",
            formatter(params) {
                const source = params?.data;
                if (!source) return "";
                return [
                    `${source.name}`,
                    `${source.departmentName || "未匹配部门"}`,
                    `馆藏量：${formatRankNumber(source.collectionCount)} 册`
                ].join("<br/>");
            }
        },
        xAxis: {
            type: "value",
            axisLabel: { color: "#9bb5ca" },
            splitLine: { lineStyle: { color: "rgba(255,255,255,0.08)" } }
        },
        yAxis: {
            type: "category",
            data: displayData.map((item) => item.locationName),
            axisLabel: {
                color: "#dbe7f3",
                width: 132,
                overflow: "truncate"
            },
            axisTick: { show: false },
            axisLine: { show: false }
        },
        series: [{
            type: "bar",
            data: displayData.map((item) => item.collectionCount),
            barWidth: 16,
            showBackground: true,
            backgroundStyle: {
                color: "rgba(255,255,255,0.04)",
                borderRadius: 10
            },
            itemStyle: {
                borderRadius: [0, 10, 10, 0],
                color: new echarts.graphic.LinearGradient(1, 0, 0, 0, [
                    { offset: 0, color: "#74d3ff" },
                    { offset: 1, color: "#4ea8ff" }
                ])
            },
            label: {
                show: true,
                position: "right",
                color: "#eff6fd",
                formatter(value) {
                    return formatRankNumber(value.value);
                }
            }
        }]
    });
}

function renderCollectionLocationStats(data) {
    const displayData = (data || []).slice(0, 6).map((item) => ({
        name: item.locationName,
        value: item.collectionCount,
        departmentName: item.departmentName
    }));

    if (!displayData.length) {
        collectionLocationChart.setOption({
            title: {
                text: "暂无馆藏地址数据",
                left: "center",
                top: "middle",
                textStyle: { color: "#9bb5ca", fontSize: 18, fontWeight: 400 }
            },
            series: []
        }, true);
        return;
    }

    collectionLocationChart.setOption({
        animationDuration: 900,
        tooltip: {
            trigger: "item",
            formatter(params) {
                const source = params?.data;
                if (!source) return "";
                return [
                    `${source.name}`,
                    `${source.departmentName || "未匹配部门"}`,
                    `馆藏量：${formatRankNumber(source.value)} 册`
                ].join("<br/>");
            }
        },
        legend: {
            bottom: 0,
            textStyle: { color: "#c5d8e8" }
        },
        series: [{
            type: "pie",
            radius: ["36%", "66%"],
            center: ["50%", "45%"],
            data: displayData,
            label: { color: "#eff6fd" },
            labelLine: { lineStyle: { color: "rgba(255,255,255,0.25)" } },
            itemStyle: {
                borderColor: "#081726",
                borderWidth: 4
            },
            color: ["#5ad8a6", "#5b8ff9", "#f6bd16", "#e8684a", "#6dc8ec", "#9270ca"]
        }]
    });
}

function formatRankNumber(value) {
    return new Intl.NumberFormat("zh-CN").format(Number(value) || 0);
}

function renderCollectionLocationStats(data) {
    const displayData = (data || []).slice(0, 6).map((item) => ({
        name: item.departmentName
                ? `${item.departmentName}-${item.locationName}`
                : item.locationName,
        value: item.collectionCount,
        departmentName: item.departmentName,
        locationName: item.locationName
    }));

    renderDonutChart(collectionLocationChart, displayData, {
        colors: ["#5ad8a6", "#5b8ff9", "#f6bd16", "#e8684a", "#6dc8ec", "#9270ca"],
        emptyText: "暂无馆藏地址数据",
        centerTitle: "地址总量",
        tooltipFormatter(params) {
            const source = params?.data;
            if (!source) return "";
            return [
                `馆藏地址：${source.locationName || source.name}`,
                `所属部门：${source.departmentName || "未匹配部门"}`,
                `馆藏量：${formatRankNumber(source.value)} 册`
            ].join("<br/>");
        }
    });
}

function renderReaderBorrowRank(period = activeReaderRankPeriod) {
    const list = readerRankings[period] || [];
    activeReaderRankPeriod = period;
    if (readerRankSwitch) {
        readerRankSwitch.dataset.period = period;
    }

    readerRankSwitch?.querySelectorAll(".rank-period-button").forEach((button) => {
        button.classList.toggle("active", button.dataset.period === period);
    });

    if (!list.length) {
        readerRankList.innerHTML = '<div class="reader-rank-empty">当前暂无读者借阅排行数据</div>';
        return;
    }

    const maxBorrowCount = Math.max(...list.map((item) => Number(item.borrowCount) || 0), 1);
    readerRankList.innerHTML = list.slice(0, 6).map((item, index) => {
        const borrowCount = Number(item.borrowCount) || 0;
        const fill = Math.max(18, Math.round((borrowCount / maxBorrowCount) * 100));
        return `
            <article class="reader-rank-row" style="--rank-fill:${fill}%;">
                <div class="reader-rank-index">
                    <span class="reader-rank-badge">${String(index + 1).padStart(2, "0")}</span>
                </div>
                <div class="reader-rank-reader">
                    <strong class="reader-rank-name">${item.readerName || item.displayName || "未知读者"}</strong>
                    <span class="reader-rank-unit">${item.unitName || "未知单位"}</span>
                </div>
                <strong class="reader-rank-value">${formatRankNumber(borrowCount)}</strong>
            </article>
        `;
    }).join("");

    readerRankList.classList.remove("is-switching");
    void readerRankList.offsetWidth;
    readerRankList.classList.add("is-switching");
}

function renderNewBooks(items = []) {
    if (!newBooksList) {
        return;
    }

    if (!items.length) {
        newBooksList.innerHTML = '<div class="new-books-empty">当前暂无新书通报数据</div>';
        return;
    }

    newBooksList.innerHTML = items.slice(0, 6).map((item, index) => `
        <article class="new-books-item">
            <div class="new-books-item-copy">
                <div class="new-books-item-field">
                    <h3 class="new-books-item-title" title="${item.title || "未知题名"}">${item.title || "未知题名"}</h3>
                </div>
                <div class="new-books-item-author-row">
                    <div class="new-books-item-author" title="${item.author || "未知责任者"}">${item.author || "未知责任者"}</div>
                </div>
            </div>
        </article>
    `).join("");
}

function restartReaderRankTimer() {
    if (readerRankTimerId) {
        window.clearInterval(readerRankTimerId);
        readerRankTimerId = null;
    }
    if (!readerRankings.weekly.length && !readerRankings.monthly.length) {
        return;
    }
    readerRankTimerId = window.setInterval(() => {
        const nextPeriod = activeReaderRankPeriod === "weekly" ? "monthly" : "weekly";
        renderReaderBorrowRank(nextPeriod);
    }, 5000);
}

function startReaderRankRotation(weekly = [], monthly = []) {
    readerRankings = { weekly, monthly };
    const initialPeriod = weekly.length ? "weekly" : "monthly";
    renderReaderBorrowRank(initialPeriod);
    restartReaderRankTimer();
}

function renderStatus(status, dbCheck, homeData) {
    if (!statusList) {
        return;
    }
    const items = [
        {
            title: dbCheck.success ? "数据库连接正常" : "数据库连接异常",
            tone: dbCheck.success ? "status-ok" : "status-fail",
            lines: [
                `模式：${status.mockMode ? "Mock" : "Real"}`,
                `地址：${status.oracleUrl}`,
                dbCheck.message ? `结果：${dbCheck.message}` : "结果：已连接"
            ]
        },
        {
            title: "缓存与采集",
            tone: "status-warn",
            lines: [
                `Redis：${status.redisHost}`,
                `缓存键：${status.cacheKey}`,
                `最后刷新：${formatDateTime(homeData.lastUpdatedAt)}`
            ]
        },
        {
            title: "页面联调状态",
            tone: "status-ok",
            lines: [
                `总览卡片：${homeData.overviewCards.length} 项`,
                `趋势数据：${homeData.borrowTrend.length} 条`,
                `分类分布：${homeData.collectionDistribution.length} 项`
            ]
        }
    ];

    statusList.innerHTML = items.map((item) => `
        <article class="status-item">
            <strong class="${item.tone}">${item.title}</strong>
            ${item.lines.map((line) => `<span>${line}</span>`).join("")}
        </article>
    `).join("");
}

async function loadDashboard(forceRefresh = false) {
    try {
        const [status, dbCheck, homeData, collectionLocationStats, newBooks] = await Promise.all([
            request("/api/admin/status"),
            request("/api/admin/db-check"),
            request(forceRefresh ? "/api/screen/refresh?force=true" : "/api/screen/home"),
            request("/api/screen/collection/location-stats"),
            request("/api/screen/new-books").catch(() => [])
        ]);

        if (modeLabel) {
            modeLabel.textContent = status.mockMode ? "Mock 数据" : "真实数据";
        }
        lastUpdated.textContent = formatDateTime(homeData.lastUpdatedAt);

        renderOverview(homeData.overviewCards);
        startSpotlightRotation(homeData.topBooks, homeData.overviewCards);
        renderBorrowTrend(homeData.borrowTrend, homeData.returnTrend);
        renderTopBooks(homeData.topBooks);
        renderCollectionDistribution(homeData.collectionDistribution);
        renderCollectionLocationStats(collectionLocationStats);
        startReaderRankRotation(homeData.weeklyReaderBorrowRanking, homeData.monthlyReaderBorrowRanking);
        renderNewBooks(newBooks);
        renderStatus(status, dbCheck, homeData);
    } catch (error) {
        console.error(error);
        showToast(`加载失败：${error.message}`);
    }
}

window.addEventListener("resize", () => {
    fitScreen();
    borrowTrendChart?.resize();
    topBooksChart?.resize();
    collectionChart?.resize();
    collectionLocationChart?.resize();
    updateSpotlightHeadlineMarquee();
});

refreshButton.addEventListener("click", () => loadDashboard(true));
spotlightPrev.addEventListener("click", () => {
    updateSpotlight(spotlightIndex - 1, true);
    restartSpotlightTimer();
});
spotlightNext.addEventListener("click", () => {
    updateSpotlight(spotlightIndex + 1, true);
    restartSpotlightTimer();
});
readerRankSwitch?.addEventListener("click", (event) => {
    const button = event.target.closest(".rank-period-button");
    if (!button) {
        return;
    }
    renderReaderBorrowRank(button.dataset.period);
    restartReaderRankTimer();
});

fitScreen();
updateClock();
window.setInterval(updateClock, 1000);
window.addEventListener("DOMContentLoaded", () => {
    initCharts();
    loadDashboard(false);
    window.setInterval(() => loadDashboard(false), 5 * 60 * 1000);
});

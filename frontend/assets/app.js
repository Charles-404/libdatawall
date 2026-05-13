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
const spotlightSummary = document.getElementById("spotlightSummary");
const spotlightRank = document.getElementById("spotlightRank");
const spotlightHeadline = document.getElementById("spotlightHeadline");
const spotlightMetrics = document.getElementById("spotlightMetrics");
const spotlightPagination = document.getElementById("spotlightPagination");
const spotlightPrev = document.getElementById("spotlightPrev");
const spotlightNext = document.getElementById("spotlightNext");
const spotlightCover = document.getElementById("spotlightCover");
const spotlightContent = document.getElementById("spotlightContent");

let borrowTrendChart;
let topBooksChart;
let collectionChart;
let spotlightBooks = [];
let spotlightIndex = 0;
let spotlightTimerId = null;
let spotlightOverviewCards = [];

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
    cards.forEach((card) => {
        const item = document.createElement("article");
        item.className = "overview-card";
        item.innerHTML = `
            <div>
                <div class="metric-code">${card.metricCode}</div>
                <div class="metric-name">${card.metricName}</div>
            </div>
            <div class="metric-value">${card.value}<span class="metric-unit">${card.unit}</span></div>
        `;
        overviewGrid.appendChild(item);
    });
}

function renderSpotlightPagination(total, activeIndex) {
    spotlightPagination.innerHTML = "";
    for (let index = 0; index < total; index += 1) {
        const dot = document.createElement("span");
        dot.className = `spotlight-dot${index === activeIndex ? " active" : ""}`;
        spotlightPagination.appendChild(dot);
    }
}

function renderSpotlight(topBooks, overviewCards, activeIndex = 0) {
    const featured = topBooks[activeIndex];
    if (!featured) {
        spotlightRank.textContent = "TOP --";
        spotlightBookName.textContent = "暂无热门图书数据";
        spotlightHeadline.textContent = "暂无热门图书数据";
        spotlightBookCount.textContent = "-- 次借阅";
        spotlightMetrics.innerHTML = "";
        spotlightPagination.innerHTML = "";
        spotlightSummary.textContent = "当前时间范围内暂未统计到热门图书排行，系统会在有流通数据后自动更新。";
        return;
    }

    const collectionCard = overviewCards.find((card) => card.metricCode === "collectionCount");
    const readerCard = overviewCards.find((card) => card.metricCode === "readerCount");
    const monthlyBorrowCard = overviewCards.find((card) => card.metricCode === "monthlyBorrowCount");

    spotlightRank.textContent = `TOP ${String(activeIndex + 1).padStart(2, "0")}`;
    spotlightBookName.textContent = featured.name;
    spotlightHeadline.textContent = featured.name;
    spotlightBookCount.textContent = `${featured.value} 次借阅`;
    renderSpotlightPagination(topBooks.length, activeIndex);

    spotlightMetrics.innerHTML = [
        { label: "本期借阅", value: `${featured.value} 次` },
        { label: "馆藏总量", value: `${collectionCard?.value || "--"} ${collectionCard?.unit || ""}`.trim() },
        { label: "本月流通", value: `${monthlyBorrowCard?.value || "--"} ${monthlyBorrowCard?.unit || ""}`.trim() }
    ].map((item) => `
        <article class="spotlight-metric-card">
            <span>${item.label}</span>
            <strong>${item.value}</strong>
        </article>
    `).join("");

    spotlightSummary.textContent =
        `《${featured.name}》当前位列本期借阅排行第 ${activeIndex + 1} 位，服务读者规模 ${readerCard?.value || "--"} ${readerCard?.unit || ""}。该模块适合在大屏首屏中承担内容焦点角色，帮助观众快速理解当前最活跃的馆藏资源。`;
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
        renderSpotlight([], spotlightOverviewCards, 0);
        return;
    }
    spotlightIndex = (index + spotlightBooks.length) % spotlightBooks.length;
    renderSpotlight(spotlightBooks, spotlightOverviewCards, spotlightIndex);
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
    spotlightOverviewCards = overviewCards;
    updateSpotlight(0, false);
    restartSpotlightTimer();
}

function initCharts() {
    borrowTrendChart = echarts.init(document.getElementById("borrowTrendChart"));
    topBooksChart = echarts.init(document.getElementById("topBooksChart"));
    collectionChart = echarts.init(document.getElementById("collectionChart"));
}

function renderBorrowTrend(data) {
    borrowTrendChart.setOption({
        animationDuration: 900,
        grid: { left: 40, right: 20, top: 24, bottom: 28 },
        tooltip: { trigger: "axis" },
        xAxis: {
            type: "category",
            data: data.map((item) => item.name),
            axisLine: { lineStyle: { color: "#58738b" } },
            axisLabel: { color: "#c9d8e6" }
        },
        yAxis: {
            type: "value",
            splitLine: { lineStyle: { color: "rgba(255,255,255,0.08)" } },
            axisLabel: { color: "#9bb5ca" }
        },
        series: [{
            type: "line",
            data: data.map((item) => item.value),
            smooth: true,
            symbolSize: 8,
            lineStyle: { width: 4, color: "#74d3ff" },
            areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: "rgba(116,211,255,0.35)" },
                    { offset: 1, color: "rgba(116,211,255,0.02)" }
                ])
            },
            itemStyle: { color: "#ffd166" }
        }]
    });
}

function renderTopBooks(data) {
    if (!data.length) {
        topBooksChart.setOption({
            title: {
                text: "暂无排行数据",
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

    topBooksChart.setOption({
        animationDuration: 900,
        grid: { left: 90, right: 24, top: 16, bottom: 18 },
        tooltip: { trigger: "axis", axisPointer: { type: "shadow" } },
        xAxis: {
            type: "value",
            axisLabel: { color: "#9bb5ca" },
            splitLine: { lineStyle: { color: "rgba(255,255,255,0.08)" } }
        },
        yAxis: {
            type: "category",
            data: data.map((item) => item.name).reverse(),
            axisLabel: { color: "#dbe7f3" }
        },
        series: [{
            type: "bar",
            data: data.map((item) => item.value).reverse(),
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
}

function renderCollectionDistribution(data) {
    collectionChart.setOption({
        animationDuration: 900,
        tooltip: { trigger: "item" },
        legend: {
            bottom: 0,
            textStyle: { color: "#c5d8e8" }
        },
        series: [{
            type: "pie",
            radius: ["38%", "68%"],
            center: ["50%", "45%"],
            data,
            label: { color: "#eff6fd" },
            labelLine: { lineStyle: { color: "rgba(255,255,255,0.25)" } },
            itemStyle: {
                borderColor: "#081726",
                borderWidth: 4
            },
            color: ["#74d3ff", "#ffc857", "#61d6a0", "#ff8e72"]
        }]
    });
}

function renderStatus(status, dbCheck, homeData) {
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
        const [status, dbCheck, homeData] = await Promise.all([
            request("/api/admin/status"),
            request("/api/admin/db-check"),
            request(forceRefresh ? "/api/screen/refresh?force=true" : "/api/screen/home")
        ]);

        modeLabel.textContent = status.mockMode ? "Mock 数据" : "真实数据";
        lastUpdated.textContent = formatDateTime(homeData.lastUpdatedAt);

        renderOverview(homeData.overviewCards);
        startSpotlightRotation(homeData.topBooks, homeData.overviewCards);
        renderBorrowTrend(homeData.borrowTrend);
        renderTopBooks(homeData.topBooks);
        renderCollectionDistribution(homeData.collectionDistribution);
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

fitScreen();
updateClock();
window.setInterval(updateClock, 1000);
window.addEventListener("DOMContentLoaded", () => {
    initCharts();
    loadDashboard(false);
    window.setInterval(() => loadDashboard(false), 5 * 60 * 1000);
});

document.addEventListener("DOMContentLoaded", () => {
    initUrlChips();
    initAnalyzeFormLoading();
    initScoreProgressBars();
    initRadialGauges();
    initCategoryBarChart();
    initComparisonChart();
    initHistoryCompareSelector();
});

function initUrlChips() {
    const input = document.getElementById("urlInput");
    if (!input) return;

    document.querySelectorAll("[data-sample-url]").forEach((btn) => {
        btn.addEventListener("click", () => {
            input.value = btn.getAttribute("data-sample-url");
            input.focus();
        });
    });
}

function initAnalyzeFormLoading() {
    const form = document.getElementById("analyzeForm");
    const submitBtn = document.getElementById("analyzeSubmitBtn");
    if (!form || !submitBtn) return;

    form.addEventListener("submit", () => {
        submitBtn.classList.add("is-loading");
        submitBtn.disabled = true;
        const label = submitBtn.querySelector(".btn-text");
        if (label) label.textContent = "Analiz Ediliyor...";
    });
}

function initScoreProgressBars() {
    document.querySelectorAll("[data-score-bar]").forEach((bar) => {
        const score = parseFloat(bar.getAttribute("data-score-bar") || "0");
        const clamped = Math.max(0, Math.min(100, score));
        bar.style.width = clamped + "%";
        bar.style.backgroundColor = getScoreColor(clamped);
    });
}

function initRadialGauges() {
    document.querySelectorAll("[data-gauge-score]").forEach((svg) => {
        const score = parseFloat(svg.getAttribute("data-gauge-score") || "0");
        const clamped = Math.max(0, Math.min(100, score));
        const circle = svg.querySelector(".gauge-progress");
        const text = svg.querySelector(".gauge-text");
        if (!circle) return;

        const radius = 58;
        const circumference = 2 * Math.PI * radius;
        const offset = circumference * (1 - clamped / 100);
        circle.style.strokeDasharray = `${circumference}`;
        circle.style.strokeDashoffset = `${offset}`;
        circle.style.stroke = getScoreColor(clamped);
        if (text) text.textContent = clamped.toFixed(1);
    });
}

function initCategoryBarChart() {
    const canvas = document.getElementById("categoryChart");
    if (!canvas) return;

    const labels = ["Performans", "Erişilebilirlik", "Kullanılabilirlik", "Güvenlik"];
    const values = [
        parseFloat(canvas.dataset.performance || "0"),
        parseFloat(canvas.dataset.accessibility || "0"),
        parseFloat(canvas.dataset.usability || "0"),
        parseFloat(canvas.dataset.security || "0")
    ];

    drawGroupedBarChart(canvas, labels, [
        { name: "Puan", values, colors: values.map(getScoreColor) }
    ]);
}

function initComparisonChart() {
    const canvas = document.getElementById("compareChart");
    if (!canvas) return;

    const labels = ["Genel", "Performans", "Erişilebilirlik", "Kullanılabilirlik", "Güvenlik"];
    const firstValues = [
        parseFloat(canvas.dataset.firstOverall || "0"),
        parseFloat(canvas.dataset.firstPerformance || "0"),
        parseFloat(canvas.dataset.firstAccessibility || "0"),
        parseFloat(canvas.dataset.firstUsability || "0"),
        parseFloat(canvas.dataset.firstSecurity || "0")
    ];
    const secondValues = [
        parseFloat(canvas.dataset.secondOverall || "0"),
        parseFloat(canvas.dataset.secondPerformance || "0"),
        parseFloat(canvas.dataset.secondAccessibility || "0"),
        parseFloat(canvas.dataset.secondUsability || "0"),
        parseFloat(canvas.dataset.secondSecurity || "0")
    ];

    drawGroupedBarChart(canvas, labels, [
        { name: canvas.dataset.firstLabel || "1. Analiz", values: firstValues, solidColor: "#3b82f6" },
        { name: canvas.dataset.secondLabel || "2. Analiz", values: secondValues, solidColor: "#10b981" }
    ]);
}

function drawGroupedBarChart(canvas, labels, seriesList) {
    const ctx = canvas.getContext("2d");
    const dpr = window.devicePixelRatio || 1;
    const width = canvas.parentElement ? canvas.parentElement.clientWidth : 540;
    const height = 260;

    canvas.width = width * dpr;
    canvas.height = height * dpr;
    canvas.style.width = width + "px";
    canvas.style.height = height + "px";
    ctx.scale(dpr, dpr);

    const pad = { top: 28, right: 20, bottom: 44, left: 42 };
    const plotW = width - pad.left - pad.right;
    const plotH = height - pad.top - pad.bottom;

    ctx.clearRect(0, 0, width, height);
    ctx.font = "12px -apple-system, BlinkMacSystemFont, Segoe UI, sans-serif";

    // Grid lines (0..100)
    for (let tick = 0; tick <= 100; tick += 25) {
        const y = pad.top + plotH - (tick / 100) * plotH;
        ctx.strokeStyle = "#e2e8f0";
        ctx.lineWidth = 1;
        ctx.beginPath();
        ctx.moveTo(pad.left, y);
        ctx.lineTo(width - pad.right, y);
        ctx.stroke();

        ctx.fillStyle = "#64748b";
        ctx.textAlign = "right";
        ctx.fillText(String(tick), pad.left - 8, y + 4);
    }

    // Legend when multiple series
    if (seriesList.length > 1) {
        let lx = pad.left;
        seriesList.forEach((s) => {
            ctx.fillStyle = s.solidColor;
            ctx.fillRect(lx, 6, 12, 12);
            ctx.fillStyle = "#0f172a";
            ctx.textAlign = "left";
            ctx.fillText(s.name, lx + 18, 16);
            lx += ctx.measureText(s.name).width + 38;
        });
    }

    const groupWidth = plotW / labels.length;
    const barGap = 6;
    const maxBarWidth = seriesList.length === 1 ? 46 : 26;
    const barWidth = Math.min(maxBarWidth, (groupWidth * 0.65) / seriesList.length);

    labels.forEach((label, idx) => {
        const groupCenter = pad.left + groupWidth * idx + groupWidth / 2;
        const totalBarsWidth = seriesList.length * barWidth + (seriesList.length - 1) * barGap;
        const startX = groupCenter - totalBarsWidth / 2;

        seriesList.forEach((series, sIdx) => {
            const val = Math.max(0, Math.min(100, series.values[idx] || 0));
            const barH = (val / 100) * plotH;
            const x = startX + sIdx * (barWidth + barGap);
            const y = pad.top + plotH - barH;

            ctx.fillStyle = series.colors ? series.colors[idx] : series.solidColor;
            roundTopRect(ctx, x, y, barWidth, barH, 6);
            ctx.fill();

            ctx.fillStyle = "#0f172a";
            ctx.textAlign = "center";
            ctx.fillText(val.toFixed(0), x + barWidth / 2, y - 6);
        });

        ctx.fillStyle = "#334155";
        ctx.textAlign = "center";
        ctx.fillText(label, groupCenter, height - 16);
    });
}

function roundTopRect(ctx, x, y, w, h, r) {
    const radius = Math.min(r, w / 2, h);
    ctx.beginPath();
    ctx.moveTo(x, y + h);
    ctx.lineTo(x, y + radius);
    ctx.quadraticCurveTo(x, y, x + radius, y);
    ctx.lineTo(x + w - radius, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + radius);
    ctx.lineTo(x + w, y + h);
    ctx.closePath();
}

function getScoreColor(score) {
    if (score >= 80) return "#10b981";
    if (score >= 55) return "#f59e0b";
    return "#ef4444";
}

function initHistoryCompareSelector() {
    const checkboxes = document.querySelectorAll(".compare-check");
    const compareBtn = document.getElementById("compareSelectedBtn");
    if (!checkboxes.length || !compareBtn) return;

    const updateButton = () => {
        const checked = Array.from(checkboxes).filter((cb) => cb.checked);
        if (checked.length > 2) {
            checked[0].checked = false;
        }
        const selected = Array.from(checkboxes).filter((cb) => cb.checked);
        compareBtn.disabled = selected.length !== 2;
        compareBtn.textContent = selected.length === 2
            ? "Seçilen 2 Analizi Karşılaştır"
            : `Karşılaştır (${selected.length}/2 seçili)`;
    };

    checkboxes.forEach((cb) => cb.addEventListener("change", updateButton));

    compareBtn.addEventListener("click", () => {
        const selected = Array.from(checkboxes).filter((cb) => cb.checked);
        if (selected.length === 2) {
            window.location.href = `/compare?firstId=${selected[0].value}&secondId=${selected[1].value}`;
        }
    });

    updateButton();
}

'use strict';

// When the page is served by Spring Boot, API calls go to the same origin.
// If you open index.html straight from disk, fall back to the local backend.
const API_BASE = location.protocol === 'file:' ? 'http://localhost:8085' : '';
const SVG_NS = 'http://www.w3.org/2000/svg';

// The server answers in one go, so these messages are only a visual hint of the pipeline.
const LOADING_STEPS = [
    'Fetching one year of prices',
    'Reading the latest news',
    'Calculating entry, stop-loss and targets',
    'Waiting for the analyst to write the call'
];
const VERDICT_LABEL = { BUY: 'Buy', HOLD: 'Hold', AVOID: 'Avoid' };

const $ = (id) => document.getElementById(id);
const num = (v, digits = 2) =>
    Number(v).toLocaleString('en-IN', { minimumFractionDigits: digits, maximumFractionDigits: digits });
const rupee = (v) => '₹' + num(v);
const signedPct = (v) => (v > 0 ? '+' : '') + num(v) + '%';
const titleCase = (s) => (s ? s.charAt(0) + s.slice(1).toLowerCase() : '');

class ApiError extends Error {
    constructor(status, detail) {
        super(detail || 'Request failed');
        this.status = status;
    }
}

/* ---------------- Request flow ---------------- */

let stepTimer = null;

async function analyze() {
    const symbol = $('symbol').value.trim();
    if (!symbol) {
        showError('Enter an NSE symbol, for example RELIANCE.');
        return;
    }

    const body = { symbol };
    const capital = parseFloat($('capital').value);
    const risk = parseFloat($('risk').value);
    if (capital > 0) body.capital = capital;
    if (risk > 0) body.riskPercent = risk;

    setLoading(true);
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 90000);

    try {
        const res = await fetch(API_BASE + '/api/v1/stocks/analyze', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body),
            signal: controller.signal
        });
        const data = await res.json().catch(() => null);
        if (!res.ok) throw new ApiError(res.status, data && data.detail);

        render(data);
        history.replaceState(null, '', '?symbol=' + encodeURIComponent(symbol.toUpperCase()));
    } catch (err) {
        showError(friendlyMessage(err));
    } finally {
        clearTimeout(timeout);
        setLoading(false);
    }
}

function friendlyMessage(err) {
    if (err.name === 'AbortError') {
        return 'The analysis took too long. Try again in a minute.';
    }
    if (err instanceof ApiError) {
        if (err.status === 404) return 'We could not find that symbol. Use an NSE symbol such as RELIANCE, TCS or INFY.';
        if (err.status === 400) return err.message;
        if (err.status === 502) return 'A data or AI service did not respond. Try again in a minute. ' + err.message;
        return 'Something went wrong on the server. Try again.';
    }
    return 'Could not reach the server. Check that the backend is running.';
}

function setLoading(isLoading) {
    $('submit').disabled = isLoading;
    $('result').setAttribute('aria-busy', String(isLoading));
    clearInterval(stepTimer);

    if (isLoading) {
        $('error').hidden = true;
        $('result').hidden = true;
        let i = 0;
        $('status').textContent = LOADING_STEPS[0] + '. This takes 10 to 20 seconds.';
        stepTimer = setInterval(() => {
            i = Math.min(i + 1, LOADING_STEPS.length - 1);
            $('status').textContent = LOADING_STEPS[i] + '...';
        }, 3500);
    } else {
        $('status').textContent = '';
    }
}

function showError(message) {
    $('result').hidden = true;
    $('error').textContent = message;
    $('error').hidden = false;
}

/* ---------------- Rendering ---------------- */

function render(data) {
    const rec = data.recommendation;
    const plan = data.tradePlan;
    const tech = data.technicals;

    // Header
    $('r-symbol').textContent = data.symbol.replace(/\.(NS|BO)$/, '');
    $('r-exchange').textContent = data.symbol.endsWith('.BO') ? 'BSE' : 'NSE';
    $('r-asof').textContent = 'Closing price on ' + formatDate(data.lastTradingDay);
    $('r-price').textContent = rupee(data.lastPrice);
    const change = $('r-change');
    change.textContent = signedPct(tech.changePct1d) + ' on the day';
    change.className = 'change ' + (tech.changePct1d >= 0 ? 'up' : 'down');

    // Verdict
    const verdict = String(rec.verdict || '').toUpperCase();
    const confidence = Math.max(0, Math.min(100, Number(rec.confidence) || 0));
    $('verdict').dataset.verdict = verdict;
    $('v-word').textContent = VERDICT_LABEL[verdict] || verdict;
    $('v-bar').style.width = confidence + '%';
    $('v-meter').setAttribute('aria-valuenow', String(confidence));
    $('v-conf').textContent = confidence + '% confidence';
    $('v-summary').textContent = rec.summary || '';

    const warning = $('v-warning');
    if (plan.levelWarning) {
        warning.textContent = 'Check the levels: ' + plan.levelWarning;
        warning.hidden = false;
    } else {
        warning.hidden = true;
    }

    // Trade plan
    const rows = [
        ['Entry zone', rupee(plan.entryLow) + ' to ' + rupee(plan.entryHigh)],
        ['Stop-loss', rupee(plan.stopLoss), 'loss'],
        ['Target 1', rupee(plan.target1) + ' (' + num(plan.riskRewardTarget1) + 'x risk)', 'gain'],
        ['Target 2', rupee(plan.target2) + ' (' + num(plan.riskRewardTarget2) + 'x risk)', 'gain'],
        ['Suggested quantity', num(plan.suggestedQuantity, 0) + ' shares'],
        ['Capital needed', rupee(plan.capitalRequired)],
        ['Most you can lose', rupee(plan.maxLoss), 'loss'],
        ['Profit at target 1', rupee(plan.profitAtTarget1), 'gain'],
        ['Profit at target 2', rupee(plan.profitAtTarget2), 'gain']
    ];
    if (plan.realisticRewardRisk !== undefined) {
        rows.push(['Room to nearest high vs risk', num(plan.realisticRewardRisk) + 'x',
            '', 'Below 1x means the stop is further away than the nearest recent high.']);
    }
    fillRows($('plan-list'), rows);
    drawLadder(plan, tech);

    // Text sections
    fillList($('reasons'), rec.reasons);
    fillList($('risks'), rec.risks);
    $('nextday').textContent = rec.nextDayStrategy || '';
    $('exit').textContent = rec.exitStrategy || '';

    // Indicators
    const volumeRatio = tech.avgVolume20d > 0 ? tech.lastVolume / tech.avgVolume20d : 0;
    fillRows($('tech-list'), [
        ['Trend', titleCase(tech.trend), '', 'Price against its 20 and 50 day averages.'],
        ['RSI (14 days)', num(tech.rsi14), '', 'Above 70 often means overheated, below 30 means beaten down.'],
        ['20-day average price', rupee(tech.sma20)],
        ['50-day average price', rupee(tech.sma50)],
        ['MACD', num(tech.macd) + ' (signal ' + num(tech.macdSignal) + ')', '', 'Momentum is positive when MACD is above its signal.'],
        ['Average daily move', rupee(tech.atr14), '', 'Used to set the stop-loss distance.'],
        ['20-day high and low', rupee(tech.resistance20d) + ' and ' + rupee(tech.support20d)],
        ['52-week high and low', rupee(tech.high52w) + ' and ' + rupee(tech.low52w)],
        ['Change over 5 days', signedPct(tech.changePct5d)],
        ['Change over 1 month', signedPct(tech.changePct1m)],
        ['Volume vs 20-day average', num(volumeRatio) + 'x']
    ]);

    // News
    renderNews(data.newsUsed || [], rec.newsSentiment);

    $('disclaimer').textContent = data.disclaimer || '';

    $('result').hidden = false;
    const heading = $('r-symbol');
    heading.focus({ preventScroll: true });
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    $('result').scrollIntoView({ behavior: reduce ? 'auto' : 'smooth', block: 'start' });
}

function formatDate(iso) {
    const d = new Date(iso + 'T00:00:00');
    return isNaN(d) ? iso : d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

// rows: [label, value, optional class, optional hint]
function fillRows(dl, rows) {
    dl.replaceChildren();
    rows.forEach(([label, value, cls, hint]) => {
        const row = document.createElement('div');
        const dt = document.createElement('dt');
        dt.textContent = label;
        const dd = document.createElement('dd');
        dd.textContent = value;
        if (cls) dd.classList.add(cls);
        if (hint) {
            const span = document.createElement('span');
            span.className = 'hint';
            span.textContent = hint;
            dd.append(span);
        }
        row.append(dt, dd);
        dl.append(row);
    });
}

function fillList(ul, items) {
    ul.replaceChildren();
    (items || []).forEach((text) => {
        const li = document.createElement('li');
        li.textContent = text;
        ul.append(li);
    });
}

function renderNews(items, sentiment) {
    const list = $('news');
    list.replaceChildren();

    $('news-tone').textContent = items.length
        ? 'Overall tone of these articles: ' + titleCase(sentiment || 'NEUTRAL') + '.'
        : 'No recent news was found, so this call rests on price data alone.';

    items.forEach((n) => {
        const li = document.createElement('li');
        const a = document.createElement('a');
        a.textContent = n.title;
        a.href = n.link;
        a.target = '_blank';
        a.rel = 'noopener noreferrer';
        const meta = document.createElement('p');
        meta.textContent = [n.source, n.date].filter(Boolean).join(', ');
        li.append(a, meta);
        list.append(li);
    });
}

/* ---------------- Price ladder ----------------
   A vertical price scale. Dots sit at the true price; labels are spread out
   (with a connector line) so they never overlap. */

function svgEl(tag, attrs, text) {
    const el = document.createElementNS(SVG_NS, tag);
    Object.entries(attrs).forEach(([k, v]) => el.setAttribute(k, v));
    if (text !== undefined) el.textContent = text;
    return el;
}

function drawLadder(plan, tech) {
    const svg = $('ladder');
    svg.replaceChildren();

    const W = 360, H = 400, TOP = 28, BOTTOM = 372, TRACK_X = 34, GAP = 46;
    const entry = plan.entryHigh;
    const risk = plan.riskPerShare || 1;

    const levels = [
        { label: 'Target 2', value: plan.target2, kind: 'gain' },
        { label: 'Target 1', value: plan.target1, kind: 'gain' },
        { label: 'Entry', value: entry, kind: 'entry' },
        { label: 'Stop-loss', value: plan.stopLoss, kind: 'loss' }
    ];
    // Only show recent high/low when they are close enough not to squash the scale
    if (tech.resistance20d > entry && tech.resistance20d <= entry + 6 * risk) {
        levels.push({ label: '20-day high', value: tech.resistance20d, kind: 'ref' });
    }
    if (tech.support20d < entry && tech.support20d >= plan.stopLoss - 3 * risk) {
        levels.push({ label: '20-day low', value: tech.support20d, kind: 'ref' });
    }
    levels.sort((a, b) => b.value - a.value);

    // Merge levels that sit at exactly the same price
    const items = [];
    levels.forEach((lv) => {
        const last = items[items.length - 1];
        if (last && Math.abs(last.value - lv.value) < 0.005) {
            last.label += ' and ' + lv.label.toLowerCase();
        } else {
            items.push({ ...lv });
        }
    });

    const hi = items[0].value;
    const lo = items[items.length - 1].value;
    const span = hi - lo || 1;
    const yOf = (v) => TOP + ((hi - v) / span) * (BOTTOM - TOP);
    items.forEach((it) => { it.y = yOf(it.value); });

    // Spread labels downwards, then pull back up if they ran past the bottom
    items.forEach((it, i) => {
        it.ly = i === 0 ? Math.max(it.y, 14) : Math.max(it.y, items[i - 1].ly + GAP);
    });
    for (let i = items.length - 1; i >= 0; i--) {
        const limit = i === items.length - 1 ? H - 22 : items[i + 1].ly - GAP;
        if (items[i].ly > limit) items[i].ly = limit;
    }

    svg.setAttribute('viewBox', `0 0 ${W} ${H}`);
    svg.append(svgEl('line', { class: 'track', x1: TRACK_X, x2: TRACK_X, y1: TOP, y2: BOTTOM }));

    // Entry zone band
    const bandTop = yOf(entry);
    const bandHeight = Math.max(3, yOf(plan.entryLow) - bandTop);
    svg.append(svgEl('rect', { class: 'band', x: TRACK_X - 8, y: bandTop, width: 16, height: bandHeight, rx: 3 }));

    items.forEach((it) => {
        svg.append(svgEl('line', { class: 'link', x1: TRACK_X + 6, y1: it.y, x2: 96, y2: it.ly }));
        svg.append(svgEl('circle', { class: 'k-' + it.kind, cx: TRACK_X, cy: it.y, r: 5 }));
        svg.append(svgEl('text', { class: 'l-name', x: 104, y: it.ly - 2 }, it.label));
        svg.append(svgEl('text', { class: 'l-val', x: 104, y: it.ly + 15 }, rupee(it.value)));
    });
}

/* ---------------- Wiring ---------------- */

$('form').addEventListener('submit', (e) => {
    e.preventDefault();
    analyze();
});

document.querySelectorAll('.pick').forEach((btn) => {
    btn.addEventListener('click', () => {
        $('symbol').value = btn.dataset.symbol;
        analyze();
    });
});

// Shareable links: /?symbol=TCS runs the analysis on load
const initialSymbol = new URLSearchParams(location.search).get('symbol');
if (initialSymbol) {
    $('symbol').value = initialSymbol;
    analyze();
}
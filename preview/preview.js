/* Market Pulse — browser preview of the Android (Jetpack Compose) UI.
 * This renders static HTML/CSS mockups. It is not an Android screenshot. */
(function () {
  'use strict';

  const RAW = window.MARKET_DATA || { reports: [], failures: [], releases: [] };
  const reports = (RAW.reports || []).slice().sort((a, b) => b.rangeMultiple - a.rangeMultiple);
  const signals = reports.filter((r) => r.qualifies).sort((a, b) => b.rangeMultiple - a.rangeMultiple);
  const liveCount = reports.filter((r) => r.marketState === 'open').length;
  const closedCount = reports.filter((r) => r.marketState === 'closed').length;
  const lastCloseCount = reports.filter((r) => r.marketState !== 'open' && r.marketState !== 'closed').length;
  const failures = RAW.failures || [];
  const releases = RAW.releases || [];
  const generatedAt = RAW.pricesUpdatedAt || RAW.generatedAt || null;

  function statusLine() {
    const parts = [];
    if (liveCount > 0) parts.push(liveCount + ' live');
    if (closedCount > 0) parts.push(closedCount + ' closed');
    if (lastCloseCount > 0) parts.push(lastCloseCount + ' last close');
    return parts.length ? parts.join(' · ') : 'No market data';
  }

  /* ---------- Formatting (same rules as ui/Format.kt and domain/TimeFormat.kt) ---------- */
  const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const pad2 = (n) => String(n).padStart(2, '0');
  const fmtPrice = (v, d) => Number(v).toLocaleString('en-US', { minimumFractionDigits: d, maximumFractionDigits: d });
  const fmtMult = (v) => Number(v).toFixed(1);
  const fmtPct = (v) => (v == null ? null : (v >= 0 ? '+' : '') + Number(v).toFixed(2) + '%');
  const fmtAdr = (dist, adr) => (adr > 0 ? (dist / adr).toFixed(2) + ' ADR' : '—');
  const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  const DAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  const MONTH_FULL = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  function parseTime(s) { const d = s ? new Date(s) : null; return d && !isNaN(d.getTime()) ? d : null; }
  function clockOf(s) { const d = parseTime(s); return d ? pad2(d.getUTCHours()) + ':' + pad2(d.getUTCMinutes()) : '—'; }
  function dateTimeOf(s) {
    const d = parseTime(s);
    return d ? MONTHS[d.getUTCMonth()] + ' ' + d.getUTCDate() + ', ' + pad2(d.getUTCHours()) + ':' + pad2(d.getUTCMinutes()) : '—';
  }
  function sessionOf(s) {
    const p = String(s || '').split('-');
    return p.length >= 3 ? MONTHS[Number(p[1]) - 1] + ' ' + Number(p[2]) + ' (UTC)' : (s || '—');
  }
  function localClock(d) { d = d || new Date(); return pad2(d.getHours()) + ':' + pad2(d.getMinutes()); }
  function localDateLabel(d) { d = d || new Date(); return (DAYS[d.getDay()] + ', ' + MONTH_FULL[d.getMonth()] + ' ' + d.getDate()).toUpperCase(); }

  const KIND_LABEL = { LAST_WEEK_HIGH: 'Last week high', LAST_WEEK_LOW: 'Last week low', LAST_MONTH_HIGH: 'Last month high', LAST_MONTH_LOW: 'Last month low' };
  const KIND_SHORT = { LAST_WEEK_HIGH: 'LW high', LAST_WEEK_LOW: 'LW low', LAST_MONTH_HIGH: 'LM high', LAST_MONTH_LOW: 'LM low' };
  const KIND_HIGH = { LAST_WEEK_HIGH: true, LAST_WEEK_LOW: false, LAST_MONTH_HIGH: true, LAST_MONTH_LOW: false };
  const KIND_ORDER = ['LAST_WEEK_HIGH', 'LAST_WEEK_LOW', 'LAST_MONTH_HIGH', 'LAST_MONTH_LOW'];
  const CLS_COLOR = { INDEX: '#5CC8FF', FOREX: '#FFB84D', CRYPTO: '#2EE6A8' };
  const RANGE_THRESHOLD = 3.0;

  /* ---------- Icons ---------- */
  const ICON = {
    home: '<svg width="17" height="17" viewBox="0 0 24 24" fill="currentColor"><path d="M12 3.2 3 10.6V21h6.2v-6.2h5.6V21H21V10.6z"/></svg>',
    refresh: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 11a8 8 0 0 0-14.5-3.5"/><path d="M4 4v4h4"/><path d="M4 13a8 8 0 0 0 14.5 3.5"/><path d="M20 20v-4h-4"/></svg>',
    chevron: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 5 7 7-7 7"/></svg>',
    chart: '<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19V5"/><path d="M4 19h16"/><path d="m7 15 4-5 3 3 5-7"/></svg>',
    gear: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3.2"/><path d="M12 2.8v2.4M12 18.8v2.4M21.2 12h-2.4M5.2 12H2.8M18.5 5.5l-1.7 1.7M7.2 16.8l-1.7 1.7M18.5 18.5l-1.7-1.7M7.2 7.2 5.5 5.5"/></svg>',
    openNew: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 4h6v6"/><path d="M20 4 10 14"/><path d="M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/></svg>',
    warn: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5 2.8 19.5h18.4z"/><path d="M12 10v4.2"/><circle cx="12" cy="17" r=".7" fill="currentColor"/></svg>',
  };

  /* ---------- Small shared pieces ---------- */
  function pill(text, fg, bg) {
    return '<span class="pill" style="color:' + fg + ';background:' + bg + '">' + esc(text) + '</span>';
  }
  function tint(hex, alpha) {
    const n = parseInt(hex.slice(1), 16);
    return 'rgba(' + ((n >> 16) & 255) + ',' + ((n >> 8) & 255) + ',' + (n & 255) + ',' + alpha + ')';
  }
  function assetBadge(cls) {
    const c = CLS_COLOR[cls] || '#FFB84D';
    return pill(cls || 'FOREX', c, tint(c, 0.12));
  }
  function sessionBadge(r) {
    if (r.marketState === 'open') return pill('LIVE', '#2EE6A8', tint('#2EE6A8', 0.12));
    if (r.marketState === 'closed') return pill('CLOSED', '#98A7C2', '#1E2C47');
    return pill('LAST CLOSE', '#FFB84D', tint('#FFB84D', 0.12));
  }
  function priceLine(r) {
    const d = r.decimals || 2;
    let html = '<div class="price-line-row"><span class="price-mono">Latest ' + fmtPrice(r.price, d) + '</span>';
    if (r.marketState === 'open') {
      const ch = fmtPct(r.dayDiffPercent);
      if (ch) {
        const up = (r.dayDiffPercent || 0) >= 0;
        html += '<span class="day-change ' + (up ? 'up' : 'down') + '">' + ch + '</span>';
      }
    }
    return html + '</div>';
  }
  function rangeBar(multiple) {
    const frac = Math.max(0, Math.min(1, multiple / 6)) * 100;
    const fill = multiple >= RANGE_THRESHOLD ? '#2EE6A8' : '#FFB84D';
    return '<div class="rangebar"><div class="rangebar-fill" style="width:' + frac.toFixed(1) + '%;background:' + fill + '"></div><div class="rangebar-mark"></div></div>';
  }
  const RANGE_SCALE = '<div class="range-scale"><span>0</span><span>3× target</span><span>6×+</span></div>';
  function pageDots(active) {
    return '<div class="pagedots"><span class="' + (active === 0 ? 'active' : '') + '"></span><span class="' + (active === 1 ? 'active' : '') + '"></span></div>';
  }
  function statusBar() {
    return '<div class="sb"><span class="sb-time">' + localClock() + '</span><span class="sb-right"><span class="sb-bars">▂▄▆█</span><span>5G</span><span class="sb-battery"></span></span></div>';
  }

  /* ---------- Example (sample) signals: made-up values, labelled in the UI ---------- */
  const EXAMPLE_SIGNALS = [
    {
      label: 'NAS100', cls: 'INDEX', decimals: 2, price: 28640.20, priceFromQuote: false, marketState: 'closed',
      quoteTime: '2026-12-18T21:59:00Z', quoteStale: false, dayDiffPercent: 0.42, sessionDate: '2026-12-18',
      sessionHigh: 28686.39, sessionLow: 26380.00, sessionClose: 28640.20, adr14: 678.35, rangeMultiple: 3.4,
      lastWeekHigh: 28601.00, lastWeekLow: 27890.00, lastMonthHigh: 28612.00, lastMonthLow: 26940.00,
      hits: [
        { kind: 'LAST_WEEK_HIGH', level: 28601.00, distance: 39.20 },
        { kind: 'LAST_MONTH_HIGH', level: 28612.00, distance: 28.20 },
      ],
      nearestLevel: { kind: 'LAST_MONTH_HIGH', level: 28612.00, distance: 28.20 },
      qualifies: true,
      note: 'Price data: USTEC (US Tech 100). The NAS100 source symbol has no daily bars on the feed.',
    },
    {
      label: 'BTCUSD', cls: 'CRYPTO', decimals: 2, price: 46985.00, priceFromQuote: true, marketState: 'open',
      quoteTime: new Date().toISOString(), quoteStale: false, dayDiffPercent: 1.54, sessionDate: '2026-12-20',
      sessionHigh: 47000.00, sessionLow: 43160.00, sessionClose: 43160.00, adr14: 1200.00, rangeMultiple: 3.2,
      lastWeekHigh: 46920.00, lastWeekLow: 44100.00, lastMonthHigh: 47010.00, lastMonthLow: 40520.00,
      hits: [
        { kind: 'LAST_WEEK_HIGH', level: 46920.00, distance: 65.00 },
        { kind: 'LAST_MONTH_HIGH', level: 47010.00, distance: 25.00 },
      ],
      nearestLevel: { kind: 'LAST_MONTH_HIGH', level: 47010.00, distance: 25.00 },
      qualifies: true,
      note: null,
    },
  ];
  const SAMPLE_NOTE = '<div class="sample-note">' + ICON.warn + '<span><b>Example signals.</b> These cards use made-up values to show the layout. The live scan has ' + signals.length + ' ' + (signals.length === 1 ? 'signal' : 'signals') + ' right now.</span></div>';

  /* ---------- Signals tab ---------- */
  function radarSummary(count) {
    return '<div class="radar-summary">' +
      '<div class="radar-top"><div class="radar-left"><div class="radar-kicker">3× ADR RADAR</div>' +
      '<div class="radar-count-row"><span class="signal-count' + (count > 0 ? ' mint' : '') + '">' + count + '</span>' +
      '<span class="signal-word">' + (count === 1 ? 'signal' : 'signals') + '</span></div></div>' +
      '<div class="radar-right">' + pill('RANGE ≥ 3× ADR', '#2EE6A8', tint('#2EE6A8', 0.12)) + '<span class="radar-at">at a key level</span></div></div>' +
      '<p class="radar-rule">Session range ≥ 3× the 14-day ADR, with price within 0.25× ADR of last week\'s or last month\'s high or low.</p></div>';
  }

  function levelBadge(hit, adr) {
    const hi = KIND_HIGH[hit.kind];
    const c = hi ? '#2EE6A8' : '#FF6B7A';
    return pill('● ' + KIND_LABEL[hit.kind] + ' · ' + fmtAdr(hit.distance, adr), c, tint(c, 0.12));
  }

  function signalCard(r, sample) {
    const d = r.decimals || 2;
    const hits = (r.hits || []).slice().sort((a, b) => KIND_ORDER.indexOf(a.kind) - KIND_ORDER.indexOf(b.kind));
    const attrs = sample ? ' data-action="open-detail" data-label="' + esc(r.label) + '"' : '';
    return '<div class="signal-card"' + attrs + (sample ? ' style="cursor:pointer"' : '') + '>' +
      '<div class="signal-head">' + assetBadge(r.cls) + '<span class="symbol">' + esc(r.label) + '</span>' +
      pill('SIGNAL', '#03150F', '#2EE6A8') + '<span class="signal-spacer"></span>' + sessionBadge(r) + '</div>' +
      '<div class="signal-main"><div class="signal-left">' +
      '<div class="signal-multiple"><span class="multiple-num">' + fmtMult(r.rangeMultiple) + '</span><span class="multiple-x">×</span><span class="multiple-unit">ADR</span></div>' +
      priceLine(r) + '</div>' +
      '<div class="signal-right"><div class="micro-label">Session range</div>' +
      '<div class="signal-range">' + fmtPrice(r.sessionHigh - r.sessionLow, d) + '</div>' +
      '<div class="signal-adr">ADR ' + fmtPrice(r.adr14, d) + '</div></div></div>' +
      rangeBar(r.rangeMultiple) + RANGE_SCALE +
      '<div class="level-badges">' + hits.map((h) => levelBadge(h, r.adr14)).join('') + '</div>' +
      '<div class="signal-foot"><span class="session-hl">High ' + fmtPrice(r.sessionHigh, d) + '  ·  Low ' + fmtPrice(r.sessionLow, d) + '</span>' +
      '<span class="details-link">Details →</span></div></div>';
  }

  function emptySignalsCard(nearest) {
    let html = '<div class="empty-card"><h3>No 3× ADR signals at key levels right now</h3>' +
      '<p>The scan is still running. These pairs have the highest range multiple:</p>';
    if (nearest.length) {
      html += '<div class="nearest-list">' + nearest.map((r, i) => {
        const n = r.nearestLevel;
        return (i > 0 ? '<div class="hr"></div>' : '') +
          '<div class="nearest-row"><div class="nearest-info"><div class="nearest-name">' + esc(r.label) + '</div>' +
          '<div class="nearest-sub">Nearest ' + (KIND_LABEL[n.kind] || n.kindLabel) + ' · ' + fmtAdr(n.distance, r.adr14) + ' away</div></div>' +
          '<div class="nearest-mult' + (r.rangeMultiple >= RANGE_THRESHOLD ? ' amber' : '') + '">' + fmtMult(r.rangeMultiple) + '×</div></div>';
      }).join('') + '</div>';
    }
    return html + '</div>';
  }

  function dataFooter(activePage) {
    return '<div class="data-footer"><div class="footer-line">Data may be delayed. Not financial advice.</div>' +
      '<div class="source-line">Prices &amp; daily bars: biquote.io · Releases: pressreleasefeed.org</div>' +
      pageDots(activePage) + '</div>';
  }

  /* ---------- Detail bottom sheet ---------- */
  function levelRow(kind, level, r) {
    const d = r.decimals || 2;
    const hit = (r.hits || []).find((h) => h.kind === kind);
    const dist = Math.abs(r.price - level);
    const c = hit ? (KIND_HIGH[kind] ? '#2EE6A8' : '#FF6B7A') : '#98A7C2';
    return '<div class="level-row"><div class="level-left"><div class="level-name">' + KIND_LABEL[kind] + '</div>' +
      '<div class="level-sub">Distance ' + fmtPrice(dist, d) + ' · ' + fmtAdr(dist, r.adr14) + '</div></div>' +
      '<div class="level-right"><div class="level-value">' + fmtPrice(level, d) + '</div>' +
      pill(hit ? 'AT LEVEL' : 'FAR', c, hit ? tint(c, 0.12) : '#1E2C47') + '</div></div>' +
      (kind !== 'LAST_MONTH_LOW' ? '<div class="hr"></div>' : '');
  }

  function renderDetail(r) {
    const d = r.decimals || 2;
    const tol = r.adr14 * 0.25;
    const multColor = r.rangeMultiple >= RANGE_THRESHOLD ? '#FFB84D' : '#F2F6FC';
    let html = '<div class="sheet-scrim" data-action="close-sheet"></div><div class="sheet"><div class="drag"></div>' +
      '<div class="sheet-head">' + assetBadge(r.cls) + '<div class="sheet-title"><div class="sheet-symbol">' + esc(r.label) + '</div>' +
      '<div class="sheet-sub">Source: ' + esc(r.source || r.label) + ' · Session ' + sessionOf(r.sessionDate) + '</div></div>' +
      pill(r.qualifies ? 'SIGNAL' : 'NOT QUALIFIED', r.qualifies ? '#03150F' : '#98A7C2', r.qualifies ? '#2EE6A8' : '#1E2C47') + '</div>' +
      '<div class="sheet-price-row"><div class="sheet-price-left"><div class="micro-label">Latest price</div>' +
      '<div class="sheet-price">' + fmtPrice(r.price, d) + '</div>' + priceLine(r) + '</div>' +
      '<div class="sheet-quote">' + sessionBadge(r) + '<div class="sheet-quote-time">Quote ' + dateTimeOf(r.quoteTime) + '</div>' +
      (r.priceFromQuote === false ? '<div class="sheet-quote-time" style="color:#FFB84D">Using last session close</div>' : '') + '</div></div>' +
      '<div class="sheet-summary"><div class="sheet-summary-top"><div class="sheet-mult"><div class="micro-label">Range multiple</div>' +
      '<div class="sheet-mult-row"><span class="sheet-mult-num" style="color:' + multColor + '">' + fmtMult(r.rangeMultiple) + '</span>' +
      '<span class="sheet-mult-unit">× ADR</span></div></div>' +
      '<div class="sheet-target"><div class="micro-label">3× target range</div><div class="sheet-target-range">' + fmtPrice(3 * r.adr14, d) + '</div>' +
      '<div class="sheet-target-sub">Session range ' + fmtPrice(r.sessionHigh - r.sessionLow, d) + '</div></div></div>' +
      rangeBar(r.rangeMultiple) + RANGE_SCALE +
      '<div class="metrics"><div class="metric"><div class="k">Session high</div><div class="v">' + fmtPrice(r.sessionHigh, d) + '</div></div>' +
      '<div class="metric"><div class="k">Session low</div><div class="v">' + fmtPrice(r.sessionLow, d) + '</div></div>' +
      '<div class="metric"><div class="k">ADR (14)</div><div class="v">' + fmtPrice(r.adr14, d) + '</div></div>' +
      '<div class="metric"><div class="k">At-level tolerance</div><div class="v">± ' + fmtPrice(tol, d) + '</div></div></div></div>' +
      '<div class="key-levels-title">KEY LEVELS</div>' +
      levelRow('LAST_WEEK_HIGH', r.lastWeekHigh, r) + levelRow('LAST_WEEK_LOW', r.lastWeekLow, r) +
      levelRow('LAST_MONTH_HIGH', r.lastMonthHigh, r) + levelRow('LAST_MONTH_LOW', r.lastMonthLow, r);
    if (r.note) html += '<div class="note-box">' + esc(r.note) + '</div>';
    if (r.quoteStale || r.marketState !== 'open') {
      html += '<div class="rule-text">Market is closed or the quote is stale. The scan uses the latest session and the last known price.</div>';
    }
    html += '<div class="rule-text">Rule: session range ≥ 3× the 14-day ADR and price within 0.25× ADR of a key level. Last week is the previous Monday–Sunday UTC. Last month is the previous calendar month UTC.</div>' +
      '<div class="sheet-disclaimer">Data may be delayed. Not financial advice.</div></div>';
    return html;
  }

  /* ---------- Pairs tab ---------- */
  function pairRow(r) {
    const d = r.decimals || 2;
    const hits = r.hits || [];
    const near = hits.length ? hits.slice().sort((a, b) => a.distance - b.distance)[0] : r.nearestLevel;
    const cls = hits.length ? (KIND_HIGH[near.kind] ? ' high' : ' low') : '';
    const nearText = hits.length || near ? (KIND_SHORT[near.kind] || near.kindLabel || '') + ' · ' + fmtAdr(near.distance, r.adr14) : '';
    return '<div class="pair-row' + (r.qualifies ? ' signal' : '') + '" data-action="open-detail" data-label="' + esc(r.label) + '" style="cursor:pointer">' +
      '<div class="pair-top"><span class="pair-symbol">' + esc(r.label) + '</span>' +
      (r.qualifies ? pill('SIGNAL', '#03150F', '#2EE6A8') : '') +
      '<span class="pair-mult' + (r.rangeMultiple >= RANGE_THRESHOLD ? ' amber' : '') + '">' + fmtMult(r.rangeMultiple) + '×</span></div>' +
      '<div class="pair-bottom">' + priceLine(r) + '<span class="pair-near' + cls + '">' + esc(nearText) + '</span></div></div>';
  }
  function failureRow(f) {
    return '<div class="failure-row"><div class="failure-info"><div class="failure-name">' + esc(f.label || f.instrument || '') + '</div>' +
      '<div class="failure-reason">' + esc(f.reason || '') + '</div></div><span class="failure-tag">No data</span></div>';
  }
  function pairsTab() {
    let html = '<div class="tab-content pairs"><div class="pairs-head"><span class="pairs-count">' + reports.length + ' pairs · sorted by range multiple</span><span class="pairs-caption">RANGE×</span></div>';
    html += reports.map(pairRow).join('');
    if (failures.length) html += '<div class="failures-title">UNAVAILABLE</div>' + failures.map(failureRow).join('');
    return html + dataFooter(0) + '</div>';
  }

  /* ---------- Releases tab ---------- */
  function releaseCard(rel) {
    const company = (rel.company || 'Market release').toUpperCase();
    let html = '<div class="release-card"><div class="release-top"><span class="release-company">' + esc(company) + '</span>' +
      '<span class="release-time">' + dateTimeOf(rel.publishedAt) + '</span></div>' +
      '<div class="release-title">' + esc(rel.title) + '</div>';
    if (rel.summary && rel.summary.trim()) html += '<div class="release-summary">' + esc(rel.summary.trim()) + '</div>';
    if (rel.tickers && rel.tickers.length) {
      html += '<div class="ticker-row">' + rel.tickers.map((t) => pill(t, '#5CC8FF', tint('#5CC8FF', 0.12))).join('') + '</div>';
    }
    if (rel.url) {
      html += '<a class="release-link" style="text-decoration:none" href="' + esc(rel.url) + '" target="_blank" rel="noopener">Open release ' + ICON.openNew + '</a>';
    }
    return html + '</div>';
  }
  function releasesTab() {
    const upd = RAW.releasesUpdatedAt || generatedAt;
    let html = '<div class="tab-content releases"><div class="releases-head"><span class="releases-kicker">MARKET PRESS RELEASES</span>' +
      '<span class="releases-updated">' + (upd ? 'Updated ' + clockOf(upd) : 'Not updated') + '</span></div>';
    if (!releases.length) {
      html += '<div class="empty-card"><h3>No press releases right now</h3><p>New finance releases from listed companies will appear here after the next refresh.</p></div>';
    } else {
      html += releases.map(releaseCard).join('');
    }
    html += '<div class="data-footer" style="padding-top:4px"><div class="source-line">Source: pressreleasefeed.org · Finance releases from listed companies in English. Legal notices are filtered out. Summary text only; open the release for full details.</div>' +
      pageDots(0) + '<div class="footer-line">Data may be delayed. Not financial advice.</div></div></div>';
    return html;
  }

  /* ---------- Home page ---------- */
  const APPS = [
    ['Phone', '#0E9F6E', 'Ph'], ['Messages', '#2563EB', 'Ms'], ['Camera', '#334155', 'Cm'], ['Photos', '#DB2777', 'Px'],
    ['Chrome', '#EA580C', 'Ch'], ['Maps', '#059669', 'Mp'], ['YouTube', '#DC2626', 'Yt'], ['Play Store', '#0F766E', 'Pl'],
    ['Gmail', '#B91C1C', 'Gm'], ['Drive', '#CA8A04', 'Dr'], ['Calendar', '#1D4ED8', 'Ca'], ['Settings', '#64748B', 'Se'],
  ];
  function homeScreen(state) {
    let html = '<div class="home-content"><div class="home-kicker"><span class="kicker">MARKET PULSE</span><span class="home-dot"></span><span class="home-kicker-muted">HOME</span></div>' +
      '<div class="big-time" id="home-time">' + localClock() + '</div><div class="home-date" id="home-date">' + localDateLabel() + '</div>';
    if (state.banner) {
      html += '<div class="setup-banner"><div class="banner-title">Make this your home page</div>' +
        '<div class="banner-body">Set Market Pulse as your default home app. Command Center then stays one swipe to the right, beside your home screen.</div>' +
        '<button class="banner-btn" data-action="noop">' + ICON.gear + 'Open Home settings</button></div>';
    }
    html += '<div class="cc-entry" data-action="nav" data-screen="signals" style="cursor:pointer"><div class="entry-icon">' + ICON.chart + '</div>' +
      '<div class="entry-copy"><div class="entry-kicker">COMMAND CENTER</div><div class="entry-title">3× ADR radar &amp; press releases</div>' +
      '<div class="entry-sub">Swipe right or tap to open</div></div><div class="entry-chevron">' + ICON.chevron + '</div></div>' +
      '<div class="apps-head"><span class="apps-title">APPS</span><span class="apps-count">' + APPS.length + ' installed</span></div>' +
      '<div class="apps-grid">' + APPS.map((a) => '<div class="app-tile"><div class="app-icon" style="--tile:' + a[1] + '">' + a[2] + '</div><div class="app-label">' + a[0] + '</div></div>').join('') + '</div>' +
      '<div class="home-footer">' + pageDots(1) + '<div class="home-hint">Swipe right from this page to open Command Center.</div></div></div>';
    return html;
  }

  /* ---------- Command Center shell ---------- */
  function ccBody(tabKey) {
    const activeTab = tabKey === 'signals-example' ? 'signals' : tabKey;
    let html = '<div class="cc-header"><div class="cc-top"><div class="cc-title"><div class="kicker">MARKET PULSE</div><h1>Command Center</h1></div>' +
      '<button class="home-btn" data-action="nav" data-screen="home">' + ICON.home + 'Home</button>' +
      '<button class="icon-btn" data-action="refresh" title="Refresh">' + ICON.refresh + '</button></div>' +
      '<div class="cc-status"><span class="dot' + (liveCount > 0 ? ' live' : '') + '"></span><span>' + esc(statusLine() + '  ·  Updated ' + clockOf(generatedAt)) + '</span></div></div>' +
      '<div class="tabs">' + [['signals', 'Signals'], ['pairs', 'Pairs'], ['releases', 'Releases']].map((t) =>
        '<div class="tab' + (activeTab === t[0] ? ' active' : '') + '" data-action="tab" data-tab="' + t[0] + '" style="cursor:pointer">' + t[1] + '</div>').join('') + '</div>';
    if (tabKey === 'signals') {
      html += '<div class="tab-content signals">' + radarSummary(signals.length) +
        (signals.length === 0 ? emptySignalsCard(reports.slice(0, 3)) : signals.map((r) => signalCard(r, true)).join('')) +
        dataFooter(0) + '</div>';
    } else if (tabKey === 'signals-example') {
      html += '<div class="tab-content signals">' + radarSummary(EXAMPLE_SIGNALS.length) + SAMPLE_NOTE +
        EXAMPLE_SIGNALS.map((r) => signalCard(r, true)).join('') + dataFooter(0) + '</div>';
    } else if (tabKey === 'pairs') {
      html += pairsTab();
    } else {
      html += releasesTab();
    }
    return html;
  }

  function findReport(label) {
    return EXAMPLE_SIGNALS.find((r) => r.label === label) || reports.find((r) => r.label === label) || null;
  }

  function renderScreenBody(s) {
    if (s.screen === 'home') return homeScreen(s);
    if (s.screen === 'detail') {
      const r = findReport(s.detailLabel);
      return ccBody(s.underTab) + (r ? renderDetail(r) : '');
    }
    return ccBody(s.screen);
  }

  function renderPhone(s) {
    return '<div class="phone-frame"><div class="phone-screen">' + statusBar() +
      '<div class="screen-body">' + renderScreenBody(s) + '</div><div class="gesture"></div></div></div>';
  }

  /* ---------- Preview board ---------- */
  const SCREENS = [
    ['home', 'Home', 'Page 1 of the launcher: clock, Command Center entry and app grid.'],
    ['signals', 'Signals · live', 'Signals tab with the live snapshot: 0 signals and the 3 nearest pairs.'],
    ['signals-example', 'Signals · example', 'The same tab with 2 made-up signal cards and the sample note.'],
    ['pairs', 'Pairs', 'All live pairs sorted by range multiple, with the nearest key level.'],
    ['releases', 'Releases', 'Live market press releases with company, time, summary and tickers.'],
    ['detail', 'Detail sheet', 'Bottom sheet for the sample BTCUSD card: metrics and key levels.'],
  ];
  const SHOT_NAMES = { 'home': 'Home', 'signals': 'Signals (live)', 'signals-example': 'Signals (example)', 'pairs': 'Pairs', 'releases': 'Releases', 'detail': 'Detail sheet' };

  function boardMarkup(s) {
    const chips = [
      ['Signals · live', String(signals.length)],
      ['Watchlist', String(reports.length)],
      ['Live now', String(liveCount)],
      ['Releases', String(releases.length)],
    ];
    let html = '<div class="board-page"><div class="board-head"><div><div class="board-kicker">Android UI · screen previews</div>' +
      '<h1>Market Pulse · Command Center</h1><p>Native Android launcher (Kotlin + Jetpack Compose). The leftmost home page is a market command center: a 3× ADR radar over 40 instruments, last week and last month key levels, and market press releases.</p></div>' +
      '<div class="board-badge">UI MOCKUP · NOT A PHONE SCREENSHOT</div></div>' +
      '<div class="board"><div class="phone-stage">' + renderPhone(s) + '</div><div class="controls">' +
      '<div class="live-strip">' + chips.map((c) => '<div class="stat-chip"><div class="k">' + c[0] + '</div><div class="v">' + c[1] + '</div></div>').join('') + '</div>' +
      '<div class="screen-list">' + SCREENS.map((sc, i) => '<button class="screen-btn' + (s.screen === sc[0] ? ' active' : '') + '" data-action="nav" data-screen="' + sc[0] + '"><span class="num">' + pad2(i + 1) + '</span><span class="name">' + sc[1] + '</span><span class="desc">' + sc[2] + '</span></button>').join('') + '</div>' +
      '<label class="toggle"><input type="checkbox" id="banner-toggle"' + (s.banner ? ' checked' : '') + '> Show the “Make this your home page” banner on Home</label>' +
      '<div class="note-card"><b>Browser mockup, not an Android screenshot.</b> This page copies the Compose layout in HTML/CSS. The APK was built and signed, but it was not run on a phone or emulator, so the real Android UI is not shown here. Signals and Pairs use the live scan snapshot from ' + dateTimeOf(generatedAt) + ' UTC (' + reports.length + ' pairs, ' + liveCount + ' live, ' + closedCount + ' closed, ' + signals.length + ' live signals, ' + releases.length + ' releases). The example signal cards, the detail sheet and the Home app grid use made-up data and are labelled in the screen.</div>' +
      '<div class="tips">Use the buttons, or tap inside the phone: tabs switch, a card opens the detail sheet, the scrim closes it, and the Home button goes to page 1. For one clean 412×915 screen, add <b>?shot=home</b> (or shot=signals, signals-example, pairs, releases, detail). Add <b>&amp;banner=0</b> to hide the setup banner. Add <b>&amp;scroll=600</b> to scroll the page body.</div>' +
      '</div></div></div>';
    return html;
  }

  /* ---------- State, routing and events ---------- */
  const state = { screen: 'home', underTab: 'signals-example', detailLabel: 'BTCUSD', banner: true, shot: false, scroll: 0 };
  const VALID = ['home', 'signals', 'signals-example', 'pairs', 'releases', 'detail'];
  const UNDER = { 'signals-example': 'signals-example', 'pairs': 'pairs', 'signals': 'signals' };
  const app = document.getElementById('app');

  function render() {
    if (state.shot) app.innerHTML = '<div class="board-page"><div class="board"><div class="phone-stage">' + renderPhone(state) + '</div></div></div>';
    else app.innerHTML = boardMarkup(state);
    if (state.scroll > 0) {
      const body = app.querySelector('.screen-body');
      if (body) body.scrollTop = state.scroll;
    }
  }

  function go(screen, opts) {
    opts = opts || {};
    if (screen === 'detail') {
      state.detailLabel = opts.label || 'BTCUSD';
      state.underTab = opts.underTab || 'signals-example';
    }
    state.screen = screen;
    state.scroll = 0;
    if (!state.shot && !opts.keepScroll) {
      try {
        const url = new URL(location.href);
        url.searchParams.set('screen', screen);
        if (opts.label) url.searchParams.set('label', opts.label);
        else url.searchParams.delete('label');
        history.replaceState(null, '', url.toString());
      } catch (e) { /* ignore */ }
    }
    render();
  }

  app.addEventListener('click', (ev) => {
    const el = ev.target.closest('[data-action]');
    if (!el) return;
    const action = el.getAttribute('data-action');
    if (action === 'nav') {
      ev.preventDefault();
      go(el.getAttribute('data-screen'));
    } else if (action === 'tab') {
      go(el.getAttribute('data-tab'));
    } else if (action === 'home') {
      go('home');
    } else if (action === 'open-detail') {
      const label = el.getAttribute('data-label');
      const under = state.screen === 'pairs' ? 'pairs' : (state.screen === 'signals' ? 'signals' : 'signals-example');
      go('detail', { label: label, underTab: under });
    } else if (action === 'close-sheet') {
      const back = state.underTab === 'pairs' ? 'pairs' : (state.underTab === 'signals' ? 'signals' : 'signals-example');
      go(back);
    } else if (action === 'refresh') {
      const svg = el.querySelector('svg');
      if (svg) {
        svg.style.transition = 'transform .6s ease';
        svg.style.transform = 'rotate(360deg)';
        setTimeout(() => { svg.style.transition = 'none'; svg.style.transform = 'none'; }, 650);
      }
    }
  });

  app.addEventListener('change', (ev) => {
    if (ev.target && ev.target.id === 'banner-toggle') {
      state.banner = !!ev.target.checked;
      render();
    }
  });

  function tickClock() {
    const t = localClock();
    document.querySelectorAll('.sb-time').forEach((n) => { n.textContent = t; });
    const ht = document.getElementById('home-time');
    if (ht) ht.textContent = t;
    const hd = document.getElementById('home-date');
    if (hd) hd.textContent = localDateLabel();
  }

  const params = new URLSearchParams(location.search);
  const shotParam = params.get('shot');
  if (shotParam && VALID.indexOf(shotParam) >= 0) {
    state.shot = true;
    state.screen = shotParam;
    document.body.classList.add('shot-mode');
  } else {
    const scr = params.get('screen');
    if (scr && VALID.indexOf(scr) >= 0) state.screen = scr;
    const lbl = params.get('label');
    if (lbl) state.detailLabel = lbl;
  }
  if (params.get('banner') === '0') state.banner = false;
  const scrollParam = Number(params.get('scroll') || '0');
  if (scrollParam > 0) state.scroll = scrollParam;
  if (state.screen === 'detail' && params.get('under')) state.underTab = UNDER[params.get('under')] || 'signals-example';
  if (state.shot) document.title = 'Market Pulse · ' + (SHOT_NAMES[state.screen] || state.screen);

  render();
  setInterval(tickClock, 15000);
})();

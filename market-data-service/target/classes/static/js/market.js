/**
 * market.js – Market Overview Page
 * Polls /api/market/tickers every 10 seconds and updates the table.
 */
(function () {
  'use strict';

  const tbody = document.getElementById('ticker-body');
  const lastUpdatedEl = document.getElementById('last-updated');
  const refreshDot = document.getElementById('refresh-indicator');
  const errorBanner = document.getElementById('error-banner');

  let previousPrices = {};

  function fmt(num, decimals = 2) {
    if (!num || num === 'N/A') return '—';
    const n = parseFloat(num);
    if (isNaN(n)) return '—';
    return n.toLocaleString('en-US', { minimumFractionDigits: decimals, maximumFractionDigits: decimals });
  }

  function fmtVolume(num) {
    if (!num) return '—';
    const n = parseFloat(num);
    if (isNaN(n)) return '—';
    if (n >= 1e9) return (n / 1e9).toFixed(2) + 'B';
    if (n >= 1e6) return (n / 1e6).toFixed(2) + 'M';
    if (n >= 1e3) return (n / 1e3).toFixed(2) + 'K';
    return n.toFixed(2);
  }

  function changeClass(pct) {
    if (!pct || pct === 'N/A') return '';
    return parseFloat(pct) >= 0 ? 'positive' : 'negative';
  }

  function changeSign(pct) {
    if (!pct || pct === 'N/A') return '—';
    const n = parseFloat(pct);
    return (n >= 0 ? '+' : '') + n.toFixed(2) + '%';
  }

  function priceClass(symbol, newPrice) {
    const prev = previousPrices[symbol];
    if (!prev) return '';
    const p = parseFloat(prev), n = parseFloat(newPrice);
    if (n > p) return 'flash-green';
    if (n < p) return 'flash-red';
    return '';
  }

  function renderRow(ticker, index) {
    const flashClass = priceClass(ticker.symbol, ticker.lastPrice);
    const pctClass = changeClass(ticker.changePercent24h);

    const priceDecimals = parseFloat(ticker.lastPrice) < 1 ? 6 : 2;

    return `
      <tr>
        <td class="text-muted">${index + 1}</td>
        <td class="symbol-cell">${ticker.symbol}</td>
        <td class="num ${flashClass}">${fmt(ticker.lastPrice, priceDecimals)}</td>
        <td class="num ${pctClass}">${changeSign(ticker.changePercent24h)}</td>
        <td class="num">${fmtVolume(ticker.volume24h)}</td>
        <td class="num">${fmt(ticker.high24h, priceDecimals)}</td>
        <td class="num">${fmt(ticker.low24h, priceDecimals)}</td>
        <td>
          <button class="btn-view" onclick="viewOrderBook('${ticker.symbol}')">
            Order Book →
          </button>
        </td>
      </tr>`;
  }

  function render(tickers) {
    if (!tickers || tickers.length === 0) {
      tbody.innerHTML = '<tr><td colspan="8" class="loading-cell">No data available.</td></tr>';
      return;
    }

    tbody.innerHTML = tickers.map(renderRow).join('');

    // Update price cache
    tickers.forEach(t => { previousPrices[t.symbol] = t.lastPrice; });

    // Flash refresh indicator
    refreshDot.classList.add('refreshing');
    setTimeout(() => refreshDot.classList.remove('refreshing'), 600);

    // Update timestamp
    lastUpdatedEl.textContent = 'Updated ' + new Date().toLocaleTimeString();
    errorBanner.style.display = 'none';
  }

  async function fetchTickers() {
    try {
      const res = await fetch('/api/market/tickers');
      if (res.status === 401 || res.status === 403) {
        window.location.href = '/login';
        return;
      }
      if (!res.ok) throw new Error('HTTP ' + res.status);

      const json = await res.json();
      render(json.data || []);
    } catch (err) {
      console.error('Failed to fetch tickers:', err);
      errorBanner.textContent = 'Failed to load market data. Retrying…';
      errorBanner.style.display = 'block';
    }
  }

  // Navigate to order book page with symbol pre-selected
  window.viewOrderBook = function (symbol) {
    window.location.href = '/orderbook?symbol=' + encodeURIComponent(symbol);
  };

  // Initial fetch + polling every 10s (matches server refresh rate)
  fetchTickers();
  setInterval(fetchTickers, 10_000);
})();

/**
 * orderbook.js – Order Book Page
 * Connects to /ws/orderbook via SockJS, sends subscribe/unsubscribe,
 * and renders live bid/ask levels from the backend WebSocket proxy.
 */
(function () {
  'use strict';

  const selectEl      = document.getElementById('symbol-select');
  const bidsBody      = document.getElementById('bids-body');
  const asksBody      = document.getElementById('asks-body');
  const midPriceEl    = document.getElementById('mid-price');
  const spreadVal     = document.getElementById('spread-value');
  const spreadLabel   = document.getElementById('spread-label');
  const lastUpdateEl  = document.getElementById('last-update');
  const wsStatus      = document.getElementById('ws-status');
  const errorBanner   = document.getElementById('error-banner');

  let sock = null;
  let currentSymbol = null;
  let reconnectTimer = null;
  let reconnectDelay = 2000;

  // ---- Populate symbol dropdown from market API ----
  async function loadSymbols() {
    try {
      const res = await fetch('/api/market/tickers');
      if (res.status === 401 || res.status === 403) { window.location.href = '/login'; return; }
      const json = await res.json();
      const tickers = json.data || [];

      tickers.forEach(t => {
        const opt = document.createElement('option');
        opt.value = t.symbol;
        opt.textContent = t.symbol;
        selectEl.appendChild(opt);
      });

      // Check for symbol pre-selected via URL param (from market overview)
      const params = new URLSearchParams(window.location.search);
      const preselect = params.get('symbol');
      if (preselect) {
        selectEl.value = preselect;
        selectEl.dispatchEvent(new Event('change'));
      }
    } catch (err) {
      console.error('Failed to load symbols:', err);
    }
  }

  // ---- WebSocket connection ----
  function connect() {
    setStatus('connecting');
    // SockJS is used to match the Spring withSockJS() configuration.
    // If SockJS is unavailable, fall back to native WebSocket.
    const wsUrl = window.location.origin + '/ws/orderbook';

    if (typeof SockJS !== 'undefined') {
      sock = new SockJS(wsUrl);
    } else {
      // Native WS fallback (works only if SockJS not required)
      const wsProto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
      sock = new WebSocket(wsProto + '//' + window.location.host + '/ws/orderbook/websocket');
    }

    sock.onopen = () => {
      setStatus('connected');
      reconnectDelay = 2000;
      errorBanner.style.display = 'none';
      console.log('WebSocket connected');

      // Re-subscribe if we had a symbol selected
      if (currentSymbol) {
        sendSubscribe(currentSymbol);
      }
    };

    sock.onmessage = (event) => {
      try {
        const msg = JSON.parse(event.data);
        handleMessage(msg);
      } catch (e) {
        console.error('Failed to parse WS message:', e);
      }
    };

    sock.onclose = (event) => {
      console.warn('WebSocket closed:', event.code, event.reason);
      setStatus('disconnected');
      sock = null;

      // Auto-reconnect with backoff (unless navigating away)
      if (!document.hidden) {
        reconnectTimer = setTimeout(() => {
          reconnectDelay = Math.min(reconnectDelay * 2, 30_000);
          connect();
        }, reconnectDelay);
      }
    };

    sock.onerror = (err) => {
      console.error('WebSocket error:', err);
      setStatus('error');
    };
  }

  function sendSubscribe(symbol) {
    if (sock && sock.readyState === (sock.OPEN !== undefined ? sock.OPEN : 1)) {
      sock.send(JSON.stringify({ action: 'subscribe', symbol }));
    }
  }

  function sendUnsubscribe() {
    if (sock && sock.readyState === (sock.OPEN !== undefined ? sock.OPEN : 1)) {
      sock.send(JSON.stringify({ action: 'unsubscribe' }));
    }
  }

  // ---- Message handling ----
  function handleMessage(msg) {
    switch (msg.type) {
      case 'orderbook':
        renderOrderBook(msg.data);
        break;
      case 'error':
        showError(msg.message);
        if (msg.message && msg.message.includes('evicted')) {
          // Session evicted – redirect to login
          setTimeout(() => { window.location.href = '/login?expired=true'; }, 1500);
        }
        break;
      case 'info':
        console.info('Server info:', msg.message);
        break;
      default:
        console.log('Unknown message type:', msg.type);
    }
  }

  // ---- Render order book ----
  function renderOrderBook(book) {
    if (!book) return;

    const bids = book.bids || [];
    const asks = book.asks || [];

    // Compute depth totals for depth bars
    const bidTotals = cumulative(bids.map(l => parseFloat(l[1] || 0)));
    const askTotals = cumulative(asks.map(l => parseFloat(l[1] || 0)));
    const maxBid = bidTotals[bidTotals.length - 1] || 1;
    const maxAsk = askTotals[askTotals.length - 1] || 1;

    bidsBody.innerHTML = bids.map((level, i) => {
      const [price, size] = level;
      const total = bidTotals[i];
      const pct = Math.round((total / maxBid) * 100);
      return `<tr style="background: linear-gradient(to left, rgba(63,185,80,0.08) ${pct}%, transparent ${pct}%)">
        <td>${fmt(price, priceDecimals(price))}</td>
        <td>${fmtSize(size)}</td>
        <td>${fmtSize(total)}</td>
      </tr>`;
    }).join('') || '<tr><td colspan="3" class="loading-cell">No bids</td></tr>';

    // Asks are shown top-down (lowest ask first for easy reading)
    const asksDisplay = [...asks].reverse();
    const askTotalsDisplay = [...askTotals].reverse();
    const maxAskDisplay = askTotalsDisplay[0] || 1;

    asksBody.innerHTML = asksDisplay.map((level, i) => {
      const [price, size] = level;
      const total = askTotalsDisplay[i];
      const pct = Math.round((total / maxAskDisplay) * 100);
      return `<tr style="background: linear-gradient(to left, rgba(248,81,73,0.08) ${pct}%, transparent ${pct}%)">
        <td>${fmt(price, priceDecimals(price))}</td>
        <td>${fmtSize(size)}</td>
        <td>${fmtSize(total)}</td>
      </tr>`;
    }).join('') || '<tr><td colspan="3" class="loading-cell">No asks</td></tr>';

    // Mid price and spread
    if (bids.length > 0 && asks.length > 0) {
      const bestBid = parseFloat(bids[0][0]);
      const bestAsk = parseFloat(asks[0][0]);
      const mid = (bestBid + bestAsk) / 2;
      const spread = bestAsk - bestBid;
      const dec = priceDecimals(bids[0][0]);

      midPriceEl.textContent = fmt(mid, dec);
      spreadVal.textContent = fmt(spread, dec);
      spreadLabel.style.display = 'inline';
    }

    lastUpdateEl.textContent = 'Updated ' + new Date().toLocaleTimeString();
  }

  // ---- Helpers ----
  function cumulative(sizes) {
    let acc = 0;
    return sizes.map(s => { acc += s; return acc; });
  }

  function priceDecimals(price) {
    const p = parseFloat(price);
    if (isNaN(p)) return 2;
    return p < 1 ? 6 : p < 100 ? 4 : 2;
  }

  function fmt(num, decimals = 2) {
    if (!num) return '—';
    const n = parseFloat(num);
    if (isNaN(n)) return '—';
    return n.toLocaleString('en-US', { minimumFractionDigits: decimals, maximumFractionDigits: decimals });
  }

  function fmtSize(num) {
    if (!num) return '—';
    const n = parseFloat(num);
    if (isNaN(n)) return '—';
    if (n >= 1000) return n.toLocaleString('en-US', { maximumFractionDigits: 2 });
    return n.toFixed(4);
  }

  function setStatus(status) {
    wsStatus.className = 'ws-badge ws-' + status;
    const labels = { connected: 'Live', disconnected: 'Disconnected', connecting: 'Connecting…', error: 'Error' };
    wsStatus.textContent = labels[status] || status;
  }

  function showError(msg) {
    errorBanner.textContent = msg;
    errorBanner.style.display = 'block';
    setTimeout(() => { errorBanner.style.display = 'none'; }, 5000);
  }

  // ---- Symbol selector ----
  selectEl.addEventListener('change', () => {
    const symbol = selectEl.value;
    if (!symbol) {
      sendUnsubscribe();
      currentSymbol = null;
      return;
    }
    currentSymbol = symbol;
    sendSubscribe(symbol);
    // Update URL param without reloading
    history.replaceState(null, '', '/orderbook?symbol=' + encodeURIComponent(symbol));
  });

  // ---- Init ----
  loadSymbols();
  connect();

  // Reconnect when tab becomes visible again
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden && (!sock || sock.readyState > 1)) {
      clearTimeout(reconnectTimer);
      connect();
    }
  });
})();

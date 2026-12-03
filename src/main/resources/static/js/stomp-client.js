/**
 * RestoOS Real-Time WebSocket/STOMP Client Skeleton (ADR-007, SUP-OPS-001).
 * Manages connectivity banner states (LIVE / RECONNECTING / OFFLINE),
 * exponential backoff reconnection, and mandatory HTTP GET state resync.
 */
(function (global) {
  'use strict';

  const STATES = {
    LIVE: 'LIVE',
    RECONNECTING: 'RECONNECTING',
    OFFLINE: 'OFFLINE'
  };

  class RestoOsStompClient {
    constructor(options = {}) {
      this.endpoint = options.endpoint || '/ws';
      this.bannerSelector = options.bannerSelector || '[data-restoos-connectivity-banner]';
      this.onResync = typeof options.onResync === 'function' ? options.onResync : null;
      this.client = null;
      this.subscriptions = new Map();
      this.reconnectAttempts = 0;
      this.maxDelayMs = options.maxDelayMs || 30000;
      this.baseDelayMs = options.baseDelayMs || 1000;
      this.reconnectTimer = null;
      this.manuallyClosed = false;
      this.hasConnectedOnce = false;
    }

    updateBanner(state) {
      const banner = document.querySelector(this.bannerSelector);
      if (!banner) return;

      banner.dataset.connectivityState = state;
      banner.classList.remove(
        'restoos-connectivity-live',
        'restoos-connectivity-reconnecting',
        'restoos-connectivity-offline'
      );

      const textEl = banner.querySelector('[data-connectivity-message]');
      if (state === STATES.LIVE) {
        banner.classList.add('restoos-connectivity-live');
        if (textEl) textEl.textContent = 'Live updates connected';
      } else if (state === STATES.RECONNECTING) {
        banner.classList.add('restoos-connectivity-reconnecting');
        if (textEl) textEl.textContent = 'Connection lost. Reconnecting to keep your order updated...';
      } else {
        banner.classList.add('restoos-connectivity-offline');
        if (textEl) textEl.textContent = 'Offline. Please refresh or check your network connection.';
      }
    }

    connect(stompFactory) {
      this.manuallyClosed = false;
      if (typeof stompFactory !== 'function') {
        this.updateBanner(STATES.OFFLINE);
        return;
      }

      this.client = stompFactory(this.endpoint);
      this.client.onConnect = () => {
        const isReconnect = this.hasConnectedOnce;
        this.hasConnectedOnce = true;
        this.reconnectAttempts = 0;
        this.updateBanner(STATES.LIVE);

        for (const [destination, callback] of this.subscriptions.entries()) {
          this.client.subscribe(destination, callback);
        }

        if (isReconnect && this.onResync) {
          this.onResync();
        }
      };

      this.client.onStompError = () => this.scheduleReconnect(stompFactory);
      this.client.onWebSocketClose = () => {
        if (!this.manuallyClosed) {
          this.scheduleReconnect(stompFactory);
        }
      };

      this.client.activate();
    }

    subscribe(destination, callback) {
      this.subscriptions.set(destination, callback);
      if (this.client && this.client.connected) {
        return this.client.subscribe(destination, callback);
      }
      return null;
    }

    scheduleReconnect(stompFactory) {
      this.reconnectAttempts += 1;
      const delay = Math.min(this.baseDelayMs * Math.pow(2, this.reconnectAttempts - 1), this.maxDelayMs);
      this.updateBanner(this.reconnectAttempts > 4 ? STATES.OFFLINE : STATES.RECONNECTING);

      if (this.reconnectTimer) {
        clearTimeout(this.reconnectTimer);
      }
      this.reconnectTimer = setTimeout(() => this.connect(stompFactory), delay);
    }

    disconnect() {
      this.manuallyClosed = true;
      if (this.reconnectTimer) {
        clearTimeout(this.reconnectTimer);
      }
      if (this.client && typeof this.client.deactivate === 'function') {
        this.client.deactivate();
      }
    }
  }

  global.RestoOsStompClient = RestoOsStompClient;
  global.RESTOOS_CONNECTIVITY_STATES = STATES;
})(window);

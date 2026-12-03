/**
 * RestoOS Waiter Operations Client Helper (WTR-01..WTR-08).
 * Handles atomic DeliveryClaim pickup, serve confirmation, claim release,
 * ServiceRequest ack/resolve, 409 conflict alerts, and STOMP reconnect HTTP resync.
 */
(function () {
  'use strict';

  function getCsrfHeaders() {
    const csrfInput = document.querySelector('input[name="_csrf"]');
    const headers = { 'Content-Type': 'application/json' };
    if (csrfInput && csrfInput.value) {
      const headerName = csrfInput.dataset.csrfHeader || 'X-CSRF-TOKEN';
      headers[headerName] = csrfInput.value;
    }
    return headers;
  }

  function showWaiterAlert(message) {
    const el = document.getElementById('waiter-alert-region');
    if (!el) return;
    el.textContent = message;
    el.classList.remove('d-none');
  }

  async function postWaiterJson(url, payload) {
    const response = await fetch(url, {
      method: 'POST',
      headers: getCsrfHeaders(),
      body: JSON.stringify(payload || {})
    });
    if (!response.ok) {
      let msg = 'Operation could not be completed (' + response.status + ')';
      try {
        const err = await response.json();
        if (err && err.message) msg = err.message;
      } catch (ignored) {}
      showWaiterAlert(msg);
      return false;
    }
    window.location.reload();
    return true;
  }

  document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('[data-waiter-action]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const action = btn.dataset.waiterAction;
        const orderId = btn.dataset.orderId;
        const orderItemId = btn.dataset.orderItemId;
        const claimId = btn.dataset.claimId;
        const requestId = btn.dataset.requestId;
        const version = btn.dataset.version ? Number(btn.dataset.version) : null;

        if (action === 'collect-order') {
          postWaiterJson('/api/waiter/orders/' + orderId + '/collect', { orderItemIds: [] });
        } else if (action === 'collect-selected') {
          const checked = Array.from(
            document.querySelectorAll('input[data-collect-order="' + orderId + '"]:checked')
          ).map(function (cb) { return Number(cb.value); });
          if (checked.length === 0) {
            showWaiterAlert('Select at least one READY item to collect.');
            return;
          }
          postWaiterJson('/api/waiter/orders/' + orderId + '/collect', { orderItemIds: checked });
        } else if (action === 'serve-item') {
          postWaiterJson('/api/waiter/order-items/' + orderItemId + '/served', {
            expectedClaimVersion: btn.dataset.claimVersion ? Number(btn.dataset.claimVersion) : null,
            expectedItemVersion: btn.dataset.itemVersion ? Number(btn.dataset.itemVersion) : null
          });
        } else if (action === 'serve-claim') {
          postWaiterJson('/api/waiter/claims/' + claimId + '/served', { expectedClaimVersion: version });
        } else if (action === 'release-claim') {
          postWaiterJson('/api/waiter/claims/' + claimId + '/release', {
            reason: 'Waiter released claim',
            expectedVersion: version
          });
        } else if (action === 'ack-call') {
          postWaiterJson('/api/waiter/service-requests/' + requestId + '/ack', { expectedVersion: version });
        } else if (action === 'resolve-call') {
          postWaiterJson('/api/waiter/service-requests/' + requestId + '/resolve', { expectedVersion: version });
        }
      });
    });

    if (window.RestoOsStompClient) {
      window.waiterStompClient = new window.RestoOsStompClient({
        onResync: function () {
          fetch('/api/waiter/state').then(function (r) { if (r.ok) window.location.reload(); });
        }
      });
    }
  });
})();

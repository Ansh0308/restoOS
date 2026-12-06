/**
 * RestoOS Waiter Operations Client Helper (WTR-01..WTR-08).
 * Handles atomic DeliveryClaim pickup, serve confirmation, claim release,
 * ServiceRequest ack/resolve, 409 conflict alerts, STOMP reconnect resync,
 * GSAP staggered entrances, and client-side search/filter controls.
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
    el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }

  async function postWaiterJson(url, payload, triggerBtn) {
    if (triggerBtn) {
      triggerBtn.disabled = true;
      triggerBtn.classList.add('opacity-75');
    }
    try {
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
    } catch (err) {
      showWaiterAlert('Network error while contacting server. Please retry.');
      return false;
    } finally {
      if (triggerBtn) {
        triggerBtn.disabled = false;
        triggerBtn.classList.remove('opacity-75');
      }
    }
  }

  function updateNavBadges(summary) {
    if (!summary) return;
    const mapping = {
      ready: summary.readyToCollectItems || 0,
      claims: summary.myActiveClaims || 0,
      tables: summary.activeTables || 0,
      calls: summary.pendingCalls || 0
    };
    Object.keys(mapping).forEach(function (key) {
      document.querySelectorAll('[data-wtr-badge="' + key + '"]').forEach(function (badge) {
        const val = mapping[key];
        badge.textContent = String(val);
        if (val > 0) badge.classList.remove('d-none');
        else badge.classList.add('d-none');
      });
    });
  }

  function initMotion() {
    const prefersReduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefersReduced || !window.gsap) return;
    const cards = document.querySelectorAll('.wtr-stagger');
    if (cards.length > 0) {
      window.gsap.from(cards, {
        opacity: 0,
        y: 12,
        duration: 0.32,
        stagger: 0.04,
        ease: 'power2.out',
        clearProps: 'transform,opacity'
      });
    }
  }

  function initFilters() {
    const searchInput = document.querySelector('[data-wtr-search]');
    const areaButtons = document.querySelectorAll('[data-wtr-area-filter]');
    const statusButtons = document.querySelectorAll('[data-wtr-status-filter]');
    const filterItems = document.querySelectorAll('[data-wtr-filter-item]');
    const emptyFilterNotice = document.getElementById('wtr-filter-empty');

    if (filterItems.length === 0) return;

    let activeArea = 'ALL';
    let activeStatus = 'ALL';
    let searchTerm = '';

    function applyFilters() {
      let visibleCount = 0;
      filterItems.forEach(function (el) {
        const text = (el.dataset.filterText || el.textContent || '').toLowerCase();
        const area = el.dataset.filterArea || '';
        const status = el.dataset.filterStatus || '';
        const matchesSearch = !searchTerm || text.indexOf(searchTerm) !== -1;
        const matchesArea = activeArea === 'ALL' || area === activeArea;
        const matchesStatus = activeStatus === 'ALL' || status === activeStatus;

        if (matchesSearch && matchesArea && matchesStatus) {
          el.classList.remove('d-none');
          visibleCount += 1;
        } else {
          el.classList.add('d-none');
        }
      });

      if (emptyFilterNotice) {
        if (visibleCount === 0) emptyFilterNotice.classList.remove('d-none');
        else emptyFilterNotice.classList.add('d-none');
      }
    }

    if (searchInput) {
      searchInput.addEventListener('input', function () {
        searchTerm = (searchInput.value || '').trim().toLowerCase();
        applyFilters();
      });
    }

    areaButtons.forEach(function (btn) {
      btn.addEventListener('click', function () {
        areaButtons.forEach(function (b) { b.classList.remove('is-active'); });
        btn.classList.add('is-active');
        activeArea = btn.dataset.wtrAreaFilter || 'ALL';
        applyFilters();
      });
    });

    statusButtons.forEach(function (btn) {
      btn.addEventListener('click', function () {
        statusButtons.forEach(function (b) { b.classList.remove('is-active'); });
        btn.classList.add('is-active');
        activeStatus = btn.dataset.wtrStatusFilter || 'ALL';
        applyFilters();
      });
    });
  }

  document.addEventListener('DOMContentLoaded', function () {
    initMotion();

    // Build dynamic dining area pills before initFilters()
    const areaContainer = document.getElementById('wtr-area-pills');
    if (areaContainer) {
      const areas = new Set();
      document.querySelectorAll('[data-filter-area]').forEach(function (el) {
        if (el.dataset.filterArea) areas.add(el.dataset.filterArea);
      });
      if (areas.size > 1) {
        const allBtn = document.createElement('button');
        allBtn.type = 'button';
        allBtn.className = 'wtr-filter-pill is-active';
        allBtn.dataset.wtrAreaFilter = 'ALL';
        allBtn.textContent = 'All Areas';
        areaContainer.appendChild(allBtn);
        areas.forEach(function (area) {
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.className = 'wtr-filter-pill';
          btn.dataset.wtrAreaFilter = area;
          btn.textContent = area;
          areaContainer.appendChild(btn);
        });
      }
    }

    initFilters();

    document.querySelectorAll('[data-waiter-action]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const action = btn.dataset.waiterAction;
        const orderId = btn.dataset.orderId;
        const orderItemId = btn.dataset.orderItemId;
        const claimId = btn.dataset.claimId;
        const requestId = btn.dataset.requestId;
        const version = btn.dataset.version ? Number(btn.dataset.version) : null;

        if (action === 'collect-order') {
          postWaiterJson('/api/waiter/orders/' + orderId + '/collect', { orderItemIds: [] }, btn);
        } else if (action === 'collect-selected') {
          const checked = Array.from(
            document.querySelectorAll('input[data-collect-order="' + orderId + '"]:checked')
          ).map(function (cb) { return Number(cb.value); });
          if (checked.length === 0) {
            showWaiterAlert('Select at least one READY item to collect.');
            return;
          }
          postWaiterJson('/api/waiter/orders/' + orderId + '/collect', { orderItemIds: checked }, btn);
        } else if (action === 'serve-item') {
          postWaiterJson('/api/waiter/order-items/' + orderItemId + '/served', {
            expectedClaimVersion: btn.dataset.claimVersion ? Number(btn.dataset.claimVersion) : null,
            expectedItemVersion: btn.dataset.itemVersion ? Number(btn.dataset.itemVersion) : null
          }, btn);
        } else if (action === 'serve-claim') {
          postWaiterJson('/api/waiter/claims/' + claimId + '/served', { expectedClaimVersion: version }, btn);
        } else if (action === 'release-claim') {
          postWaiterJson('/api/waiter/claims/' + claimId + '/release', {
            reason: 'Waiter released claim',
            expectedVersion: version
          }, btn);
        } else if (action === 'ack-call') {
          postWaiterJson('/api/waiter/service-requests/' + requestId + '/ack', { expectedVersion: version }, btn);
        } else if (action === 'resolve-call') {
          postWaiterJson('/api/waiter/service-requests/' + requestId + '/resolve', { expectedVersion: version }, btn);
        }
      });
    });

    // Copy joining code helper (never persists code to storage)
    const copyBtn = document.querySelector('[data-wtr-copy-code]');
    if (copyBtn && navigator.clipboard) {
      copyBtn.addEventListener('click', function () {
        const code = copyBtn.dataset.wtrCopyCode || '';
        if (!code) return;
        navigator.clipboard.writeText(code).then(function () {
          const label = copyBtn.querySelector('span');
          if (label) {
            const original = label.textContent;
            label.textContent = 'Copied!';
            setTimeout(function () { label.textContent = original; }, 1800);
          }
        });
      });
    }

    // Hydrate sidebar/bottom-nav badges on pages that don't inject dashboard (e.g. /waiter/tables)
    if (document.querySelector('[data-wtr-hydrate-badges]')) {
      fetch('/api/waiter/state')
        .then(function (r) { return r.ok ? r.json() : null; })
        .then(function (data) { if (data && data.summary) updateNavBadges(data.summary); })
        .catch(function () {});
    }

    const bannerText = document.getElementById('wtr-joincode-text');
    const actionsBox = document.getElementById('wtr-joincode-actions');
    const codeValueEl = document.getElementById('wtr-joincode-value');
    if (bannerText && actionsBox && codeValueEl) {
      const match = (bannerText.textContent || '').match(/:\s*([A-Z0-9]{6})\s*$/);
      if (match) {
        codeValueEl.textContent = match[1];
        if (copyBtn) copyBtn.dataset.wtrCopyCode = match[1];
        actionsBox.classList.remove('d-none');
      }
    }

    const recoverModal = document.getElementById('wtrRecoverModal');
    if (recoverModal) {
      document.body.appendChild(recoverModal);
      recoverModal.addEventListener('show.bs.modal', function (e) {
        const trigger = e.relatedTarget;
        if (!trigger) return;
        document.getElementById('wtr-recover-form').action = trigger.dataset.actionUrl;
        document.getElementById('wtr-recover-table').textContent = trigger.dataset.tableCode;
      });
    }

    const closeModal = document.getElementById('wtrCloseSessionModal');
    if (closeModal) {
      document.body.appendChild(closeModal);
      closeModal.addEventListener('show.bs.modal', function (e) {
        const trigger = e.relatedTarget;
        if (!trigger) return;
        document.getElementById('wtr-close-form').action = trigger.dataset.actionUrl;
        document.getElementById('wtr-close-table').textContent = trigger.dataset.tableCode;
      });
    }

    if (window.RestoOsStompClient) {
      window.waiterStompClient = new window.RestoOsStompClient({
        onResync: function () {
          fetch('/api/waiter/state').then(function (r) { if (r.ok) window.location.reload(); });
        }
      });
    }
  });
})();

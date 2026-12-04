/**
 * RestoOS Customer Continuous Add-to-Cart, Fly-to-Cart, Stepper & Filtering
 */
(function () {
  'use strict';

  const prefersReduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let toastTimer = null;
  let activeFlyCount = 0;

  function getCsrfHeaders() {
    const csrfInput = document.querySelector('input[name="_csrf"]');
    const headers = { 'Content-Type': 'application/json' };
    if (csrfInput && csrfInput.value) {
      const headerName = csrfInput.dataset.csrfHeader || 'X-CSRF-TOKEN';
      headers[headerName] = csrfInput.value;
    }
    return headers;
  }

  function showMenuError(message) {
    const el = document.getElementById('cus-menu-alert');
    if (!el) return;
    el.textContent = message;
    el.classList.remove('d-none');
    setTimeout(() => el.classList.add('d-none'), 4500);
  }

  function showAddedToast(itemName, qty) {
    const toast = document.getElementById('cus-added-toast');
    const detail = document.getElementById('cus-toast-detail');
    if (!toast || !detail) return;
    detail.textContent = itemName + ' × ' + (qty || 1);
    toast.classList.remove('d-none');
    if (!prefersReduced && window.gsap) {
      window.gsap.fromTo(toast, { opacity: 0, y: -10, scale: 0.96 }, { opacity: 1, y: 0, scale: 1, duration: 0.25, ease: 'power2.out' });
    }
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.add('d-none'), 2600);
  }

  function flyToCart(sourceEl) {
    if (prefersReduced || !sourceEl || activeFlyCount >= 4) return;
    const target = document.getElementById('cus-sticky-cart-icon') || document.querySelector('.restoos-bottom-nav a[href*="/cart"]');
    if (!target) return;

    const sRect = sourceEl.getBoundingClientRect();
    const tRect = target.getBoundingClientRect();
    if (tRect.width === 0) return;

    const chip = document.createElement('div');
    chip.className = 'cus-fly-chip';
    chip.innerHTML = '<span>+1</span>';
    chip.style.left = (sRect.left + sRect.width / 2 - 18) + 'px';
    chip.style.top = (sRect.top + sRect.height / 2 - 14) + 'px';
    document.body.appendChild(chip);
    activeFlyCount += 1;

    const dx = (tRect.left + tRect.width / 2) - (sRect.left + sRect.width / 2);
    const dy = (tRect.top + tRect.height / 2) - (sRect.top + sRect.height / 2);

    if (window.gsap) {
      window.gsap.to(chip, {
        x: dx,
        y: dy,
        scale: 0.72,
        opacity: 0.25,
        duration: 0.48,
        ease: 'power2.inOut',
        onComplete: function () {
          chip.remove();
          activeFlyCount = Math.max(0, activeFlyCount - 1);
          window.gsap.fromTo(target, { scale: 1.18 }, { scale: 1, duration: 0.26, ease: 'back.out(2)' });
        }
      });
    } else {
      chip.remove();
      activeFlyCount = Math.max(0, activeFlyCount - 1);
    }
  }

  function renderCartState(cartData) {
    if (!cartData) return;
    const qtyById = {};
    (cartData.lines || []).forEach(function (line) {
      qtyById[String(line.menuItemId)] = line.quantity;
    });

    // Update each food card's Add button vs Stepper
    document.querySelectorAll('[data-cus-food-card]').forEach(function (card) {
      const id = card.dataset.menuItemId;
      const qty = qtyById[id] || 0;
      const addForm = card.querySelector('[data-cus-add-form]');
      const stepper = card.querySelector('[data-cus-stepper]');
      const qtyEl = card.querySelector('[data-cus-qty-val]');
      if (qty > 0) {
        card.classList.add('is-in-cart');
        if (addForm) addForm.classList.add('d-none');
        if (stepper) stepper.classList.remove('d-none');
        if (qtyEl) qtyEl.textContent = String(qty);
      } else {
        card.classList.remove('is-in-cart');
        if (addForm) addForm.classList.remove('d-none');
        if (stepper) stepper.classList.add('d-none');
      }
    });

    // Update sticky cart summary bar & bottom nav badge
    const totalQty = cartData.totalQuantity || 0;
    const subtotal = Number(cartData.subtotalAmount || 0).toFixed(2);
    const stickyWrap = document.getElementById('cus-sticky-cart-wrap');
    const countEl = document.getElementById('cus-sticky-count');
    const labelEl = document.getElementById('cus-sticky-label');
    const subtotalEl = document.getElementById('cus-sticky-subtotal');
    const navBadge = document.getElementById('cus-nav-cart-badge');

    if (navBadge) {
      navBadge.textContent = String(totalQty);
      navBadge.classList.toggle('d-none', totalQty <= 0);
    }

    if (stickyWrap) {
      const wasHidden = stickyWrap.classList.contains('d-none');
      if (totalQty > 0) {
        if (countEl) countEl.textContent = String(totalQty);
        if (labelEl) labelEl.textContent = totalQty === 1 ? '1 item in cart' : totalQty + ' items in cart';
        if (subtotalEl) subtotalEl.textContent = '₹' + subtotal;
        stickyWrap.classList.remove('d-none');
        document.body.classList.add('has-sticky-cart');
        if (wasHidden && !prefersReduced && window.gsap) {
          window.gsap.fromTo(stickyWrap, { y: 24, opacity: 0 }, { y: 0, opacity: 1, duration: 0.3, ease: 'power2.out' });
        }
      } else {
        stickyWrap.classList.add('d-none');
        document.body.classList.remove('has-sticky-cart');
      }
    }
  }

  async function mutateCart(url, payload, triggerEl, isAdd) {
    if (triggerEl) triggerEl.disabled = true;
    try {
      const resp = await fetch(url, {
        method: 'POST',
        headers: getCsrfHeaders(),
        body: JSON.stringify(payload)
      });
      const data = await resp.json().catch(() => null);
      if (!resp.ok) {
        showMenuError((data && data.message) ? data.message : 'Unable to update cart.');
        return;
      }
      renderCartState(data);
      if (isAdd && data && data.lastAddedName) {
        flyToCart(triggerEl);
        showAddedToast(data.lastAddedName, data.lastAddedQty || 1);
      }
    } catch (err) {
      showMenuError('Network error while updating cart. Please retry.');
    } finally {
      if (triggerEl) triggerEl.disabled = false;
    }
  }

  document.addEventListener('DOMContentLoaded', function () {
    // Stagger food card entrance
    if (!prefersReduced && window.gsap) {
      const cards = document.querySelectorAll('.cus-stagger');
      if (cards.length > 0) {
        window.gsap.from(cards, { opacity: 0, y: 12, duration: 0.3, stagger: 0.035, ease: 'power2.out', clearProps: 'transform,opacity' });
      }
    }

    // Toast dismiss
    const toastClose = document.getElementById('cus-toast-close');
    if (toastClose) {
      toastClose.addEventListener('click', () => {
        const toast = document.getElementById('cus-added-toast');
        if (toast) toast.classList.add('d-none');
      });
    }

    // Intercept Add form submissions for continuous add-to-cart (progressive enhancement)
    document.querySelectorAll('[data-cus-add-form]').forEach(function (form) {
      form.addEventListener('submit', function (e) {
        e.preventDefault();
        const menuItemId = Number(form.querySelector('input[name="menuItemId"]').value);
        const btn = form.querySelector('button[type="submit"]');
        mutateCart('/api/customer/cart/add', { menuItemId: menuItemId, quantity: 1 }, btn, true);
      });
    });

    // Stepper + / - buttons
    document.querySelectorAll('[data-cus-step]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const card = btn.closest('[data-cus-food-card]');
        if (!card) return;
        const menuItemId = Number(card.dataset.menuItemId);
        const qtyEl = card.querySelector('[data-cus-qty-val]');
        const current = qtyEl ? parseInt(qtyEl.textContent, 10) || 0 : 0;
        const delta = Number(btn.dataset.cusStep || 0);
        const nextQty = Math.max(0, current + delta);
        mutateCart('/api/customer/cart/update', { menuItemId: menuItemId, quantity: nextQty }, btn, delta > 0);
      });
    });

    // Client-side search filter on Menu
    const searchInput = document.getElementById('cus-menu-search');
    if (searchInput) {
      searchInput.addEventListener('input', function () {
        const term = (searchInput.value || '').trim().toLowerCase();
        let visible = 0;
        document.querySelectorAll('[data-cus-food-card]').forEach(function (card) {
          const text = (card.dataset.filterText || card.textContent || '').toLowerCase();
          const show = !term || text.indexOf(term) !== -1;
          card.classList.toggle('d-none', !show);
          if (show) visible += 1;
        });
        const noRes = document.getElementById('cus-search-empty');
        if (noRes) noRes.classList.toggle('d-none', visible > 0);
      });
    }

    // Hydrate current cart state on load (Menu or any customer page with badge)
    if (document.querySelector('[data-cus-menu]') || document.getElementById('cus-nav-cart-badge')) {
      fetch('/api/customer/cart')
        .then(r => r.ok ? r.json() : null)
        .then(data => { if (data) renderCartState(data); })
        .catch(() => {});
    }
  });
})();


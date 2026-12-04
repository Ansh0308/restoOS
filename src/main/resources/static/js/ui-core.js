/**
 * RestoOS Core UI Helpers — accessible modal focus restoration, keyboard hooks,
 * smooth submit feedback, KPI count-up animations, and toast notifications.
 */
(function (global) {
  'use strict';

  function showToast(message, variant) {
    if (!message) return;
    let container = document.getElementById('restoos-toast-container');
    if (!container) {
      container = document.createElement('div');
      container.id = 'restoos-toast-container';
      container.className = 'position-fixed bottom-0 end-0 p-3 d-flex flex-column gap-2 restoos-no-print';
      container.style.zIndex = '1080';
      document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    const tone = variant === 'danger' ? 'text-bg-danger' : (variant === 'warning' ? 'text-bg-warning' : 'text-bg-success');
    toast.className = 'toast show align-items-center border-0 shadow ' + tone;
    toast.setAttribute('role', 'status');
    toast.innerHTML = '<div class="d-flex"><div class="toast-body fw-medium"></div>' +
      '<button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Close"></button></div>';
    toast.querySelector('.toast-body').textContent = message;
    toast.querySelector('.btn-close').addEventListener('click', function () {
      toast.remove();
    });
    container.appendChild(toast);
    setTimeout(function () {
      toast.remove();
    }, 4500);
  }

  document.addEventListener('DOMContentLoaded', function () {
    const modals = document.querySelectorAll('.modal');
    modals.forEach(function (modal) {
      let lastTrigger = null;
      modal.addEventListener('show.bs.modal', function (event) {
        lastTrigger = event.relatedTarget || document.activeElement;
      });
      modal.addEventListener('hidden.bs.modal', function () {
        if (lastTrigger && typeof lastTrigger.focus === 'function') {
          lastTrigger.focus();
        }
      });
    });

    document.querySelectorAll('form').forEach(function (form) {
      form.addEventListener('submit', function () {
        const submitBtn = form.querySelector('button[type="submit"]');
        if (submitBtn && !submitBtn.disabled) {
          submitBtn.classList.add('opacity-75');
        }
      });
    });

    const prefersReduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (!prefersReduced) {
      document.querySelectorAll('[data-count-up]').forEach(function (el) {
        const raw = parseFloat((el.textContent || '').replace(/[^0-9.-]/g, ''));
        if (Number.isNaN(raw) || raw <= 0) return;
        const decimals = (el.textContent || '').includes('.') ? 2 : 0;
        const duration = 420;
        const start = performance.now();
        function tick(now) {
          const progress = Math.min((now - start) / duration, 1);
          const eased = 1 - Math.pow(1 - progress, 3);
          el.textContent = (raw * eased).toFixed(decimals);
          if (progress < 1) requestAnimationFrame(tick);
        }
        requestAnimationFrame(tick);
      });
    }
  });

  global.RestoOsUi = { showToast: showToast };
})(window);

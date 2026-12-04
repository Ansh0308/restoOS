/**
 * RestoOS Core UI Helpers — accessible modal focus restoration, keyboard hooks,
 * smooth submit feedback, and KPI count-up animations.
 */
(function () {
  'use strict';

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

    // Subtle loading opacity feedback on form submission
    document.querySelectorAll('form').forEach(function (form) {
      form.addEventListener('submit', function () {
        const submitBtn = form.querySelector('button[type="submit"]');
        if (submitBtn && !submitBtn.disabled) {
          submitBtn.classList.add('opacity-75');
        }
      });
    });

    // Subtle animated number count-up for elements marked with [data-count-up]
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
})();

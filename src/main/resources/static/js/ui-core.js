/**
 * RestoOS Core UI Helpers — accessible modal focus restoration, keyboard hooks,
 * and smooth submit feedback without blocking form submission.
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

    // Subtle loading spinner feedback on form submission
    document.querySelectorAll('form').forEach(function (form) {
      form.addEventListener('submit', function () {
        const submitBtn = form.querySelector('button[type="submit"]');
        if (submitBtn && !submitBtn.disabled) {
          submitBtn.dataset.originalText = submitBtn.textContent;
          submitBtn.classList.add('opacity-75');
        }
      });
    });
  });
})();

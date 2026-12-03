/**
 * RestoOS Core UI Helpers — accessible modal focus restoration & keyboard hooks.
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
  });
})();

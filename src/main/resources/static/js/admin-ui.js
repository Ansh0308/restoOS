/**
 * RestoOS Owner & Manager Portal Motion & Filter Helpers
 * Coordinates GSAP staggered entrances and respects prefers-reduced-motion.
 */
(function () {
  'use strict';

  document.addEventListener('DOMContentLoaded', function () {
    const prefersReduced = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (!prefersReduced && window.gsap) {
      const items = document.querySelectorAll('.adm-stagger');
      if (items.length > 0) {
        window.gsap.from(items, {
          opacity: 0,
          y: 12,
          duration: 0.34,
          stagger: 0.04,
          ease: 'power2.out',
          clearProps: 'transform,opacity'
        });
      }
    }

    // Client-side search filter for tables/cards where [data-adm-search] is present
    const searchInput = document.querySelector('[data-adm-search]');
    if (searchInput) {
      const rows = document.querySelectorAll('[data-adm-filter-row]');
      searchInput.addEventListener('input', function () {
        const term = (searchInput.value || '').trim().toLowerCase();
        rows.forEach(function (row) {
          const text = (row.dataset.filterText || row.textContent || '').toLowerCase();
          row.classList.toggle('d-none', term !== '' && text.indexOf(term) === -1);
        });
      });
    }
  });
})();


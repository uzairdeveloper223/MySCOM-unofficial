// MySCOM landing page — gallery switching and small page behaviour. No tracking.

(function () {
  const tabs = Array.from(document.querySelectorAll('.gallery-tabs [role="tab"]'));
  const image = document.getElementById('gallery-image');
  const caption = document.getElementById('gallery-caption');

  function select(tab) {
    tabs.forEach((item) => item.setAttribute('aria-selected', String(item === tab)));
    if (image) {
      const shot = tab.dataset.shot;
      image.src = 'assets/shots/' + shot + '.webp';
      image.alt = 'MySCOM ' + (tab.querySelector('span')?.textContent || shot) + ' screen';
    }
    if (caption) caption.textContent = tab.dataset.caption || '';
  }

  tabs.forEach((tab, index) => {
    tab.addEventListener('click', () => select(tab));
    tab.addEventListener('keydown', (event) => {
      if (event.key !== 'ArrowDown' && event.key !== 'ArrowRight' &&
          event.key !== 'ArrowUp' && event.key !== 'ArrowLeft') return;
      event.preventDefault();
      const forward = event.key === 'ArrowDown' || event.key === 'ArrowRight';
      const next = tabs[(index + (forward ? 1 : -1) + tabs.length) % tabs.length];
      next.focus();
      select(next);
    });
  });

  const header = document.querySelector('.site-header');
  if (header) {
    const update = () => header.classList.toggle('is-scrolled', window.scrollY > 8);
    update();
    window.addEventListener('scroll', update, { passive: true });
  }

  const year = document.getElementById('year');
  if (year) year.textContent = String(new Date().getFullYear());
})();

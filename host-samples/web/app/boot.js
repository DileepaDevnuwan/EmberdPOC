// Runs before the OSOS bundle. The bundle reads window.OsosDashboardElementsOptions once, when main.js loads,
// so the language is chosen by a page reload with ?lang=ar and the bundle is loaded only after the options are set.
(function () {
  var arabic = new URLSearchParams(location.search).get('lang') === 'ar';
  var root = document.documentElement;

  try {
    if (localStorage.getItem('poc.theme') === 'host') {
      root.classList.add('host-theme');
      root.setAttribute('data-theme', 'custom');
    }
  } catch (ignored) { /* storage blocked: default theme */ }

  function loadBundle() {
    var script = document.createElement('script');
    script.type = 'module';
    script.src = '/osos-dashboard/main.js';
    document.head.appendChild(script);
  }

  if (!arabic) {
    loadBundle();
    return;
  }

  root.lang = 'ar';
  root.dir = 'rtl';
  fetch('/i18n/ar-OM.json')
    .then(function (response) { return response.json(); })
    .then(function (arabicTexts) {
      window.OsosDashboardElementsOptions = { language: 'ar-OM', translations: { 'ar-OM': arabicTexts } };
    })
    .catch(function () { /* keep English texts */ })
    .then(loadBundle);
})();

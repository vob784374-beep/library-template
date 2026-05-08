// Minimal JS for theme toggle - only applies saved theme on page load
// Theme switching is done via form submission (server-side)

(function() {
    'use strict';
    
    var theme = localStorage.getItem('theme');
    if (theme) {
        document.documentElement.setAttribute('data-theme', theme);
    } else if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) {
        document.documentElement.setAttribute('data-theme', 'dark');
    }
})();

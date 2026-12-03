/**
 * PulseFit Application JavaScript
 * Accessible navigation drawer, reduced-motion aware animations,
 * live calorie estimation, Chart.js rendering, and confirmation modals.
 */
(function () {
    'use strict';

    const prefersReducedMotion =
        window.matchMedia('(prefers-reduced-motion: reduce)').matches ||
        (navigator.hardwareConcurrency && navigator.hardwareConcurrency <= 2) ||
        (navigator.deviceMemory && navigator.deviceMemory <= 2);

    if (prefersReducedMotion) {
        document.documentElement.classList.add('reduced-motion');
    }

    document.addEventListener('DOMContentLoaded', function () {
        initMobileSidebar();
        initLandingMobileNav();
        initRevealObserver();
        initCounters();
        initDismissibleAlerts();
        initCalorieEstimator();
        initConfirmModals();
        initRejectReasonModal();
        initCharts();
    });

    function initMobileSidebar() {
        const toggleBtn = document.getElementById('mobileMenuToggle');
        const closeBtn = document.getElementById('sidebarCloseBtn');
        const sidebar = document.getElementById('appSidebar');
        const backdrop = document.getElementById('sidebarBackdrop');

        if (!sidebar || !toggleBtn) return;

        function setOpen(open) {
            sidebar.classList.toggle('is-open', open);
            if (backdrop) backdrop.classList.toggle('is-active', open);
            toggleBtn.setAttribute('aria-expanded', String(open));
            if (open && closeBtn) {
                closeBtn.focus();
            }
        }

        toggleBtn.addEventListener('click', function () {
            setOpen(!sidebar.classList.contains('is-open'));
        });

        if (closeBtn) {
            closeBtn.addEventListener('click', function () {
                setOpen(false);
                toggleBtn.focus();
            });
        }

        if (backdrop) {
            backdrop.addEventListener('click', function () {
                setOpen(false);
            });
        }

        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && sidebar.classList.contains('is-open')) {
                setOpen(false);
                toggleBtn.focus();
            }
        });
    }

    function initLandingMobileNav() {
        const toggleBtn = document.getElementById('landingMenuToggle');
        const menu = document.getElementById('landingMobileMenu');
        if (!toggleBtn || !menu) return;

        const links = menu.querySelectorAll('a');

        function setOpen(open, restoreFocus) {
            menu.classList.toggle('is-open', open);
            if (open) {
                menu.removeAttribute('hidden');
                toggleBtn.setAttribute('aria-expanded', 'true');
                toggleBtn.setAttribute('aria-label', 'Close section navigation');
                if (links.length > 0) {
                    links[0].focus();
                }
            } else {
                menu.setAttribute('hidden', '');
                toggleBtn.setAttribute('aria-expanded', 'false');
                toggleBtn.setAttribute('aria-label', 'Open section navigation');
                if (restoreFocus) {
                    toggleBtn.focus();
                }
            }
        }

        toggleBtn.addEventListener('click', function () {
            const nextOpen = !menu.classList.contains('is-open');
            setOpen(nextOpen, false);
        });

        links.forEach(function (link) {
            link.addEventListener('click', function () {
                setOpen(false, false);
            });
        });

        document.addEventListener('click', function (e) {
            if (menu.classList.contains('is-open') &&
                !menu.contains(e.target) &&
                !toggleBtn.contains(e.target)) {
                setOpen(false, false);
            }
        });

        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && menu.classList.contains('is-open')) {
                setOpen(false, true);
            }
        });

        const desktopQuery = window.matchMedia('(min-width: 821px)');
        function closeOnDesktop() {
            if (desktopQuery.matches || window.innerWidth > 820) {
                setOpen(false, false);
            }
        }
        window.addEventListener('resize', closeOnDesktop);
        if (desktopQuery.addEventListener) {
            desktopQuery.addEventListener('change', closeOnDesktop);
        }
    }

    function initRevealObserver() {
        const items = document.querySelectorAll('.reveal');
        if (!items.length) return;

        if (prefersReducedMotion || !('IntersectionObserver' in window)) {
            items.forEach(function (el) { el.classList.add('is-visible'); });
            return;
        }

        const observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add('is-visible');
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.1 });

        items.forEach(function (el) { observer.observe(el); });
    }

    function initCounters() {
        const counters = document.querySelectorAll('[data-count-target]');
        if (!counters.length || prefersReducedMotion) return;

        counters.forEach(function (el) {
            const target = parseFloat(el.getAttribute('data-count-target'));
            if (isNaN(target) || target <= 0) return;

            const isFloat = el.getAttribute('data-count-decimals') === 'true';
            const duration = 520;
            const startTime = performance.now();

            function tick(now) {
                const elapsed = Math.min(1, (now - startTime) / duration);
                const eased = 1 - Math.pow(1 - elapsed, 3);
                const value = target * eased;
                el.textContent = isFloat ? value.toFixed(1) : String(Math.round(value));
                if (elapsed < 1) {
                    requestAnimationFrame(tick);
                } else {
                    el.textContent = isFloat ? target.toFixed(1) : String(target);
                }
            }

            requestAnimationFrame(tick);
        });
    }

    function initDismissibleAlerts() {
        const alerts = document.querySelectorAll('.alert');
        alerts.forEach(function (alert) {
            if (alert.querySelector('.alert-close')) return;
            const closeBtn = document.createElement('button');
            closeBtn.type = 'button';
            closeBtn.className = 'alert-close';
            closeBtn.setAttribute('aria-label', 'Dismiss message');
            closeBtn.textContent = '×';
            closeBtn.addEventListener('click', function () {
                alert.remove();
            });
            alert.appendChild(closeBtn);
        });
    }

    function initCalorieEstimator() {
        const durationInput = document.getElementById('durationMinutes');
        const categorySelect = document.getElementById('categoryId');
        const intensitySelect = document.getElementById('intensity');
        const caloriesInput = document.getElementById('caloriesBurned');

        if (!durationInput || !intensitySelect || !caloriesInput) return;

        if (caloriesInput.value) {
            caloriesInput.dataset.manualEdit = 'true';
        }

        function computeEstimate() {
            if (caloriesInput.dataset.manualEdit === 'true') return;
            const duration = parseInt(durationInput.value, 10);
            if (isNaN(duration) || duration <= 0) return;

            let met = 6.0;
            if (categorySelect && categorySelect.selectedIndex >= 0) {
                const selectedOpt = categorySelect.options[categorySelect.selectedIndex];
                const rawMet = selectedOpt ? parseFloat(selectedOpt.getAttribute('data-met')) : NaN;
                if (!isNaN(rawMet) && rawMet > 0) met = rawMet;
            }

            const intensityFactors = { LOW: 0.75, MEDIUM: 1.0, HIGH: 1.35, EXTREME: 1.65 };
            const factor = intensityFactors[intensitySelect.value] || 1.0;

            caloriesInput.value = String(Math.round(met * 70.0 * (duration / 60.0) * factor));
        }

        durationInput.addEventListener('input', computeEstimate);
        if (categorySelect) categorySelect.addEventListener('change', computeEstimate);
        intensitySelect.addEventListener('change', computeEstimate);
        caloriesInput.addEventListener('input', function () {
            caloriesInput.dataset.manualEdit = caloriesInput.value.trim() !== '' ? 'true' : 'false';
        });
    }

    function initConfirmModals() {
        const modal = document.getElementById('pfConfirmModal');
        const messageEl = document.getElementById('pfConfirmMessage');
        const cancelBtn = document.getElementById('pfConfirmCancel');
        const proceedBtn = document.getElementById('pfConfirmProceed');

        let pendingForm = null;

        document.addEventListener('submit', function (e) {
            const form = e.target;
            const msg = form && form.getAttribute ? form.getAttribute('data-confirm') : null;
            if (!msg || form.dataset.confirmed === 'true') return;

            e.preventDefault();
            if (!modal || !messageEl || !proceedBtn) {
                if (window.confirm(msg)) {
                    form.dataset.confirmed = 'true';
                    form.submit();
                }
                return;
            }

            pendingForm = form;
            messageEl.textContent = msg;
            modal.classList.add('is-open');
            proceedBtn.focus();
        });

        if (!modal) return;

        function closeModal() {
            modal.classList.remove('is-open');
            pendingForm = null;
        }

        if (cancelBtn) cancelBtn.addEventListener('click', closeModal);
        if (proceedBtn) {
            proceedBtn.addEventListener('click', function () {
                if (pendingForm) {
                    const targetForm = pendingForm;
                    targetForm.dataset.confirmed = 'true';
                    closeModal();
                    targetForm.submit();
                }
            });
        }
        modal.addEventListener('click', function (e) {
            if (e.target === modal) closeModal();
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && modal.classList.contains('is-open')) closeModal();
        });
    }

    function initRejectReasonModal() {
        const modal = document.getElementById('pfRejectModal');
        const inputEl = document.getElementById('pfRejectReasonInput');
        const cancelBtn = document.getElementById('pfRejectCancel');
        const confirmBtn = document.getElementById('pfRejectSubmit');
        if (!modal || !inputEl || !confirmBtn) return;

        let targetForm = null;

        document.addEventListener('submit', function (e) {
            const form = e.target;
            if (!form || !form.hasAttribute('data-reject-modal') || form.dataset.confirmed === 'true') return;
            e.preventDefault();
            targetForm = form;
            inputEl.value = 'Content does not meet health and editorial standards.';
            modal.classList.add('is-open');
            inputEl.focus();
        });

        function close() {
            modal.classList.remove('is-open');
            targetForm = null;
        }

        if (cancelBtn) cancelBtn.addEventListener('click', close);
        confirmBtn.addEventListener('click', function () {
            if (!targetForm) return;
            const reasonField = targetForm.querySelector('input[name="rejectionReason"]');
            if (reasonField) {
                reasonField.value = inputEl.value.trim();
            }
            const formToSubmit = targetForm;
            formToSubmit.dataset.confirmed = 'true';
            close();
            formToSubmit.submit();
        });
        modal.addEventListener('click', function (e) {
            if (e.target === modal) close();
        });
    }

    function readJsonScript(id) {
        const node = document.getElementById(id);
        if (!node || !node.textContent) return null;
        try {
            return JSON.parse(node.textContent);
        } catch (e) {
            return null;
        }
    }

    function readChartData(canvas, scriptId) {
        const attr = canvas && canvas.getAttribute('data-series');
        if (attr) {
            try { return JSON.parse(attr); } catch (e) { return null; }
        }
        return readJsonScript(scriptId);
    }

    function initCharts() {
        if (typeof window.Chart === 'undefined') return;

        const animDuration = prefersReducedMotion ? 0 : 450;
        const gridColor = 'rgba(255, 255, 255, 0.07)';
        const tickColor = '#a1abb8';

        // 1. Dashboard 14-day Trend Chart
        const dashCanvas = document.getElementById('dashboardWeeklyChart');
        const dashData = readChartData(dashCanvas, 'weeklyTrendsData');
        if (dashCanvas && Array.isArray(dashData) && dashData.length > 0) {
            new window.Chart(dashCanvas.getContext('2d'), {
                type: 'bar',
                data: {
                    labels: dashData.map(function (d) { return d.date; }),
                    datasets: [
                        {
                            label: 'Active Minutes',
                            data: dashData.map(function (d) { return d.minutes; }),
                            backgroundColor: 'rgba(210, 255, 45, 0.85)',
                            borderRadius: 6,
                            yAxisID: 'y'
                        },
                        {
                            label: 'Calories (kcal)',
                            data: dashData.map(function (d) { return d.calories; }),
                            type: 'line',
                            borderColor: '#38bdf8',
                            backgroundColor: '#38bdf8',
                            tension: 0.25,
                            yAxisID: 'y1'
                        }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    animation: { duration: animDuration },
                    plugins: { legend: { labels: { color: '#f3f5f8' } } },
                    scales: {
                        x: { ticks: { color: tickColor }, grid: { color: gridColor } },
                        y: { position: 'left', ticks: { color: tickColor }, grid: { color: gridColor } },
                        y1: { position: 'right', ticks: { color: tickColor }, grid: { drawOnChartArea: false } }
                    }
                }
            });
        }

        // 2. Progress Analytics 28-day Chart
        const dailyCanvas = document.getElementById('dailyVolumeChart');
        const dailyTrends = readChartData(dailyCanvas, 'dailyTrendsData');
        if (dailyCanvas && Array.isArray(dailyTrends) && dailyTrends.length > 0) {
            new window.Chart(dailyCanvas.getContext('2d'), {
                type: 'bar',
                data: {
                    labels: dailyTrends.map(function (d) { return d.date; }),
                    datasets: [
                        {
                            label: 'Duration (min)',
                            data: dailyTrends.map(function (d) { return d.minutes; }),
                            backgroundColor: 'rgba(210, 255, 45, 0.85)',
                            borderRadius: 6,
                            yAxisID: 'y'
                        },
                        {
                            label: 'Calories (kcal)',
                            data: dailyTrends.map(function (d) { return d.calories; }),
                            type: 'line',
                            borderColor: '#38bdf8',
                            backgroundColor: '#38bdf8',
                            tension: 0.25,
                            yAxisID: 'y1'
                        }
                    ]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    animation: { duration: animDuration },
                    plugins: { legend: { labels: { color: '#f3f5f8' } } },
                    scales: {
                        x: { ticks: { color: tickColor }, grid: { color: gridColor } },
                        y: { position: 'left', ticks: { color: tickColor }, grid: { color: gridColor }, title: { display: true, text: 'Minutes', color: tickColor } },
                        y1: { position: 'right', ticks: { color: tickColor }, grid: { drawOnChartArea: false }, title: { display: true, text: 'Calories', color: tickColor } }
                    }
                }
            });
        }

        // 3. Intensity Doughnut Chart
        const intensityCanvas = document.getElementById('intensityDoughnutChart');
        const intensityDist = readChartData(intensityCanvas, 'intensityDistData');
        if (intensityCanvas && Array.isArray(intensityDist) && intensityDist.length > 0) {
            const palette = {
                LOW: '#22c55e',
                MEDIUM: '#38bdf8',
                HIGH: '#f59e0b',
                EXTREME: '#fb7185'
            };
            const labels = intensityDist.map(function (i) { return i.intensity; });
            new window.Chart(intensityCanvas.getContext('2d'), {
                type: 'doughnut',
                data: {
                    labels: labels,
                    datasets: [{
                        data: intensityDist.map(function (i) { return i.count; }),
                        backgroundColor: labels.map(function (l) { return palette[l] || '#94a3b8'; }),
                        borderColor: '#131820',
                        borderWidth: 2
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    animation: { duration: animDuration },
                    plugins: { legend: { position: 'bottom', labels: { color: '#f3f5f8' } } }
                }
            });
        }

        // 4. Admin Platform Entities Overview Chart
        const adminCanvas = document.getElementById('adminOverviewChart');
        const adminData = readChartData(adminCanvas, 'adminOverviewData');
        if (adminCanvas && Array.isArray(adminData) && adminData.length > 0) {
            new window.Chart(adminCanvas.getContext('2d'), {
                type: 'bar',
                data: {
                    labels: adminData.map(function (d) { return d.label; }),
                    datasets: [{
                        label: 'Platform Count',
                        data: adminData.map(function (d) { return d.value; }),
                        backgroundColor: [
                            'rgba(210, 255, 45, 0.85)',
                            'rgba(34, 197, 94, 0.85)',
                            'rgba(56, 189, 248, 0.85)',
                            'rgba(245, 158, 11, 0.85)',
                            'rgba(251, 113, 133, 0.85)',
                            'rgba(148, 163, 184, 0.85)'
                        ],
                        borderRadius: 6
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    animation: { duration: animDuration },
                    plugins: { legend: { display: false } },
                    scales: {
                        x: { ticks: { color: tickColor }, grid: { color: gridColor } },
                        y: { beginAtZero: true, ticks: { color: tickColor, precision: 0 }, grid: { color: gridColor } }
                    }
                }
            });
        }
    }
}());

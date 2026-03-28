/**
 * charts.js — SmartSpend dashboard bar chart
 *
 * Uses Chart.js (loaded from CDN in dashboard.html).
 * The monthly data is passed from Thymeleaf as a JS array via the HTML template.
 *
 * This file contains utility functions called from the dashboard HTML page.
 */

/**
 * Renders the monthly spending bar chart.
 *
 * @param {string} canvasId - The ID of the <canvas> element
 * @param {string[]} labels  - Month labels e.g. ["Oct 2024", "Nov 2024", ...]
 * @param {number[]} data    - Spending totals in ₹ for each month
 */
function renderMonthlyChart(canvasId, labels, data) {
    const ctx = document.getElementById(canvasId);
    if (!ctx) return;

    new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [{
                label: 'Monthly Spending (₹)',
                data: data,
                backgroundColor: 'rgba(37, 99, 235, 0.15)',
                borderColor: 'rgba(37, 99, 235, 0.8)',
                borderWidth: 2,
                borderRadius: 6,
                borderSkipped: false,
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { display: false },
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return ' ₹' + context.parsed.y.toLocaleString('en-IN', {
                                minimumFractionDigits: 2,
                                maximumFractionDigits: 2
                            });
                        }
                    }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    grid: { color: 'rgba(0,0,0,0.05)' },
                    ticks: {
                        callback: function(value) {
                            if (value >= 1000) return '₹' + (value/1000).toFixed(0) + 'k';
                            return '₹' + value;
                        },
                        font: { size: 11 }
                    }
                },
                x: {
                    grid: { display: false },
                    ticks: { font: { size: 11 } }
                }
            }
        }
    });
}

/**
 * Auto-dismiss flash alerts after 4 seconds.
 */
document.addEventListener('DOMContentLoaded', function () {
    const alerts = document.querySelectorAll('.alert[data-auto-dismiss]');
    alerts.forEach(function (alert) {
        setTimeout(function () {
            alert.style.transition = 'opacity 0.5s';
            alert.style.opacity = '0';
            setTimeout(() => alert.remove(), 500);
        }, 4000);
    });
});

/**
 * Confirm dialog for delete actions.
 * Call this from onclick on delete buttons.
 */
function confirmDelete(message) {
    return confirm(message || 'Are you sure you want to delete this?');
}

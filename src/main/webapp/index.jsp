<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="theme-color" content="#0c0f14">
    <meta name="description" content="PulseFit — Precision workout tracking, goal analytics, community challenges, and rule-based training insights.">
    <title>PulseFit — Precision Fitness Tracking</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body>
<a class="skip-link" href="#main-content">Skip to main content</a>

<header class="landing-nav">
    <div class="landing-nav-inner">
        <a class="brand-lockup" href="${pageContext.request.contextPath}/" aria-label="PulseFit home">
            <span class="brand-badge">PF</span>
            <span>PulseFit</span>
        </a>

        <nav class="landing-links" aria-label="Primary sections">
            <a href="#features">Features</a>
            <a href="#workflow">Workflow</a>
            <a href="#guidance">Guidance</a>
        </nav>

        <div class="action-row landing-nav-actions">
            <c:choose>
                <c:when test="${not empty sessionScope.currentUser}">
                    <a href="${pageContext.request.contextPath}${sessionScope.currentUser.admin ? '/admin/dashboard' : '/dashboard'}"
                       class="btn btn-primary btn-sm">Dashboard</a>
                    <form action="${pageContext.request.contextPath}/logout" method="POST">
                        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                        <button type="submit" class="btn btn-secondary btn-sm">Sign Out</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/login" class="btn btn-secondary btn-sm">Sign In</a>
                    <a href="${pageContext.request.contextPath}/register" class="btn btn-primary btn-sm">Create Account</a>
                </c:otherwise>
            </c:choose>
            <button type="button"
                    id="landingMenuToggle"
                    class="mobile-menu-toggle landing-menu-toggle"
                    aria-label="Open section navigation"
                    aria-expanded="false"
                    aria-controls="landingMobileMenu">&#9776;</button>
        </div>
    </div>

    <nav id="landingMobileMenu" class="landing-mobile-menu" aria-label="Mobile sections" hidden>
        <a href="#features">Features</a>
        <a href="#workflow">Workflow</a>
        <a href="#guidance">Guidance</a>
    </nav>
</header>

<main id="main-content">
    <section class="landing-section hero-grid">
        <div class="reveal">
            <div class="hero-kicker">
                <span class="hero-kicker-dot" aria-hidden="true"></span>
                <span>Discipline Measured Clearly</span>
            </div>
            <h1 class="hero-headline">
                Train with intent.<br>
                See every <span class="accent">session add up.</span>
            </h1>
            <p class="hero-copy">
                PulseFit unites structured workout logging, goal milestones, community challenges, and transparent rule-based recovery insights inside a focused dark-graphite workspace.
            </p>
            <div class="action-row">
                <c:choose>
                    <c:when test="${not empty sessionScope.currentUser}">
                        <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-primary btn-lg">Open Member Dashboard</a>
                    </c:when>
                    <c:otherwise>
                        <a href="${pageContext.request.contextPath}/register" class="btn btn-primary btn-lg">Start Free Account</a>
                        <a href="${pageContext.request.contextPath}/login" class="btn btn-secondary btn-lg">Sign In</a>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>

        <div class="hero-visual reveal" aria-label="PulseFit system capabilities preview">
            <div class="pulse-telemetry">
                <div class="pulse-row">
                    <div>
                        <strong>Workout &amp; Calorie Engine</strong>
                        <span>MET-calibrated estimation across 8 training categories</span>
                    </div>
                    <span class="badge badge-lime">Tracked</span>
                </div>

                <svg class="hero-svg-wave" viewBox="0 0 420 96" role="img" aria-label="Training cadence waveform">
                    <path class="hero-svg-line" d="M 8 68 L 58 68 L 78 52 L 96 76 L 122 24 L 146 82 L 172 48 L 204 54 L 236 16 L 262 78 L 292 42 L 330 58 L 368 32 L 412 46"/>
                </svg>

                <div class="pulse-row">
                    <div>
                        <strong>Atomic Goal Synchronization</strong>
                        <span>Every logged session updates active goals &amp; challenges</span>
                    </div>
                    <span class="badge badge-active">Synced</span>
                </div>

                <div class="pulse-row">
                    <div>
                        <strong>Role-Based Governance</strong>
                        <span>Separate member workspace &amp; audited admin console</span>
                    </div>
                    <span class="badge badge-medium">Protected</span>
                </div>
            </div>
        </div>
    </section>

    <section id="features" class="landing-section">
        <div class="page-head reveal">
            <div>
                <div class="stat-label" style="color: var(--lime);">Core Capabilities</div>
                <h2>Every module built for real training workflows.</h2>
            </div>
        </div>

        <div class="feature-grid-cinematic">
            <article class="card card-interactive reveal">
                <div class="feature-index">01 / LOGGING</div>
                <h3>Workout Tracking &amp; Search</h3>
                <p class="page-head-sub">Log sessions with activity type, intensity, duration, calories, and notes. Search, filter by date or category, sort, and paginate history cleanly.</p>
            </article>
            <article class="card card-interactive reveal">
                <div class="feature-index">02 / ANALYTICS</div>
                <h3>Visual Progress Charts</h3>
                <p class="page-head-sub">Inspect 14-day and 28-day duration/calorie trends, intensity distribution doughnuts, consistency scoring, and category breakdowns.</p>
            </article>
            <article class="card card-interactive reveal">
                <div class="feature-index">03 / GOALS</div>
                <h3>Milestone Goal Tracking</h3>
                <p class="page-head-sub">Create measurable targets for workout count, active minutes, calories burned, or target weight with automatic and manual progress updates.</p>
            </article>
            <article class="card card-interactive reveal" id="workflow">
                <div class="feature-index">04 / COMMUNITY</div>
                <h3>Structured Challenges</h3>
                <p class="page-head-sub">Enroll in time-bounded community challenges, earn completion badges automatically as you train, and review participation history.</p>
            </article>
            <article class="card card-interactive reveal" id="guidance">
                <div class="feature-index">05 / INSIGHTS</div>
                <h3>Rule-Based Guidance</h3>
                <p class="page-head-sub">Transparent deterministic rules highlight recovery spacing, weekly minute volume, and upcoming goal deadlines—without unverified medical claims.</p>
            </article>
            <article class="card card-interactive reveal">
                <div class="feature-index">06 / SECURITY</div>
                <h3>Admin &amp; Audit Console</h3>
                <p class="page-head-sub">Manage member roles and status, moderate community fitness articles, configure platform limits, and inspect asynchronous audit trails.</p>
            </article>
        </div>
    </section>

    <section class="landing-section">
        <div class="cta-panel reveal">
            <h2>Ready to build lasting training consistency?</h2>
            <p>Create your PulseFit member profile to begin logging workouts, setting personal targets, and tracking measurable momentum.</p>
            <div class="action-row" style="justify-content: center;">
                <a href="${pageContext.request.contextPath}/register" class="btn btn-primary btn-lg">Create Free Account</a>
                <a href="${pageContext.request.contextPath}/login" class="btn btn-secondary btn-lg">Sign In</a>
            </div>
        </div>
    </section>
</main>

<footer class="site-footer">
    <div class="site-footer-inner">
        <span>PulseFit &middot; Team General Coders</span>
        <span>Java 17 &middot; Jakarta Servlet 6.0 &middot; JSP 3.1 &middot; HikariCP</span>
    </div>
</footer>

<script src="${pageContext.request.contextPath}/assets/js/app.js"></script>
</body>
</html>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <meta name="theme-color" content="#f5f5f2">
  <meta name="description" content="PulseFit — a considered space to track training, build consistency and understand your progress.">
  <title>PulseFit — Make progress visible</title>
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;600;700&family=Manrope:wght@400;500;600;700;800&display=swap" rel="stylesheet">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="landing-page">
  <header class="site-nav">
    <a class="site-brand" href="${pageContext.request.contextPath}/" aria-label="PulseFit home">
      <span class="brand-mark">p<span>.</span></span><span>pulsefit</span>
    </a>
    <nav class="site-links" aria-label="Main navigation">
      <a href="#approach">Approach</a><a href="#features">Features</a><a href="#platform">Platform</a>
    </nav>
    <div class="site-actions">
      <c:choose>
        <c:when test="${not empty sessionScope.currentUser}">
          <a class="nav-login" href="${pageContext.request.contextPath}/dashboard">Dashboard <span>↗</span></a>
          <a class="button button-dark" href="${pageContext.request.contextPath}/logout">Sign out</a>
        </c:when>
        <c:otherwise>
          <a class="nav-login" href="${pageContext.request.contextPath}/login">Log in</a>
          <a class="button button-dark" href="${pageContext.request.contextPath}/register">Get started <span>↗</span></a>
        </c:otherwise>
      </c:choose>
    </div>
  </header>

  <main>
    <section class="hero-shell">
      <div class="hero-copy reveal">
        <div class="eyebrow"><span class="eyebrow-dot"></span> YOUR TRAINING, IN CLEAR FOCUS</div>
        <h1>Progress looks<br>good <em>on you.</em></h1>
        <p class="hero-description">A calmer way to understand your training. Build consistency, follow your goals, and see the work add up — one session at a time.</p>
        <div class="hero-buttons">
          <a class="button button-dark button-large" href="${pageContext.request.contextPath}/register">Start your journey <span>↗</span></a>
          <a class="text-link" href="#features">Explore the platform <span>↓</span></a>
        </div>
        <div class="hero-proof"><div class="avatar-stack"><i>F</i><i>M</i><i>A</i></div><span>Built for steady progress<br><strong>Not overnight promises.</strong></span></div>
      </div>
      <div class="hero-art reveal reveal-delay">
        <div class="art-orbit orbit-one"></div><div class="art-orbit orbit-two"></div>
        <div class="art-glow"></div>
        <div class="hero-photo"><img src="https://images.unsplash.com/photo-1534438327276-14e5300c3a48?auto=format&fit=crop&w=1200&q=85" alt="Sunlit modern training studio"></div>
        <div class="floating-note note-top"><span class="note-icon">↗</span><span><small>THE LONG GAME</small><strong>Consistency wins.</strong></span></div>
        <div class="floating-note note-bottom"><div class="mini-bars"><i></i><i></i><i></i><i></i><i></i><i></i><i></i></div><span><small>YOUR ROUTINE</small><strong>One day at a time</strong></span></div>
        <div class="art-index">01 / 04 <span>—</span> FIND YOUR RHYTHM</div>
      </div>
      <div class="hero-side-label">MOVE WITH INTENTION · STAY WITH IT ·</div>
    </section>

    <section class="ticker" aria-label="Platform principles"><div class="ticker-track"><span>TRAIN WITH INTENTION</span><b>✳</b><span>MEASURE WHAT MATTERS</span><b>✳</b><span>MAKE IT A PRACTICE</span><b>✳</b><span>TRAIN WITH INTENTION</span><b>✳</b><span>MEASURE WHAT MATTERS</span><b>✳</b></div></section>

    <section class="intro-section section-wrap" id="approach">
      <div class="section-kicker">01 — A BETTER RELATIONSHIP WITH PROGRESS</div>
      <div class="intro-grid"><h2>Less noise.<br><em>More momentum.</em></h2><div class="intro-copy"><p>Fitness is personal. Your tracking should be, too. PulseFit brings your workouts, goals and training patterns into one focused space — so you can make thoughtful decisions about what comes next.</p><a class="underlined-link" href="${pageContext.request.contextPath}/register">Make room for progress <span>↗</span></a></div></div>
    </section>

    <section class="feature-section" id="features">
      <div class="section-wrap">
        <div class="feature-heading"><div><div class="section-kicker">02 — THE TOOLKIT</div><h2>Everything in rhythm.</h2></div><p>Simple tools. Useful signals.<br>A clearer view of your effort.</p></div>
        <div class="feature-grid-premium">
          <article class="feature-card feature-wide"><div class="feature-number">01 / TRACK</div><div class="feature-visual workout-visual"><div class="visual-ring"></div><div class="visual-caption">SHOW UP<br><strong>Log the work.</strong></div><span class="visual-chip">WORKOUT LOG</span></div><h3>Your training, remembered.</h3><p>Record activities, duration and intensity. Keep your history organised and easy to revisit.</p></article>
          <article class="feature-card"><div class="feature-number">02 / UNDERSTAND</div><div class="chart-visual"><div class="chart-topline"><span>WEEKLY ACTIVITY</span><b>↗</b></div><div class="chart-bars"><i style="height:38%"></i><i style="height:62%"></i><i style="height:47%"></i><i style="height:82%"></i><i style="height:58%"></i><i style="height:94%"></i><i style="height:70%"></i></div><div class="chart-days"><span>M</span><span>T</span><span>W</span><span>T</span><span>F</span><span>S</span><span>S</span></div></div><h3>See the bigger picture.</h3><p>Turn your activity history into helpful patterns, summaries and progress insights.</p></article>
          <article class="feature-card"><div class="feature-number">03 / COMMIT</div><div class="goal-visual"><div class="goal-circle"><div><strong>72<span>%</span></strong><small>IN MOTION</small></div></div><div class="goal-lines"><i></i><i></i><i></i></div></div><h3>Give your goals direction.</h3><p>Set measurable targets, follow milestones and keep your next step in view.</p></article>
          <article class="feature-card feature-wide feature-community"><div class="feature-number">04 / CONNECT</div><div class="community-visual"><div class="community-orb orb-a"></div><div class="community-orb orb-b"></div><div class="community-orb orb-c"></div><span>BETTER, TOGETHER.</span></div><h3>A little shared momentum.</h3><p>Join community challenges, work toward milestones and celebrate consistency together.</p></article>
        </div>
      </div>
    </section>

    <section class="platform-section section-wrap" id="platform">
      <div class="platform-panel"><div class="platform-copy"><div class="section-kicker">03 — YOUR SPACE TO GROW</div><h2>A dashboard that<br><em>keeps it clear.</em></h2><p>Bring your latest sessions, active goals and useful recommendations together. No clutter, just the information that helps you keep moving.</p><a class="button button-light button-large" href="${pageContext.request.contextPath}/register">Explore your dashboard <span>↗</span></a></div><div class="dashboard-preview"><div class="preview-top"><span class="preview-brand"><i>p.</i> pulsefit</span><span class="preview-pill">YOUR OVERVIEW</span></div><div class="preview-greeting">Good things take practice.<small>HERE'S YOUR SNAPSHOT</small></div><div class="preview-stats"><div><small>SESSIONS</small><strong>12</strong><span>this month</span></div><div><small>ACTIVE TIME</small><strong>8.4<span>h</span></strong><span>and counting</span></div><div><small>GOALS</small><strong>03</strong><span>in progress</span></div></div><div class="preview-activity"><div><span>ACTIVITY FLOW</span><b>LAST 7 DAYS</b></div><div class="preview-wave"><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i></div></div><div class="preview-footer"><span><i></i> YOUR PACE. YOUR PROGRESS.</span><span>01 — 07</span></div></div></div>
    </section>

    <section class="closing-section section-wrap"><div class="section-kicker">04 — START WHERE YOU ARE</div><h2>Make today<br><em>count.</em></h2><p>Build a routine that feels like yours. The next step is a good place to begin.</p><a class="button button-dark button-large" href="${pageContext.request.contextPath}/register">Create your free account <span>↗</span></a></section>
  </main>

  <footer class="site-footer"><a class="site-brand" href="${pageContext.request.contextPath}/"><span class="brand-mark">p<span>.</span></span><span>pulsefit</span></a><span>© 2026 PULSEFIT · BUILT FOR THE LONG GAME</span><span>TEAM GENERAL CODERS</span></footer>
  <script>
    (function () {
      var items = document.querySelectorAll('.reveal');
      if (!('IntersectionObserver' in window)) { items.forEach(function (item) { item.classList.add('is-visible'); }); return; }
      var observer = new IntersectionObserver(function (entries) { entries.forEach(function (entry) { if (entry.isIntersecting) { entry.target.classList.add('is-visible'); observer.unobserve(entry.target); } }); }, { threshold: 0.12 });
      items.forEach(function (item) { observer.observe(item); });
      document.querySelectorAll('a[href^="#"]').forEach(function (link) { link.addEventListener('click', function (event) { var target = document.querySelector(link.getAttribute('href')); if (target) { event.preventDefault(); target.scrollIntoView({ behavior: 'smooth', block: 'start' }); } }); });
    }());
  </script>
</body>
</html>
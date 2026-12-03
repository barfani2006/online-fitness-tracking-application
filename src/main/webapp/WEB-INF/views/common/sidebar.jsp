<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<aside id="appSidebar" class="sidebar" aria-label="Member navigation">
    <div class="sidebar-header">
        <a class="brand-lockup" href="${pageContext.request.contextPath}/dashboard">
            <span class="brand-badge">PF</span>
            <span>PulseFit</span>
        </a>
        <button type="button" id="sidebarCloseBtn" class="sidebar-close" aria-label="Close navigation menu">&times;</button>
    </div>

    <nav class="sidebar-nav">
        <a href="${pageContext.request.contextPath}/dashboard"
           class="nav-link ${activeNav == 'dashboard' ? 'active' : ''}">Dashboard</a>
        <a href="${pageContext.request.contextPath}/workouts"
           class="nav-link ${activeNav == 'workouts' ? 'active' : ''}">My Workouts</a>
        <a href="${pageContext.request.contextPath}/workouts/progress"
           class="nav-link ${activeNav == 'progress' ? 'active' : ''}">Progress Analytics</a>
        <a href="${pageContext.request.contextPath}/goals"
           class="nav-link ${activeNav == 'goals' ? 'active' : ''}">Fitness Goals</a>
        <a href="${pageContext.request.contextPath}/challenges"
           class="nav-link ${activeNav == 'challenges' ? 'active' : ''}">Challenges</a>
        <a href="${pageContext.request.contextPath}/recommendations"
           class="nav-link ${activeNav == 'recommendations' ? 'active' : ''}">Insights &amp; Guides</a>
        <a href="${pageContext.request.contextPath}/content/submit"
           class="nav-link ${activeNav == 'content-submit' ? 'active' : ''}">Submit Guide</a>
        <a href="${pageContext.request.contextPath}/profile"
           class="nav-link ${activeNav == 'profile' ? 'active' : ''}">Profile &amp; Health</a>

        <c:if test="${sessionScope.currentUser.admin}">
            <div class="sidebar-section-label">Administration</div>
            <a href="${pageContext.request.contextPath}/admin/dashboard" class="nav-link">Admin Console</a>
        </c:if>
    </nav>

    <div class="sidebar-footer">
        <div class="user-snippet">
            <span class="name"><c:out value="${sessionScope.currentUser.fullName}"/></span>
            <span class="email"><c:out value="${sessionScope.currentUser.email}"/></span>
        </div>
        <form action="${pageContext.request.contextPath}/logout" method="POST">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
            <button type="submit" class="btn btn-secondary btn-sm btn-block">Sign Out</button>
        </form>
    </div>
</aside>

<div class="main-wrapper">
    <header class="top-bar">
        <div class="top-bar-left">
            <button type="button" id="mobileMenuToggle" class="mobile-menu-toggle"
                    aria-label="Open navigation menu" aria-controls="appSidebar" aria-expanded="false">&#9776;</button>
            <div class="top-bar-title"><c:out value="${not empty pageHeading ? pageHeading : 'Dashboard'}"/></div>
        </div>
        <div class="top-bar-meta">
            Member: <strong><c:out value="${sessionScope.currentUser.fullName}"/></strong>
        </div>
    </header>
    <main id="main-content" class="content-body">

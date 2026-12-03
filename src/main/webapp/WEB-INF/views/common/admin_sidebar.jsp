<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<aside id="appSidebar" class="sidebar" aria-label="Administrator navigation">
    <div class="sidebar-header">
        <a class="brand-lockup" href="${pageContext.request.contextPath}/admin/dashboard">
            <span class="brand-badge brand-badge-admin">Admin</span>
            <span>PulseFit Console</span>
        </a>
        <button type="button" id="sidebarCloseBtn" class="sidebar-close" aria-label="Close navigation menu">&times;</button>
    </div>

    <nav class="sidebar-nav">
        <a href="${pageContext.request.contextPath}/admin/dashboard"
           class="nav-link ${activeNav == 'admin-dashboard' ? 'active' : ''}">Overview &amp; Stats</a>
        <a href="${pageContext.request.contextPath}/admin/users"
           class="nav-link ${activeNav == 'admin-users' ? 'active' : ''}">User Management</a>
        <a href="${pageContext.request.contextPath}/admin/content"
           class="nav-link ${activeNav == 'admin-content' ? 'active' : ''}">Content Moderation</a>
        <a href="${pageContext.request.contextPath}/admin/challenges"
           class="nav-link ${activeNav == 'admin-challenges' ? 'active' : ''}">Challenge Management</a>
        <a href="${pageContext.request.contextPath}/admin/settings"
           class="nav-link ${activeNav == 'admin-settings' ? 'active' : ''}">System Settings</a>
        <a href="${pageContext.request.contextPath}/admin/activity"
           class="nav-link ${activeNav == 'admin-activity' ? 'active' : ''}">Audit Logs</a>

        <div class="sidebar-section-label">Member Workspace</div>
        <a href="${pageContext.request.contextPath}/dashboard" class="nav-link">User Dashboard</a>
    </nav>

    <div class="sidebar-footer">
        <div class="user-snippet">
            <span class="name"><c:out value="${sessionScope.currentUser.fullName}"/></span>
            <span class="email" style="color: var(--danger);">Administrator</span>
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
            <div class="top-bar-title"><c:out value="${not empty pageHeading ? pageHeading : 'Administration Console'}"/></div>
        </div>
        <div class="top-bar-meta">
            <span class="badge badge-extreme">Administrator</span>
        </div>
    </header>
    <main id="main-content" class="content-body">

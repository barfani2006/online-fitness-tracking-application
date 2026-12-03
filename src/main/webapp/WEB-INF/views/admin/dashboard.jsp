<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/admin_sidebar.jsp"/>

<div class="page-head">
    <div>
        <h1>Platform Activity &amp; Statistics</h1>
        <p class="page-head-sub">System-wide training metrics, user registrations, and moderation queues.</p>
    </div>
    <div class="action-row">
        <a href="${pageContext.request.contextPath}/admin/users?action=new" class="btn btn-primary btn-sm">+ Create User</a>
        <a href="${pageContext.request.contextPath}/admin/challenges?action=new" class="btn btn-secondary btn-sm">+ New Challenge</a>
    </div>
</div>

<div class="grid-cards">
    <div class="card stat-card">
        <span class="stat-label">Registered Users</span>
        <span class="stat-value"><c:out value="${stats.totalUsers}"/></span>
        <span class="stat-subtext"><c:out value="${stats.activeSessions}"/> active HTTP session(s)</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Workouts Logged</span>
        <span class="stat-value"><c:out value="${stats.totalWorkouts}"/></span>
        <span class="stat-subtext"><c:out value="${stats.totalMinutes}"/> total active minutes</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Energy Expended</span>
        <span class="stat-value"><c:out value="${stats.totalCalories}"/> <span class="stat-unit">kcal</span></span>
        <span class="stat-subtext">Across all member sessions</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Goals &amp; Challenges</span>
        <span class="stat-value"><c:out value="${stats.activeGoals + stats.activeChallenges}"/></span>
        <span class="stat-subtext"><c:out value="${stats.activeGoals}"/> active goals &middot; <c:out value="${stats.completedGoals}"/> completed &middot; <c:out value="${stats.activeChallenges}"/> challenges</span>
    </div>
</div>

<div class="card" style="margin-bottom: 24px;">
    <div class="card-header">
        <h2 class="card-title">Platform Activity &amp; Engagement Breakdown</h2>
        <span class="badge badge-neutral">Live counts</span>
    </div>
    <div class="chart-box">
        <canvas id="adminOverviewChart" data-series="${fn:escapeXml(adminChartJson)}"></canvas>
    </div>
</div>

<c:if test="${stats.pendingContent > 0}">
    <div class="card" style="margin-bottom: 24px; border-left: 3px solid var(--danger); display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px;">
        <div>
            <strong style="color: var(--danger);">Pending Content Review Required</strong>
            <p class="page-head-sub">
                There are <strong><c:out value="${stats.pendingContent}"/></strong> community submission(s) awaiting moderation.
            </p>
        </div>
        <a href="${pageContext.request.contextPath}/admin/content?status=PENDING" class="btn btn-danger btn-sm">Review Queue</a>
    </div>
</c:if>

<div class="grid-2-1">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Recent Member Registrations</h2>
            <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-secondary btn-sm">All Users</a>
        </div>
        <div class="table-responsive">
            <table class="table">
                <thead>
                    <tr>
                        <th>User</th>
                        <th>Role</th>
                        <th>Status</th>
                        <th>Joined</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="u" items="${recentUsers}">
                        <tr>
                            <td>
                                <strong><c:out value="${u.fullName}"/></strong>
                                <div style="font-size: 0.78rem; color: var(--text-muted);"><c:out value="${u.email}"/></div>
                            </td>
                            <td><span class="badge ${u.admin ? 'badge-extreme' : 'badge-medium'}"><c:out value="${u.role}"/></span></td>
                            <td><span class="badge ${u.active ? 'badge-low' : 'badge-expired'}"><c:out value="${u.status}"/></span></td>
                            <td style="font-size: 0.8rem; color: var(--text-secondary);"><c:out value="${u.createdAt}"/></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </div>

    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Administration Shortcuts</h2>
        </div>
        <div style="display: flex; flex-direction: column; gap: 10px;">
            <a href="${pageContext.request.contextPath}/admin/users?action=new" class="btn btn-secondary btn-block" style="justify-content: flex-start;">+ Create User Account</a>
            <a href="${pageContext.request.contextPath}/admin/content?action=new" class="btn btn-secondary btn-block" style="justify-content: flex-start;">+ Publish Fitness Guide</a>
            <a href="${pageContext.request.contextPath}/admin/challenges" class="btn btn-secondary btn-block" style="justify-content: flex-start;">Manage Challenges</a>
            <a href="${pageContext.request.contextPath}/admin/settings" class="btn btn-secondary btn-block" style="justify-content: flex-start;">System Configuration</a>
            <a href="${pageContext.request.contextPath}/admin/activity" class="btn btn-secondary btn-block" style="justify-content: flex-start;">Inspect Audit Logs</a>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

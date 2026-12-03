<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<c:if test="${not empty successMessage}">
    <div class="alert alert-success" role="status"><c:out value="${successMessage}"/></div>
</c:if>
<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="page-head">
    <div>
        <h1>Welcome back, <c:out value="${sessionScope.currentUser.fullName}"/></h1>
        <p class="page-head-sub">Live summary of your training volume, active targets, and weekly momentum.</p>
    </div>
    <div class="action-row">
        <a href="${pageContext.request.contextPath}/workouts?action=new" class="btn btn-primary">+ Log Workout</a>
        <a href="${pageContext.request.contextPath}/goals?action=new" class="btn btn-secondary">+ New Goal</a>
    </div>
</div>

<div class="grid-cards">
    <div class="card stat-card">
        <span class="stat-label">Total Workouts</span>
        <span class="stat-value" data-count-target="${not empty stats.totalCount ? stats.totalCount : 0}">
            <c:out value="${not empty stats.totalCount ? stats.totalCount : 0}"/>
        </span>
        <span class="stat-subtext"><c:out value="${not empty stats.thisWeekCount ? stats.thisWeekCount : 0}"/> logged past 7 days</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Total Active Time</span>
        <span class="stat-value">
            <span data-count-target="${not empty stats.totalMinutes ? stats.totalMinutes : 0}">
                <c:out value="${not empty stats.totalMinutes ? stats.totalMinutes : 0}"/>
            </span>
            <span class="stat-unit">min</span>
        </span>
        <span class="stat-subtext"><c:out value="${not empty stats.thisWeekMinutes ? stats.thisWeekMinutes : 0}"/> min this week</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Calories Burned</span>
        <span class="stat-value">
            <span data-count-target="${not empty stats.totalCalories ? stats.totalCalories : 0}">
                <c:out value="${not empty stats.totalCalories ? stats.totalCalories : 0}"/>
            </span>
            <span class="stat-unit">kcal</span>
        </span>
        <span class="stat-subtext"><c:out value="${not empty stats.thisWeekCalories ? stats.thisWeekCalories : 0}"/> kcal this week</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Average Session</span>
        <span class="stat-value">
            <span data-count-target="${not empty stats.avgDuration ? stats.avgDuration : 0}">
                <c:out value="${not empty stats.avgDuration ? stats.avgDuration : 0}"/>
            </span>
            <span class="stat-unit">min</span>
        </span>
        <span class="stat-subtext">Level: <strong><c:out value="${sessionScope.currentUser.fitnessLevel.displayName}"/></strong></span>
    </div>
</div>

<!-- Weekly Activity Trend Chart -->
<div class="card" style="margin-bottom: 24px;">
    <div class="card-header">
        <h2 class="card-title">14-Day Training Activity</h2>
        <a href="${pageContext.request.contextPath}/workouts/progress" class="btn btn-secondary btn-sm">Full Analytics</a>
    </div>
    <c:choose>
        <c:when test="${empty weeklyTrendsJson || weeklyTrendsJson == '[]'}">
            <div class="empty-state" style="padding: 26px 16px;">
                <p>Log workouts to unlock your 14-day duration and calorie trend chart.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="chart-box">
                <canvas id="dashboardWeeklyChart" data-series="${fn:escapeXml(weeklyTrendsJson)}"></canvas>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<c:if test="${not empty recommendations}">
    <div class="card" style="margin-bottom: 24px; border-left: 3px solid var(--lime);">
        <div class="card-header" style="margin-bottom: 8px;">
            <h2 class="card-title">Rule-Based Training Signal</h2>
            <a href="${pageContext.request.contextPath}/recommendations" class="btn btn-secondary btn-sm">All Insights</a>
        </div>
        <p style="font-size: 0.92rem; color: var(--text-primary); margin-bottom: 10px;">
            <strong><c:out value="${recommendations[0].title}"/>:</strong>
            <span style="color: var(--text-secondary);"><c:out value="${recommendations[0].advice}"/></span>
        </p>
        <div style="font-size: 0.78rem; color: var(--text-muted);">
            <c:out value="${recommendations[0].disclaimer}"/>
        </div>
    </div>
</c:if>

<div class="grid-2-1">
    <!-- Recent Workouts -->
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Recent Workouts</h2>
            <a href="${pageContext.request.contextPath}/workouts" class="btn btn-secondary btn-sm">View All</a>
        </div>
        <c:choose>
            <c:when test="${empty recentWorkouts}">
                <div class="empty-state">
                    <h3>No workouts logged yet</h3>
                    <p style="margin-bottom: 16px;">Record your first session to begin tracking active minutes, calories, and goal progress.</p>
                    <a href="${pageContext.request.contextPath}/workouts?action=new" class="btn btn-primary btn-sm">+ Log First Workout</a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-responsive">
                    <table class="table">
                        <thead>
                            <tr>
                                <th>Date</th>
                                <th>Activity</th>
                                <th>Duration</th>
                                <th>Calories</th>
                                <th>Intensity</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="w" items="${recentWorkouts}">
                                <tr>
                                    <td><c:out value="${w.workoutDate}"/></td>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/workouts?action=view&id=${w.id}">
                                            <strong><c:out value="${w.activityName}"/></strong>
                                        </a>
                                        <div style="font-size: 0.78rem; color: var(--text-muted);">
                                            <c:out value="${not empty w.categoryName ? w.categoryName : 'General'}"/>
                                        </div>
                                    </td>
                                    <td><c:out value="${w.durationMinutes}"/> min</td>
                                    <td><c:out value="${w.caloriesBurned}"/> kcal</td>
                                    <td>
                                        <span class="badge badge-${fn:toLowerCase(w.intensity.name())}">
                                            <c:out value="${w.intensity.displayName}"/>
                                        </span>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <!-- Goals & Challenges Sidebar -->
    <div style="display: flex; flex-direction: column; gap: 20px;">
        <div class="card">
            <div class="card-header">
                <h2 class="card-title">Active Goals</h2>
                <a href="${pageContext.request.contextPath}/goals" class="btn btn-secondary btn-sm">Manage</a>
            </div>
            <c:choose>
                <c:when test="${empty activeGoals}">
                    <div class="empty-state" style="padding: 18px 8px;">
                        <p style="margin-bottom: 10px;">No active targets set.</p>
                        <a href="${pageContext.request.contextPath}/goals?action=new" class="btn btn-primary btn-sm">+ Create Goal</a>
                    </div>
                </c:when>
                <c:otherwise>
                    <c:forEach var="g" items="${activeGoals}">
                        <div style="margin-bottom: 14px; padding-bottom: 12px; border-bottom: 1px solid var(--border-subtle);">
                            <div style="display: flex; justify-content: space-between; gap: 8px; font-size: 0.86rem; font-weight: 600;">
                                <span><c:out value="${g.title}"/></span>
                                <span style="color: var(--lime); white-space: nowrap;">
                                    <c:out value="${g.currentValue}"/> / <c:out value="${g.targetValue}"/> <c:out value="${g.unit}"/>
                                </span>
                            </div>
                            <div class="progress-container">
                                <div class="progress-bar" style="width: ${g.progressPercentage}%;"></div>
                            </div>
                            <div style="display: flex; justify-content: space-between; font-size: 0.76rem; color: var(--text-muted);">
                                <span><c:out value="${g.progressPercentage}"/>% complete</span>
                                <span>Due <c:out value="${g.targetDate}"/></span>
                            </div>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>

        <div class="card">
            <div class="card-header">
                <h2 class="card-title">Active Challenges</h2>
                <a href="${pageContext.request.contextPath}/challenges" class="btn btn-secondary btn-sm">Browse</a>
            </div>
            <c:choose>
                <c:when test="${empty activeChallenges}">
                    <div class="empty-state" style="padding: 18px 8px;">
                        <p style="margin-bottom: 10px;">Not enrolled in any challenge.</p>
                        <a href="${pageContext.request.contextPath}/challenges" class="btn btn-secondary btn-sm">Explore Challenges</a>
                    </div>
                </c:when>
                <c:otherwise>
                    <c:forEach var="c" items="${activeChallenges}">
                        <div style="margin-bottom: 14px;">
                            <div style="font-size: 0.88rem; font-weight: 600;"><c:out value="${c.challengeTitle}"/></div>
                            <div style="font-size: 0.78rem; color: var(--text-secondary); margin: 4px 0;">
                                Badge: <strong><c:out value="${c.badgeName}"/></strong>
                                (<c:out value="${c.currentProgress}"/> / <c:out value="${c.targetGoal}"/> <c:out value="${c.targetMetric.unit}"/>)
                            </div>
                            <div class="progress-container">
                                <div class="progress-bar progress-bar-info" style="width: ${c.progressPercentage}%;"></div>
                            </div>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

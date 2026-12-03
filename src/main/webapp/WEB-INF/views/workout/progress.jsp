<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<div class="page-head">
    <div>
        <h1>Progress Analytics</h1>
        <p class="page-head-sub">Historical metrics and distribution computed from your logged workouts.</p>
    </div>
    <a href="${pageContext.request.contextPath}/workouts?action=new" class="btn btn-primary btn-sm">+ Log Workout</a>
</div>

<div class="grid-cards">
    <div class="card stat-card">
        <span class="stat-label">Past 7 Days Time</span>
        <span class="stat-value"><c:out value="${progress.thisWeekMinutes}"/> <span class="stat-unit">min</span></span>
        <span class="stat-subtext"><c:out value="${progress.thisWeekCount}"/> sessions completed</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Past 7 Days Calories</span>
        <span class="stat-value"><c:out value="${progress.thisWeekCalories}"/> <span class="stat-unit">kcal</span></span>
        <span class="stat-subtext">Active energy expended</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Weekly Consistency</span>
        <span class="stat-value"><c:out value="${progress.consistencyScore}"/>%</span>
        <span class="stat-subtext">Target: 4 sessions / week</span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">All-Time Average</span>
        <span class="stat-value"><c:out value="${progress.averageDurationMinutes}"/> <span class="stat-unit">min</span></span>
        <span class="stat-subtext">Per recorded workout</span>
    </div>
</div>

<div class="grid-2-1">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Daily Active Minutes &amp; Calories (Past 28 Days)</h2>
        </div>
        <c:choose>
            <c:when test="${empty dailyTrendsJson || dailyTrendsJson == '[]'}">
                <div class="empty-state">
                    <p>No activity logged within the past 28 days to graph.</p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="chart-box">
                    <canvas id="dailyVolumeChart" data-series="${fn:escapeXml(dailyTrendsJson)}"></canvas>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Intensity Distribution</h2>
        </div>
        <c:choose>
            <c:when test="${empty intensityDistJson || intensityDistJson == '[]'}">
                <div class="empty-state">
                    <p>No intensity records available yet.</p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="chart-box">
                    <canvas id="intensityDoughnutChart" data-series="${fn:escapeXml(intensityDistJson)}"></canvas>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Category Breakdown</h2>
    </div>
    <c:choose>
        <c:when test="${empty progress.categoryDistribution}">
            <div class="empty-state">
                <p>No categorized workout history found yet.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive">
                <table class="table">
                    <thead>
                        <tr>
                            <th>Category</th>
                            <th>Workouts Logged</th>
                            <th>Total Duration</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="cat" items="${progress.categoryDistribution}">
                            <tr>
                                <td><strong><c:out value="${cat.category}"/></strong></td>
                                <td><c:out value="${cat.count}"/> sessions</td>
                                <td><c:out value="${cat.minutes}"/> minutes</td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

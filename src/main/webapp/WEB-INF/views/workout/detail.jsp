<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<div class="page-head">
    <div>
        <h1><c:out value="${workout.activityName}"/></h1>
        <p class="page-head-sub">Logged on <c:out value="${workout.workoutDate}"/></p>
    </div>
    <div class="action-row">
        <a href="${pageContext.request.contextPath}/workouts" class="btn btn-secondary btn-sm">&larr; Back to History</a>
        <a href="${pageContext.request.contextPath}/workouts?action=edit&id=${workout.id}" class="btn btn-primary btn-sm">Edit Session</a>
    </div>
</div>

<div class="grid-cards">
    <div class="card stat-card">
        <span class="stat-label">Category</span>
        <span class="stat-value" style="font-size: 1.3rem;"><c:out value="${not empty workout.categoryName ? workout.categoryName : 'General'}"/></span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Duration</span>
        <span class="stat-value"><c:out value="${workout.durationMinutes}"/> <span class="stat-unit">min</span></span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Calories Burned</span>
        <span class="stat-value"><c:out value="${workout.caloriesBurned}"/> <span class="stat-unit">kcal</span></span>
    </div>
    <div class="card stat-card">
        <span class="stat-label">Intensity</span>
        <div style="margin-top: 6px;">
            <span class="badge badge-${fn:toLowerCase(workout.intensity.name())}">
                <c:out value="${workout.intensity.displayName}"/>
            </span>
        </div>
    </div>
</div>

<div class="card">
    <div class="card-header">
        <h2 class="card-title">Session Notes</h2>
    </div>
    <p style="color: var(--text-secondary); white-space: pre-line;">
        <c:out value="${not empty workout.notes ? workout.notes : 'No notes recorded for this workout.'}"/>
    </p>
    <div class="form-actions" style="border-top: 1px solid var(--border-subtle); padding-top: 16px;">
        <form action="${pageContext.request.contextPath}/workouts" method="POST"
              data-confirm="Delete this workout session permanently?">
            <input type="hidden" name="action" value="delete">
            <input type="hidden" name="id" value="${workout.id}">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
            <button type="submit" class="btn btn-danger btn-sm">Delete Session</button>
        </form>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

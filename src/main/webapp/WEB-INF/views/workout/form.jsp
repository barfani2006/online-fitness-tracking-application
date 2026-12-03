<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="card" style="max-width: 700px; margin: 0 auto;">
    <div class="card-header">
        <h1 style="font-size: 1.25rem;"><c:out value="${isEdit ? 'Edit Workout Record' : 'Record New Workout'}"/></h1>
        <a href="${pageContext.request.contextPath}/workouts" class="btn btn-secondary btn-sm">Cancel</a>
    </div>

    <form action="${pageContext.request.contextPath}/workouts" method="POST">
        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
        <c:if test="${isEdit}">
            <input type="hidden" name="id" value="${workout.id}">
        </c:if>

        <div class="form-group">
            <label for="activityName" class="form-label">Activity / Exercise Name *</label>
            <input type="text" id="activityName" name="activityName" class="form-control"
                   placeholder="e.g. Morning 5K Run, Upper Body Strength"
                   value="${fn:escapeXml(isEdit ? workout.activityName : param.activityName)}" maxlength="100" required>
        </div>

        <div class="form-row">
            <div class="form-group">
                <label for="categoryId" class="form-label">Category</label>
                <select id="categoryId" name="categoryId" class="form-select">
                    <option value="" data-met="6.0">Select Category</option>
                    <c:forEach var="c" items="${categories}">
                        <option value="${c.id}" data-met="${c.metValue}" ${(isEdit && workout.categoryId == c.id) ? 'selected' : ''}>
                            <c:out value="${c.name}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="form-group">
                <label for="workoutDate" class="form-label">Date *</label>
                <input type="date" id="workoutDate" name="workoutDate" class="form-control"
                       max="${todayDate}" value="${fn:escapeXml(isEdit ? workout.workoutDate : todayDate)}" required>
            </div>
        </div>

        <div class="form-row">
            <div class="form-group">
                <label for="durationMinutes" class="form-label">Duration (Minutes) *</label>
                <input type="number" id="durationMinutes" name="durationMinutes" class="form-control"
                       min="1" max="${not empty maxDuration ? maxDuration : 720}" placeholder="e.g. 45"
                       value="${fn:escapeXml(isEdit ? workout.durationMinutes : param.durationMinutes)}" required>
            </div>
            <div class="form-group">
                <label for="intensity" class="form-label">Intensity Level *</label>
                <select id="intensity" name="intensity" class="form-select" required>
                    <c:forEach var="inten" items="${intensities}">
                        <option value="${fn:escapeXml(inten.name())}"
                                ${(isEdit && workout.intensity == inten) ? 'selected' : (!isEdit && inten.name() == 'MEDIUM' ? 'selected' : '')}>
                            <c:out value="${inten.displayName}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>
        </div>

        <div class="form-group">
            <label for="caloriesBurned" class="form-label">Calories Burned (kcal) <span class="form-text" style="display: inline;">(Auto-estimated from category &amp; duration if blank)</span></label>
            <input type="number" id="caloriesBurned" name="caloriesBurned" class="form-control"
                   min="0" max="10000" placeholder="Auto-calculated if left blank"
                   value="${fn:escapeXml(isEdit ? workout.caloriesBurned : param.caloriesBurned)}">
        </div>

        <div class="form-group">
            <label for="notes" class="form-label">Workout Notes</label>
            <textarea id="notes" name="notes" class="form-control" maxlength="2000"
                      placeholder="RPE, sets/reps, pace, or recovery reflections..."><c:out value="${isEdit ? workout.notes : param.notes}"/></textarea>
        </div>

        <div class="form-actions">
            <a href="${pageContext.request.contextPath}/workouts" class="btn btn-secondary">Cancel</a>
            <button type="submit" class="btn btn-primary">${isEdit ? 'Save Changes' : 'Log Workout'}</button>
        </div>
    </form>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

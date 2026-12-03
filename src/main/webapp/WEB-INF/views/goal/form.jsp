<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="card" style="max-width: 620px; margin: 0 auto;">
    <div class="card-header">
        <h1 style="font-size: 1.25rem;"><c:out value="${isEdit ? 'Edit Fitness Goal' : 'Set New Fitness Goal'}"/></h1>
        <a href="${pageContext.request.contextPath}/goals" class="btn btn-secondary btn-sm">Cancel</a>
    </div>

    <form action="${pageContext.request.contextPath}/goals" method="POST">
        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
        <c:if test="${isEdit}">
            <input type="hidden" name="id" value="${goal.id}">
        </c:if>

        <div class="form-group">
            <label for="title" class="form-label">Goal Title *</label>
            <input type="text" id="title" name="title" class="form-control"
                   placeholder="e.g. Complete 20 Workouts This Month"
                   value="${fn:escapeXml(isEdit ? goal.title : param.title)}" maxlength="150" required>
        </div>

        <div class="form-row">
            <div class="form-group">
                <label for="goalType" class="form-label">Target Metric *</label>
                <select id="goalType" name="goalType" class="form-select" ${isEdit ? 'disabled' : ''} required>
                    <c:forEach var="goalType" items="${goalTypes}">
                        <option value="${fn:escapeXml(goalType.name())}" ${(isEdit && goal.goalType == goalType) ? 'selected' : ''}>
                            <c:out value="${goalType.displayName}"/> (<c:out value="${goalType.defaultUnit}"/>)
                        </option>
                    </c:forEach>
                </select>
                <c:if test="${isEdit}">
                    <input type="hidden" name="goalType" value="${fn:escapeXml(goal.goalType.name())}">
                </c:if>
            </div>

            <div class="form-group">
                <label for="targetValue" class="form-label">Target Value *</label>
                <input type="number" step="0.1" min="0.1" id="targetValue" name="targetValue" class="form-control"
                       placeholder="e.g. 20" value="${fn:escapeXml(isEdit ? goal.targetValue : param.targetValue)}" required>
            </div>
        </div>

        <div class="form-row">
            <div class="form-group">
                <label for="unit" class="form-label">Unit</label>
                <input type="text" id="unit" name="unit" class="form-control" maxlength="30"
                       placeholder="workouts, min, kcal, kg"
                       value="${fn:escapeXml(isEdit ? goal.unit : param.unit)}">
            </div>

            <div class="form-group">
                <label for="targetDate" class="form-label">Target Completion Date *</label>
                <input type="date" id="targetDate" name="targetDate" class="form-control"
                       min="${todayDate}" value="${fn:escapeXml(isEdit ? goal.targetDate : param.targetDate)}" required>
            </div>
        </div>

        <c:if test="${isEdit}">
            <div class="form-group">
                <label for="status" class="form-label">Status</label>
                <select id="status" name="status" class="form-select">
                    <option value="ACTIVE" ${goal.status == 'ACTIVE' ? 'selected' : ''}>Active</option>
                    <option value="COMPLETED" ${goal.status == 'COMPLETED' ? 'selected' : ''}>Completed</option>
                    <option value="EXPIRED" ${goal.status == 'EXPIRED' ? 'selected' : ''}>Expired</option>
                </select>
            </div>
        </c:if>

        <div class="form-actions">
            <a href="${pageContext.request.contextPath}/goals" class="btn btn-secondary">Cancel</a>
            <button type="submit" class="btn btn-primary">${isEdit ? 'Update Goal' : 'Save Goal'}</button>
        </div>
    </form>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

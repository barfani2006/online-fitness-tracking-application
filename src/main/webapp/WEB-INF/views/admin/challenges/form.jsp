<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/admin_sidebar.jsp"/>

<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="card" style="max-width: 680px; margin: 0 auto;">
    <div class="card-header">
        <h1 style="font-size: 1.25rem;"><c:out value="${isEdit ? 'Modify Community Challenge' : 'Create Community Challenge'}"/></h1>
        <a href="${pageContext.request.contextPath}/admin/challenges" class="btn btn-secondary btn-sm">Cancel</a>
    </div>

    <form action="${pageContext.request.contextPath}/admin/challenges" method="POST">
        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
        <c:if test="${isEdit}">
            <input type="hidden" name="id" value="${challenge.id}">
        </c:if>

        <div class="form-group">
            <label for="title" class="form-label">Challenge Title *</label>
            <input type="text" id="title" name="title" class="form-control"
                   value="${fn:escapeXml(isEdit ? challenge.title : '')}" minlength="3" maxlength="150" required>
        </div>

        <div class="form-group">
            <label for="description" class="form-label">Description *</label>
            <textarea id="description" name="description" class="form-control"
                      minlength="10" maxlength="2000" required><c:out value="${isEdit ? challenge.description : ''}"/></textarea>
        </div>

        <div class="form-row">
            <div class="form-group">
                <label for="targetMetric" class="form-label">Target Metric *</label>
                <select id="targetMetric" name="targetMetric" class="form-select" required>
                    <c:forEach var="m" items="${metrics}">
                        <option value="${fn:escapeXml(m.name())}" ${(isEdit && challenge.targetMetric == m) ? 'selected' : ''}>
                            <c:out value="${m.displayName}"/> (<c:out value="${m.unit}"/>)
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="form-group">
                <label for="targetGoal" class="form-label">Target Goal *</label>
                <input type="number" id="targetGoal" name="targetGoal" class="form-control"
                       min="1" max="1000000" value="${fn:escapeXml(isEdit ? challenge.targetGoal : '')}" required>
            </div>
        </div>

        <div class="form-group">
            <label for="badgeName" class="form-label">Award Badge Name *</label>
            <input type="text" id="badgeName" name="badgeName" class="form-control"
                   value="${fn:escapeXml(isEdit ? challenge.badgeName : '')}" minlength="2" maxlength="100" required>
        </div>

        <div class="form-row">
            <div class="form-group">
                <label for="startDate" class="form-label">Start Date *</label>
                <input type="date" id="startDate" name="startDate" class="form-control"
                       value="${fn:escapeXml(isEdit ? challenge.startDate : todayDate)}" required>
            </div>
            <div class="form-group">
                <label for="endDate" class="form-label">End Date *</label>
                <input type="date" id="endDate" name="endDate" class="form-control"
                       value="${fn:escapeXml(isEdit ? challenge.endDate : defaultEndDate)}" required>
            </div>
        </div>

        <div class="form-actions">
            <a href="${pageContext.request.contextPath}/admin/challenges" class="btn btn-secondary">Cancel</a>
            <button type="submit" class="btn btn-primary">${isEdit ? 'Save Challenge' : 'Publish Challenge'}</button>
        </div>
    </form>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/admin_sidebar.jsp"/>

<c:if test="${not empty successMessage}">
    <div class="alert alert-success" role="status"><c:out value="${successMessage}"/></div>
</c:if>
<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="page-head">
    <div>
        <h1>Application Configuration</h1>
        <p class="page-head-sub">Update registration access, maintenance mode, and workout validation caps.</p>
    </div>
</div>

<div class="card" style="max-width: 760px;">
    <form action="${pageContext.request.contextPath}/admin/settings" method="POST">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">

        <c:forEach var="s" items="${settings}">
            <div class="form-group" style="padding-bottom: 16px; border-bottom: 1px solid var(--border-subtle);">
                <label for="${fn:escapeXml(s.key)}" class="form-label">
                    <code><c:out value="${s.key}"/></code>
                </label>
                <div class="form-text" style="margin-bottom: 8px;">
                    <c:out value="${s.description}"/>
                </div>
                <c:choose>
                    <c:when test="${s.value == 'true' || s.value == 'false'}">
                        <select id="${fn:escapeXml(s.key)}" name="${fn:escapeXml(s.key)}" class="form-select" style="max-width: 220px;">
                            <option value="true" ${s.value == 'true' ? 'selected' : ''}>Enabled (true)</option>
                            <option value="false" ${s.value == 'false' ? 'selected' : ''}>Disabled (false)</option>
                        </select>
                    </c:when>
                    <c:otherwise>
                        <input type="text" id="${fn:escapeXml(s.key)}" name="${fn:escapeXml(s.key)}"
                               class="form-control" value="${fn:escapeXml(s.value)}" maxlength="255" required>
                    </c:otherwise>
                </c:choose>
            </div>
        </c:forEach>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">Save Configuration</button>
        </div>
    </form>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

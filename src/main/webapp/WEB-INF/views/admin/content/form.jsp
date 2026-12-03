<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/admin_sidebar.jsp"/>

<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="card" style="max-width: 720px; margin: 0 auto;">
    <div class="card-header">
        <h1 style="font-size: 1.25rem;"><c:out value="${isEdit ? 'Edit Fitness Guide' : 'Publish New Fitness Guide'}"/></h1>
        <a href="${pageContext.request.contextPath}/admin/content" class="btn btn-secondary btn-sm">Cancel</a>
    </div>

    <form action="${pageContext.request.contextPath}/admin/content" method="POST">
        <input type="hidden" name="action" value="${isEdit ? 'update' : 'create'}">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
        <c:if test="${isEdit}">
            <input type="hidden" name="id" value="${article.id}">
        </c:if>

        <div class="form-group">
            <label for="title" class="form-label">Article Title *</label>
            <input type="text" id="title" name="title" class="form-control"
                   value="${fn:escapeXml(isEdit ? article.title : '')}" minlength="4" maxlength="200" required>
        </div>

        <div class="form-group">
            <label for="category" class="form-label">Topic Category *</label>
            <select id="category" name="category" class="form-select" required>
                <c:forEach var="cat" items="${categories}">
                    <option value="${fn:escapeXml(cat.name())}" ${(isEdit && article.category == cat) ? 'selected' : ''}>
                        <c:out value="${cat.displayName}"/>
                    </option>
                </c:forEach>
            </select>
        </div>

        <div class="form-group">
            <label for="content" class="form-label">Body Content *</label>
            <textarea id="content" name="content" class="form-control" style="min-height: 200px;"
                      minlength="20" maxlength="10000" required><c:out value="${isEdit ? article.content : ''}"/></textarea>
        </div>

        <div class="form-actions">
            <a href="${pageContext.request.contextPath}/admin/content" class="btn btn-secondary">Cancel</a>
            <button type="submit" class="btn btn-primary">${isEdit ? 'Update Article' : 'Publish Article'}</button>
        </div>
    </form>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

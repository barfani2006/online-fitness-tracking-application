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
        <h1>Submit Community Fitness Guide</h1>
        <p class="page-head-sub">Share evidence-based workout tips or recovery practices. Submissions require administrator review before publication.</p>
    </div>
    <a href="${pageContext.request.contextPath}/recommendations" class="btn btn-secondary btn-sm">&larr; Back to Insights</a>
</div>

<div class="grid-2-col">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">New Guide Submission</h2>
        </div>

        <form action="${pageContext.request.contextPath}/content/submit" method="POST">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">

            <div class="form-group">
                <label for="title" class="form-label">Guide Title *</label>
                <input type="text" id="title" name="title" class="form-control"
                       placeholder="e.g. Dynamic Warm-Up Routine Before Lower-Body Training"
                       value="${fn:escapeXml(formTitle)}" minlength="4" maxlength="200" required>
            </div>

            <div class="form-group">
                <label for="category" class="form-label">Category *</label>
                <select id="category" name="category" class="form-select" required>
                    <c:forEach var="cat" items="${categories}">
                        <option value="${fn:escapeXml(cat.name())}" ${formCategory == cat.name() ? 'selected' : ''}>
                            <c:out value="${cat.displayName}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="form-group">
                <label for="content" class="form-label">Guide Content *</label>
                <textarea id="content" name="content" class="form-control" style="min-height: 180px;"
                          placeholder="Write clear, practical, non-medical guidance (at least 20 characters)..."
                          minlength="20" maxlength="10000" required><c:out value="${formContent}"/></textarea>
            </div>

            <div class="form-actions">
                <button type="submit" class="btn btn-primary">Submit for Review</button>
            </div>
        </form>
    </div>

    <div class="card">
        <div class="card-header">
            <h2 class="card-title">My Submissions</h2>
        </div>
        <c:choose>
            <c:when test="${empty submissions}">
                <div class="empty-state" style="padding: 24px 8px;">
                    <p>You have not submitted any articles yet.</p>
                </div>
            </c:when>
            <c:otherwise>
                <div style="display: flex; flex-direction: column; gap: 14px;">
                    <c:forEach var="sub" items="${submissions}">
                        <div style="padding-bottom: 12px; border-bottom: 1px solid var(--border-subtle);">
                            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; gap: 8px;">
                                <span class="badge badge-${fn:toLowerCase(sub.status.name())}">
                                    <c:out value="${sub.status}"/>
                                </span>
                                <span style="font-size: 0.78rem; color: var(--text-muted);">
                                    <c:out value="${sub.category.displayName}"/>
                                </span>
                            </div>
                            <strong style="display: block; margin-bottom: 4px;"><c:out value="${sub.title}"/></strong>
                            <c:if test="${sub.status == 'REJECTED' && not empty sub.rejectionReason}">
                                <p style="font-size: 0.82rem; color: var(--danger); margin-top: 4px;">
                                    Note: <c:out value="${sub.rejectionReason}"/>
                                </p>
                            </c:if>
                        </div>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

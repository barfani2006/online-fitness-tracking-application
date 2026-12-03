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
        <h1>Personal Fitness Goals</h1>
        <p class="page-head-sub">Define measurable targets and update milestone progress.</p>
    </div>
    <a href="${pageContext.request.contextPath}/goals?action=new" class="btn btn-primary">+ Create New Goal</a>
</div>

<c:choose>
    <c:when test="${empty goals}">
        <div class="card empty-state">
            <h3>No goals defined yet</h3>
            <p style="margin-bottom: 16px;">Set a target for workouts, active minutes, calories, or bodyweight.</p>
            <a href="${pageContext.request.contextPath}/goals?action=new" class="btn btn-primary btn-sm">+ Set Your First Goal</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="grid-auto-cards">
            <c:forEach var="g" items="${goals}">
                <article class="card" style="display: flex; flex-direction: column; justify-content: space-between;">
                    <div>
                        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px;">
                            <span class="badge ${g.status == 'COMPLETED' ? 'badge-low' : (g.status == 'EXPIRED' ? 'badge-expired' : 'badge-lime')}">
                                <c:out value="${g.status}"/>
                            </span>
                            <span style="font-size: 0.78rem; color: var(--text-muted);">Due <c:out value="${g.targetDate}"/></span>
                        </div>
                        <h2 style="font-size: 1.08rem; margin-bottom: 6px;"><c:out value="${g.title}"/></h2>
                        <p style="font-size: 0.84rem; color: var(--text-secondary); margin-bottom: 14px;">
                            Metric: <strong><c:out value="${g.goalType.displayName}"/></strong>
                        </p>

                        <div style="display: flex; justify-content: space-between; font-size: 0.86rem; margin-bottom: 4px;">
                            <span>Current: <strong><c:out value="${g.currentValue}"/></strong> <c:out value="${g.unit}"/></span>
                            <span>Target: <strong><c:out value="${g.targetValue}"/></strong> <c:out value="${g.unit}"/></span>
                        </div>
                        <div class="progress-container">
                            <div class="progress-bar ${g.status == 'COMPLETED' ? 'progress-bar-success' : ''}"
                                 style="width: ${g.progressPercentage}%;"></div>
                        </div>
                        <div style="display: flex; justify-content: space-between; font-size: 0.78rem; color: var(--text-muted); margin-bottom: 16px;">
                            <span><c:out value="${g.progressPercentage}"/>% completed</span>
                            <c:if test="${g.targetValue > g.currentValue}">
                                <span>Remaining: <c:out value="${g.targetValue - g.currentValue}"/> <c:out value="${g.unit}"/></span>
                            </c:if>
                        </div>
                    </div>

                    <div style="border-top: 1px solid var(--border-subtle); padding-top: 14px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px;">
                        <form action="${pageContext.request.contextPath}/goals" method="POST" style="display: flex; gap: 6px; align-items: center;">
                            <input type="hidden" name="action" value="update_progress">
                            <input type="hidden" name="id" value="${g.id}">
                            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                            <label for="goalProg-${g.id}" class="sr-only">Current progress for <c:out value="${g.title}"/></label>
                            <input type="number" step="0.1" min="0" id="goalProg-${g.id}" name="currentValue"
                                   value="${fn:escapeXml(g.currentValue)}" class="form-control" style="width: 92px; padding: 6px 8px;" required>
                            <button type="submit" class="btn btn-secondary btn-sm">Update</button>
                        </form>

                        <div class="action-row">
                            <a href="${pageContext.request.contextPath}/goals?action=edit&id=${g.id}" class="btn btn-secondary btn-sm">Edit</a>
                            <form action="${pageContext.request.contextPath}/goals" method="POST" style="display: inline;"
                                  data-confirm="Delete this goal permanently?">
                                <input type="hidden" name="action" value="delete">
                                <input type="hidden" name="id" value="${g.id}">
                                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                <button type="submit" class="btn btn-danger btn-sm">Delete</button>
                            </form>
                        </div>
                    </div>
                </article>
            </c:forEach>
        </div>

        <c:if test="${totalPages > 1}">
            <nav class="pagination" aria-label="Goals pages">
                <c:forEach var="p" begin="1" end="${totalPages}">
                    <a href="${pageContext.request.contextPath}/goals?page=${p}"
                       class="btn btn-sm ${p == currentPage ? 'btn-primary' : 'btn-secondary'}">${p}</a>
                </c:forEach>
            </nav>
        </c:if>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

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
        <h1>Community Fitness Challenges</h1>
        <p class="page-head-sub">Enroll in challenges to unlock badges automatically as your workouts accumulate.</p>
    </div>
    <a href="${pageContext.request.contextPath}/challenges?view=history" class="btn btn-secondary btn-sm">View My History</a>
</div>

<c:choose>
    <c:when test="${empty challenges}">
        <div class="card empty-state">
            <h3>No challenges posted yet</h3>
            <p>Check back soon for upcoming community training challenges.</p>
        </div>
    </c:when>
    <c:otherwise>
        <div class="grid-auto-cards">
            <c:forEach var="ch" items="${challenges}">
                <article class="card" style="display: flex; flex-direction: column; justify-content: space-between; border-top: 3px solid ${ch.userJoined ? 'var(--lime)' : 'var(--border-subtle)'};">
                    <div>
                        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
                            <span class="badge ${ch.active ? 'badge-low' : 'badge-expired'}">
                                ${ch.active ? 'Active' : 'Closed'}
                            </span>
                            <span style="font-size: 0.78rem; color: var(--text-muted);"><c:out value="${ch.durationDays}"/> Days</span>
                        </div>

                        <h2 style="font-size: 1.1rem; margin-bottom: 8px;"><c:out value="${ch.title}"/></h2>
                        <p style="font-size: 0.88rem; color: var(--text-secondary); margin-bottom: 14px;">
                            <c:out value="${ch.description}"/>
                        </p>

                        <div style="background: var(--bg-input); border: 1px solid var(--border-subtle); border-radius: var(--radius-md); padding: 12px; margin-bottom: 16px;">
                            <div style="font-size: 0.84rem; margin-bottom: 4px;">
                                Target: <strong><c:out value="${ch.targetGoal}"/> <c:out value="${ch.targetMetric.displayName}"/></strong>
                            </div>
                            <div style="font-size: 0.82rem; color: var(--lime);">
                                Award Badge: <strong><c:out value="${ch.badgeName}"/></strong>
                            </div>
                            <div style="font-size: 0.76rem; color: var(--text-muted); margin-top: 6px;">
                                <c:out value="${ch.startDate}"/> to <c:out value="${ch.endDate}"/> &middot; <c:out value="${ch.participantCount}"/> participant(s)
                            </div>
                        </div>

                        <c:if test="${ch.userJoined}">
                            <c:set var="pct" value="${ch.targetGoal > 0 ? Math.min(100, Math.round((ch.userProgress * 100.0) / ch.targetGoal)) : 0}"/>
                            <div style="margin-bottom: 16px;">
                                <div style="display: flex; justify-content: space-between; font-size: 0.84rem; font-weight: 600; margin-bottom: 4px;">
                                    <span>Your Progress</span>
                                    <span><c:out value="${ch.userProgress}"/> / <c:out value="${ch.targetGoal}"/> (<c:out value="${pct}"/>%)</span>
                                </div>
                                <div class="progress-container">
                                    <div class="progress-bar ${ch.userStatus == 'COMPLETED' ? 'progress-bar-success' : ''}" style="width: ${pct}%;"></div>
                                </div>
                                <c:if test="${ch.userStatus == 'COMPLETED'}">
                                    <span class="badge badge-low">Completed &mdash; Badge Earned</span>
                                </c:if>
                            </div>
                        </c:if>
                    </div>

                    <div style="border-top: 1px solid var(--border-subtle); padding-top: 14px;">
                        <c:choose>
                            <c:when test="${ch.userJoined}">
                                <form action="${pageContext.request.contextPath}/challenges" method="POST"
                                      data-confirm="Leave this challenge? Your recorded challenge progress will be removed.">
                                    <input type="hidden" name="action" value="leave">
                                    <input type="hidden" name="challengeId" value="${ch.id}">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-danger btn-sm btn-block">Leave Challenge</button>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <form action="${pageContext.request.contextPath}/challenges" method="POST">
                                    <input type="hidden" name="action" value="join">
                                    <input type="hidden" name="challengeId" value="${ch.id}">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-primary btn-block" ${!ch.active ? 'disabled' : ''}>
                                        ${ch.active ? 'Join Challenge' : 'Challenge Closed'}
                                    </button>
                                </form>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </article>
            </c:forEach>
        </div>

        <c:if test="${totalPages > 1}">
            <nav class="pagination" aria-label="Challenges pages">
                <c:forEach var="p" begin="1" end="${totalPages}">
                    <a href="${pageContext.request.contextPath}/challenges?page=${p}"
                       class="btn btn-sm ${p == currentPage ? 'btn-primary' : 'btn-secondary'}">${p}</a>
                </c:forEach>
            </nav>
        </c:if>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

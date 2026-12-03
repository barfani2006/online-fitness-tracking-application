<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<div class="page-head">
    <div>
        <h1>My Challenge History</h1>
        <p class="page-head-sub">Record of community challenges joined and badges unlocked.</p>
    </div>
    <a href="${pageContext.request.contextPath}/challenges" class="btn btn-secondary btn-sm">&larr; Back to Challenges</a>
</div>

<c:choose>
    <c:when test="${empty history}">
        <div class="card empty-state">
            <h3>No challenge participation records</h3>
            <p style="margin-bottom: 16px;">You haven't joined any challenges yet.</p>
            <a href="${pageContext.request.contextPath}/challenges" class="btn btn-primary btn-sm">Explore Active Challenges</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table">
                <thead>
                    <tr>
                        <th>Challenge</th>
                        <th>Target Metric</th>
                        <th>Progress</th>
                        <th>Status</th>
                        <th>Badge Award</th>
                        <th>Joined</th>
                        <th>Completed</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="h" items="${history}">
                        <tr>
                            <td><strong><c:out value="${h.challengeTitle}"/></strong></td>
                            <td><c:out value="${h.targetMetric.displayName}"/></td>
                            <td>
                                <div style="font-size: 0.82rem;">
                                    <c:out value="${h.currentProgress}"/> / <c:out value="${h.targetGoal}"/> <c:out value="${h.targetMetric.unit}"/> (<c:out value="${h.progressPercentage}"/>%)
                                </div>
                                <div class="progress-container" style="width: 130px;">
                                    <div class="progress-bar ${h.status == 'COMPLETED' ? 'progress-bar-success' : ''}" style="width: ${h.progressPercentage}%;"></div>
                                </div>
                            </td>
                            <td>
                                <span class="badge ${h.status == 'COMPLETED' ? 'badge-low' : (h.status == 'IN_PROGRESS' ? 'badge-lime' : 'badge-expired')}">
                                    <c:out value="${h.status}"/>
                                </span>
                            </td>
                            <td style="color: var(--lime); font-weight: 600;"><c:out value="${h.badgeName}"/></td>
                            <td><c:out value="${h.joinedAt}"/></td>
                            <td><c:out value="${not empty h.completedAt ? h.completedAt : '-'}"/></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

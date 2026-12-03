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
        <h1>Community Challenges Management</h1>
        <p class="page-head-sub">Create, edit, or retire platform-wide fitness challenges.</p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/challenges?action=new" class="btn btn-primary">+ Create Challenge</a>
</div>

<c:choose>
    <c:when test="${empty challenges}">
        <div class="card empty-state">
            <h3>No challenges created yet</h3>
            <p style="margin-bottom: 14px;">Create a challenge to motivate member consistency.</p>
            <a href="${pageContext.request.contextPath}/admin/challenges?action=new" class="btn btn-primary btn-sm">+ Create Challenge</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table">
                <thead>
                    <tr>
                        <th>Title</th>
                        <th>Metric &amp; Target</th>
                        <th>Badge</th>
                        <th>Window</th>
                        <th>Participants</th>
                        <th>Status</th>
                        <th style="text-align: right;">Actions</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="ch" items="${challenges}">
                        <tr>
                            <td><strong><c:out value="${ch.title}"/></strong></td>
                            <td><c:out value="${ch.targetGoal}"/> <c:out value="${ch.targetMetric.displayName}"/></td>
                            <td style="color: var(--lime); font-weight: 600;"><c:out value="${ch.badgeName}"/></td>
                            <td style="font-size: 0.82rem; color: var(--text-secondary);">
                                <c:out value="${ch.startDate}"/> &rarr; <c:out value="${ch.endDate}"/>
                            </td>
                            <td><c:out value="${ch.participantCount}"/></td>
                            <td>
                                <span class="badge ${ch.active ? 'badge-low' : 'badge-expired'}">${ch.active ? 'Active' : 'Closed'}</span>
                            </td>
                            <td style="text-align: right; white-space: nowrap;">
                                <a href="${pageContext.request.contextPath}/admin/challenges?action=edit&id=${ch.id}" class="btn btn-secondary btn-sm">Edit</a>
                                <form action="${pageContext.request.contextPath}/admin/challenges" method="POST" style="display: inline;"
                                      data-confirm="Delete this challenge and all participant enrollments permanently?">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="${ch.id}">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-danger btn-sm">Delete</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

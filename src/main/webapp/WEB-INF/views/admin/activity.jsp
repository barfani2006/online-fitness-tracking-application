<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/admin_sidebar.jsp"/>

<div class="page-head">
    <div>
        <h1>System Activity &amp; Audit Trail</h1>
        <p class="page-head-sub">Security events, moderation updates, and user operations recorded asynchronously.</p>
    </div>
    <span class="badge badge-lime">Total Events: <c:out value="${totalCount}"/></span>
</div>

<c:if test="${not empty errorMessage}">
    <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
</c:if>

<div class="card" style="margin-bottom: 24px;">
    <form action="${pageContext.request.contextPath}/admin/activity" method="GET" class="filter-grid">
        <div>
            <label for="action" class="form-label">Filter by Event Action</label>
            <select id="action" name="action" class="form-select">
                <option value="">All Actions</option>
                <option value="LOGIN_SUCCESS" ${selectedAction == 'LOGIN_SUCCESS' ? 'selected' : ''}>LOGIN_SUCCESS</option>
                <option value="LOGIN_FAILURE" ${selectedAction == 'LOGIN_FAILURE' ? 'selected' : ''}>LOGIN_FAILURE</option>
                <option value="LOGOUT" ${selectedAction == 'LOGOUT' ? 'selected' : ''}>LOGOUT</option>
                <option value="PASSWORD_CHANGED" ${selectedAction == 'PASSWORD_CHANGED' ? 'selected' : ''}>PASSWORD_CHANGED</option>
                <option value="USER_REGISTER" ${selectedAction == 'USER_REGISTER' ? 'selected' : ''}>USER_REGISTER</option>
                <option value="USER_CREATED" ${selectedAction == 'USER_CREATED' ? 'selected' : ''}>USER_CREATED</option>
                <option value="USER_UPDATED" ${selectedAction == 'USER_UPDATED' ? 'selected' : ''}>USER_UPDATED</option>
                <option value="USER_STATUS_CHANGED" ${selectedAction == 'USER_STATUS_CHANGED' ? 'selected' : ''}>USER_STATUS_CHANGED</option>
                <option value="USER_DELETED" ${selectedAction == 'USER_DELETED' ? 'selected' : ''}>USER_DELETED</option>
                <option value="CHALLENGE_CREATED" ${selectedAction == 'CHALLENGE_CREATED' ? 'selected' : ''}>CHALLENGE_CREATED</option>
                <option value="CHALLENGE_UPDATED" ${selectedAction == 'CHALLENGE_UPDATED' ? 'selected' : ''}>CHALLENGE_UPDATED</option>
                <option value="CHALLENGE_DELETED" ${selectedAction == 'CHALLENGE_DELETED' ? 'selected' : ''}>CHALLENGE_DELETED</option>
                <option value="CONTENT_SUBMITTED" ${selectedAction == 'CONTENT_SUBMITTED' ? 'selected' : ''}>CONTENT_SUBMITTED</option>
                <option value="CONTENT_APPROVED" ${selectedAction == 'CONTENT_APPROVED' ? 'selected' : ''}>CONTENT_APPROVED</option>
                <option value="CONTENT_REJECTED" ${selectedAction == 'CONTENT_REJECTED' ? 'selected' : ''}>CONTENT_REJECTED</option>
                <option value="SETTINGS_UPDATED" ${selectedAction == 'SETTINGS_UPDATED' ? 'selected' : ''}>SETTINGS_UPDATED</option>
            </select>
        </div>
        <div class="action-row">
            <button type="submit" class="btn btn-primary btn-sm">Filter</button>
            <c:if test="${not empty selectedAction}">
                <a href="${pageContext.request.contextPath}/admin/activity" class="btn btn-secondary btn-sm">Reset</a>
            </c:if>
        </div>
    </form>
</div>

<div class="card" style="padding: 0; overflow: hidden;">
    <c:choose>
        <c:when test="${empty logs}">
            <div class="empty-state">
                <h3>No audit records found</h3>
                <p>Adjust your action filter or trigger platform events.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-responsive" style="border: none;">
                <table class="table">
                    <thead>
                        <tr>
                            <th>#ID</th>
                            <th>Timestamp</th>
                            <th>Action</th>
                            <th>Actor</th>
                            <th>Entity</th>
                            <th>Details</th>
                            <th>IP</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="item" items="${logs}">
                            <tr>
                                <td style="font-family: monospace; color: var(--text-muted);">#<c:out value="${item.id}"/></td>
                                <td style="white-space: nowrap; font-size: 0.82rem; color: var(--text-secondary);">
                                    <fmt:formatDate value="${item.createdAt}" pattern="yyyy-MM-dd HH:mm:ss"/>
                                </td>
                                <td>
                                    <span class="badge ${item.action.contains('FAILURE') || item.action.contains('DELETED') || item.action.contains('REJECTED') ? 'badge-extreme' : (item.action.contains('SUCCESS') || item.action.contains('APPROVED') ? 'badge-low' : 'badge-medium')}">
                                        <c:out value="${item.action}"/>
                                    </span>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${not empty item.userEmail}">
                                            <span><c:out value="${item.userEmail}"/></span>
                                            <div style="font-size: 0.74rem; color: var(--text-muted);">ID #<c:out value="${item.userId}"/></div>
                                        </c:when>
                                        <c:when test="${not empty item.userId}">
                                            User #<c:out value="${item.userId}"/>
                                        </c:when>
                                        <c:otherwise>
                                            <span style="color: var(--text-muted);">Anonymous / System</span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <c:out value="${not empty item.entityType ? item.entityType : '-'}"/>
                                    <c:if test="${not empty item.entityId}">#<c:out value="${item.entityId}"/></c:if>
                                </td>
                                <td style="word-break: break-word; color: var(--text-secondary);"><c:out value="${item.details}"/></td>
                                <td style="font-family: monospace; font-size: 0.8rem; color: var(--text-muted);">
                                    <c:out value="${not empty item.ipAddress ? item.ipAddress : '-'}"/>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<c:if test="${totalPages > 1}">
    <nav class="pagination" aria-label="Audit log pages">
        <c:forEach var="p" begin="1" end="${totalPages}">
            <c:url var="pageUrl" value="/admin/activity">
                <c:param name="page" value="${p}"/>
                <c:if test="${not empty selectedAction}"><c:param name="action" value="${selectedAction}"/></c:if>
            </c:url>
            <a href="${pageUrl}" class="btn btn-sm ${p == currentPage ? 'btn-primary' : 'btn-secondary'}">${p}</a>
        </c:forEach>
    </nav>
</c:if>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

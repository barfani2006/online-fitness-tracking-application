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
        <h1>Registered Accounts &amp; Roles</h1>
        <p class="page-head-sub">Total matching users: <strong><c:out value="${totalCount}"/></strong></p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/users?action=new" class="btn btn-primary">+ Create User</a>
</div>

<div class="card" style="margin-bottom: 24px;">
    <form action="${pageContext.request.contextPath}/admin/users" method="GET" class="filter-grid">
        <div>
            <label class="form-label" for="query">Search Name or Email</label>
            <input type="text" id="query" name="query" class="form-control" placeholder="Search..." value="${fn:escapeXml(query)}">
        </div>
        <div>
            <label class="form-label" for="role">Role</label>
            <select id="role" name="role" class="form-select">
                <option value="">All Roles</option>
                <c:forEach var="r" items="${roles}">
                    <option value="${fn:escapeXml(r.name())}" ${r.name() == selectedRole ? 'selected' : ''}>
                        <c:out value="${r.name()}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div>
            <label class="form-label" for="status">Status</label>
            <select id="status" name="status" class="form-select">
                <option value="">All Statuses</option>
                <c:forEach var="s" items="${statuses}">
                    <option value="${fn:escapeXml(s.name())}" ${s.name() == selectedStatus ? 'selected' : ''}>
                        <c:out value="${s.name()}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="action-row">
            <button type="submit" class="btn btn-primary btn-sm">Filter</button>
            <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-secondary btn-sm">Reset</a>
        </div>
    </form>
</div>

<div class="card" style="padding: 0; overflow: hidden;">
    <div class="table-responsive" style="border: none;">
        <table class="table">
            <thead>
                <tr>
                    <th>ID</th>
                    <th>User</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Fitness Level</th>
                    <th>Joined</th>
                    <th style="text-align: right;">Actions</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="u" items="${users}">
                    <tr>
                        <td>#<c:out value="${u.id}"/></td>
                        <td>
                            <strong><c:out value="${u.fullName}"/></strong>
                            <div style="font-size: 0.78rem; color: var(--text-muted);"><c:out value="${u.email}"/></div>
                        </td>
                        <td><span class="badge ${u.admin ? 'badge-extreme' : 'badge-medium'}"><c:out value="${u.role}"/></span></td>
                        <td><span class="badge ${u.active ? 'badge-low' : 'badge-expired'}"><c:out value="${u.status}"/></span></td>
                        <td><c:out value="${u.fitnessLevel.displayName}"/></td>
                        <td style="font-size: 0.8rem; color: var(--text-secondary);"><c:out value="${u.createdAt}"/></td>
                        <td style="text-align: right; white-space: nowrap;">
                            <c:if test="${u.id != sessionScope.currentUser.id}">
                                <form action="${pageContext.request.contextPath}/admin/users" method="POST" style="display: inline;"
                                      data-confirm="Change account status for this user?">
                                    <input type="hidden" name="action" value="toggle_status">
                                    <input type="hidden" name="id" value="${u.id}">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-secondary btn-sm">
                                        ${u.active ? 'Deactivate' : 'Activate'}
                                    </button>
                                </form>
                            </c:if>

                            <a href="${pageContext.request.contextPath}/admin/users?action=edit&id=${u.id}" class="btn btn-secondary btn-sm">Edit</a>

                            <c:if test="${u.id != sessionScope.currentUser.id}">
                                <form action="${pageContext.request.contextPath}/admin/users" method="POST" style="display: inline;"
                                      data-confirm="Permanently delete this user and all associated workouts and goals?">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="${u.id}">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-danger btn-sm">Delete</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </div>
</div>

<c:if test="${totalPages > 1}">
    <nav class="pagination" aria-label="Users pages">
        <c:forEach var="p" begin="1" end="${totalPages}">
            <c:url var="pageUrl" value="/admin/users">
                <c:param name="page" value="${p}"/>
                <c:if test="${not empty query}"><c:param name="query" value="${query}"/></c:if>
                <c:if test="${not empty selectedRole}"><c:param name="role" value="${selectedRole}"/></c:if>
                <c:if test="${not empty selectedStatus}"><c:param name="status" value="${selectedStatus}"/></c:if>
            </c:url>
            <a href="${pageUrl}" class="btn btn-sm ${p == currentPage ? 'btn-primary' : 'btn-secondary'}">${p}</a>
        </c:forEach>
    </nav>
</c:if>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

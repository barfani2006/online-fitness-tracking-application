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
        <h1>Workout History</h1>
        <p class="page-head-sub">Total matching records: <strong><c:out value="${totalCount}"/></strong></p>
    </div>
    <a href="${pageContext.request.contextPath}/workouts?action=new" class="btn btn-primary">+ Log New Workout</a>
</div>

<div class="card" style="margin-bottom: 24px;">
    <form action="${pageContext.request.contextPath}/workouts" method="GET" class="filter-grid">
        <div>
            <label class="form-label" for="keyword">Keyword</label>
            <input type="text" id="keyword" name="keyword" class="form-control" placeholder="Search activity or notes..." value="${fn:escapeXml(keyword)}">
        </div>
        <div>
            <label class="form-label" for="categoryId">Category</label>
            <select id="categoryId" name="categoryId" class="form-select">
                <option value="">All Categories</option>
                <c:forEach var="c" items="${categories}">
                    <option value="${c.id}" ${c.id == selectedCategoryId ? 'selected' : ''}>
                        <c:out value="${c.name}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div>
            <label class="form-label" for="startDate">From Date</label>
            <input type="date" id="startDate" name="startDate" class="form-control" value="${fn:escapeXml(startDate)}">
        </div>
        <div>
            <label class="form-label" for="endDate">To Date</label>
            <input type="date" id="endDate" name="endDate" class="form-control" value="${fn:escapeXml(endDate)}">
        </div>
        <div>
            <label class="form-label" for="sortBy">Sort Field</label>
            <select id="sortBy" name="sortBy" class="form-select">
                <option value="date" ${sortBy == 'date' ? 'selected' : ''}>Date</option>
                <option value="duration" ${sortBy == 'duration' ? 'selected' : ''}>Duration</option>
                <option value="calories" ${sortBy == 'calories' ? 'selected' : ''}>Calories</option>
                <option value="activity" ${sortBy == 'activity' ? 'selected' : ''}>Activity Name</option>
            </select>
        </div>
        <div>
            <label class="form-label" for="sortOrder">Order</label>
            <select id="sortOrder" name="sortOrder" class="form-select">
                <option value="DESC" ${sortOrder != 'ASC' ? 'selected' : ''}>Descending</option>
                <option value="ASC" ${sortOrder == 'ASC' ? 'selected' : ''}>Ascending</option>
            </select>
        </div>
        <div class="action-row">
            <button type="submit" class="btn btn-primary btn-sm">Apply</button>
            <a href="${pageContext.request.contextPath}/workouts" class="btn btn-secondary btn-sm">Reset</a>
        </div>
    </form>
</div>

<c:choose>
    <c:when test="${empty workouts}">
        <div class="card empty-state">
            <h3>No workouts found</h3>
            <p style="margin-bottom: 16px;">Try broadening your filters or log a new training session.</p>
            <a href="${pageContext.request.contextPath}/workouts?action=new" class="btn btn-primary btn-sm">+ Log New Workout</a>
        </div>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table">
                <thead>
                    <tr>
                        <th>Date</th>
                        <th>Activity</th>
                        <th>Category</th>
                        <th>Duration</th>
                        <th>Intensity</th>
                        <th>Calories</th>
                        <th>Notes</th>
                        <th style="text-align: right;">Actions</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="w" items="${workouts}">
                        <tr>
                            <td><strong><c:out value="${w.workoutDate}"/></strong></td>
                            <td>
                                <a href="${pageContext.request.contextPath}/workouts?action=view&id=${w.id}">
                                    <c:out value="${w.activityName}"/>
                                </a>
                            </td>
                            <td style="color: var(--text-secondary);"><c:out value="${not empty w.categoryName ? w.categoryName : 'General'}"/></td>
                            <td><c:out value="${w.durationMinutes}"/> min</td>
                            <td>
                                <span class="badge badge-${fn:toLowerCase(w.intensity.name())}">
                                    <c:out value="${w.intensity.displayName}"/>
                                </span>
                            </td>
                            <td><c:out value="${w.caloriesBurned}"/> kcal</td>
                            <td style="max-width: 140px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--text-secondary);">
                                <c:out value="${not empty w.notes ? w.notes : '-'}"/>
                            </td>
                            <td style="text-align: right; white-space: nowrap;">
                                <div class="action-row" style="justify-content: flex-end; flex-wrap: nowrap; gap: 6px;">
                                    <a href="${pageContext.request.contextPath}/workouts?action=view&id=${w.id}" class="btn btn-secondary btn-sm">View</a>
                                    <a href="${pageContext.request.contextPath}/workouts?action=edit&id=${w.id}" class="btn btn-secondary btn-sm">Edit</a>
                                    <form action="${pageContext.request.contextPath}/workouts" method="POST" style="display: inline;"
                                          data-confirm="Delete this workout session permanently?">
                                        <input type="hidden" name="action" value="delete">
                                        <input type="hidden" name="id" value="${w.id}">
                                        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                        <button type="submit" class="btn btn-danger btn-sm">Delete</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>

        <c:if test="${totalPages > 1}">
            <nav class="pagination" aria-label="Workout pages">
                <c:forEach var="p" begin="1" end="${totalPages}">
                    <c:url var="pageUrl" value="/workouts">
                        <c:param name="page" value="${p}"/>
                        <c:if test="${not empty keyword}"><c:param name="keyword" value="${keyword}"/></c:if>
                        <c:if test="${not empty selectedCategoryId}"><c:param name="categoryId" value="${selectedCategoryId}"/></c:if>
                        <c:if test="${not empty startDate}"><c:param name="startDate" value="${startDate}"/></c:if>
                        <c:if test="${not empty endDate}"><c:param name="endDate" value="${endDate}"/></c:if>
                        <c:if test="${not empty sortBy}"><c:param name="sortBy" value="${sortBy}"/></c:if>
                        <c:if test="${not empty sortOrder}"><c:param name="sortOrder" value="${sortOrder}"/></c:if>
                    </c:url>
                    <a href="${pageUrl}" class="btn btn-sm ${p == currentPage ? 'btn-primary' : 'btn-secondary'}">${p}</a>
                </c:forEach>
            </nav>
        </c:if>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

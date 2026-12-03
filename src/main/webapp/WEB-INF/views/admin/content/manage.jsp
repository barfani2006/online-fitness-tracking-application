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
        <h1>Fitness Content Moderation</h1>
        <p class="page-head-sub">Review member submissions, publish curated guides, and enforce editorial quality.</p>
    </div>
    <a href="${pageContext.request.contextPath}/admin/content?action=new" class="btn btn-primary">+ Publish Guide</a>
</div>

<div class="action-row" style="margin-bottom: 20px;">
    <a href="${pageContext.request.contextPath}/admin/content?status=ALL"
       class="btn btn-sm ${selectedStatus == 'ALL' ? 'btn-primary' : 'btn-secondary'}">All (<c:out value="${allCount}"/>)</a>
    <a href="${pageContext.request.contextPath}/admin/content?status=PENDING"
       class="btn btn-sm ${selectedStatus == 'PENDING' ? 'btn-primary' : 'btn-secondary'}">Pending (<c:out value="${pendingCount}"/>)</a>
    <a href="${pageContext.request.contextPath}/admin/content?status=APPROVED"
       class="btn btn-sm ${selectedStatus == 'APPROVED' ? 'btn-primary' : 'btn-secondary'}">Approved (<c:out value="${approvedCount}"/>)</a>
    <a href="${pageContext.request.contextPath}/admin/content?status=REJECTED"
       class="btn btn-sm ${selectedStatus == 'REJECTED' ? 'btn-primary' : 'btn-secondary'}">Rejected</a>
</div>

<c:choose>
    <c:when test="${empty contentList}">
        <div class="card empty-state">
            <h3>No articles in this queue</h3>
            <p>Select another filter or publish a new guide.</p>
        </div>
    </c:when>
    <c:otherwise>
        <div style="display: flex; flex-direction: column; gap: 18px;">
            <c:forEach var="art" items="${contentList}">
                <article class="card">
                    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; flex-wrap: wrap; gap: 8px;">
                        <div class="action-row">
                            <span class="badge badge-${fn:toLowerCase(art.status.name())}"><c:out value="${art.status}"/></span>
                            <span class="badge badge-medium"><c:out value="${art.category.displayName}"/></span>
                        </div>
                        <span style="font-size: 0.78rem; color: var(--text-muted);"><c:out value="${art.createdAt}"/></span>
                    </div>

                    <h2 style="font-size: 1.12rem; margin-bottom: 8px;"><c:out value="${art.title}"/></h2>
                    <p style="font-size: 0.9rem; color: var(--text-secondary); line-height: 1.55; margin-bottom: 14px; white-space: pre-line;"><c:out value="${art.content}"/></p>

                    <c:if test="${art.status == 'REJECTED' && not empty art.rejectionReason}">
                        <div class="alert alert-danger" style="margin-bottom: 14px;">
                            <span><strong>Rejection Note:</strong> <c:out value="${art.rejectionReason}"/></span>
                        </div>
                    </c:if>

                    <div style="border-top: 1px solid var(--border-subtle); padding-top: 12px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px;">
                        <span style="font-size: 0.84rem; color: var(--text-muted);">Author: <strong><c:out value="${art.authorName}"/></strong></span>

                        <div class="action-row">
                            <c:if test="${art.status != 'APPROVED'}">
                                <form action="${pageContext.request.contextPath}/admin/content" method="POST" style="display: inline;">
                                    <input type="hidden" name="action" value="approve">
                                    <input type="hidden" name="id" value="${art.id}">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-success btn-sm">Approve</button>
                                </form>
                            </c:if>

                            <c:if test="${art.status != 'REJECTED'}">
                                <form action="${pageContext.request.contextPath}/admin/content" method="POST" style="display: inline;"
                                      data-reject-modal="true">
                                    <input type="hidden" name="action" value="reject">
                                    <input type="hidden" name="id" value="${art.id}">
                                    <input type="hidden" name="rejectionReason" value="">
                                    <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                    <button type="submit" class="btn btn-secondary btn-sm">Reject</button>
                                </form>
                            </c:if>

                            <a href="${pageContext.request.contextPath}/admin/content?action=edit&id=${art.id}" class="btn btn-secondary btn-sm">Edit</a>

                            <form action="${pageContext.request.contextPath}/admin/content" method="POST" style="display: inline;"
                                  data-confirm="Delete this article permanently?">
                                <input type="hidden" name="action" value="delete">
                                <input type="hidden" name="id" value="${art.id}">
                                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">
                                <button type="submit" class="btn btn-danger btn-sm">Delete</button>
                            </form>
                        </div>
                    </div>
                </article>
            </c:forEach>
        </div>

        <c:if test="${totalPages > 1}">
            <nav class="pagination" aria-label="Content pages">
                <c:forEach var="p" begin="1" end="${totalPages}">
                    <c:url var="pageUrl" value="/admin/content">
                        <c:param name="status" value="${selectedStatus}"/>
                        <c:param name="page" value="${p}"/>
                    </c:url>
                    <a href="${pageUrl}" class="btn btn-sm ${p == currentPage ? 'btn-primary' : 'btn-secondary'}">${p}</a>
                </c:forEach>
            </nav>
        </c:if>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

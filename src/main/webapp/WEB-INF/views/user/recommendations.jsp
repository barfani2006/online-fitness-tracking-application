<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<jsp:include page="/WEB-INF/views/common/sidebar.jsp"/>

<div class="page-head">
    <div>
        <h1>Personalized Training Guidance</h1>
        <p class="page-head-sub">Deterministic rule-based suggestions derived from your training frequency, intensity, and goal deadlines.</p>
    </div>
    <div class="action-row">
        <a href="${pageContext.request.contextPath}/content/submit" class="btn btn-primary">+ Submit Community Guide</a>
    </div>
</div>

<div class="disclaimer-banner" role="note">
    <strong>Informational Notice (Rule-Based Engine):</strong> <c:out value="${disclaimer}"/>
</div>

<div class="grid-auto-cards" style="margin-bottom: 36px;">
    <c:forEach var="rec" items="${recommendations}">
        <article class="card" style="border-left: 3px solid ${rec.priority == 'HIGH' ? 'var(--danger)' : (rec.priority == 'MEDIUM' ? 'var(--lime)' : 'var(--info)')};">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; gap: 8px;">
                <span class="badge ${rec.priority == 'HIGH' ? 'badge-extreme' : (rec.priority == 'MEDIUM' ? 'badge-lime' : 'badge-medium')}">
                    <c:out value="${rec.priority}"/> Priority
                </span>
                <span style="font-size: 0.78rem; color: var(--text-muted); font-weight: 600;">
                    <c:out value="${rec.category}"/>
                </span>
            </div>
            <h2 style="font-size: 1.05rem; margin-bottom: 8px;"><c:out value="${rec.title}"/></h2>
            <p style="font-size: 0.9rem; color: var(--text-secondary); line-height: 1.55;">
                <c:out value="${rec.advice}"/>
            </p>
        </article>
    </c:forEach>
</div>

<div class="page-head">
    <div>
        <h2>Approved Fitness Guides &amp; Articles</h2>
        <p class="page-head-sub">Moderator-reviewed training, nutrition, and recovery articles.</p>
    </div>
    <div class="action-row">
        <a href="${pageContext.request.contextPath}/recommendations"
           class="btn btn-sm ${empty selectedCategory ? 'btn-primary' : 'btn-secondary'}">All</a>
        <c:forEach var="cat" items="${categories}">
            <a href="${pageContext.request.contextPath}/recommendations?category=${fn:escapeXml(cat.name())}"
               class="btn btn-sm ${selectedCategory == cat.name() ? 'btn-primary' : 'btn-secondary'}">
                <c:out value="${cat.displayName}"/>
            </a>
        </c:forEach>
    </div>
</div>

<c:choose>
    <c:when test="${empty articles}">
        <div class="card empty-state">
            <p>No approved guides found in this category yet.</p>
        </div>
    </c:when>
    <c:otherwise>
        <div class="grid-auto-cards">
            <c:forEach var="art" items="${articles}">
                <article class="card" style="display: flex; flex-direction: column; justify-content: space-between;">
                    <div>
                        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px;">
                            <span class="badge badge-medium"><c:out value="${art.category.displayName}"/></span>
                            <span style="font-size: 0.78rem; color: var(--text-muted);"><c:out value="${art.createdAt}"/></span>
                        </div>
                        <h3 style="margin-bottom: 10px;"><c:out value="${art.title}"/></h3>
                        <p style="font-size: 0.88rem; color: var(--text-secondary); line-height: 1.6; white-space: pre-line;"><c:out value="${art.content}"/></p>
                    </div>
                    <div style="border-top: 1px solid var(--border-subtle); padding-top: 10px; margin-top: 16px; font-size: 0.8rem; color: var(--text-muted);">
                        Author: <strong><c:out value="${art.authorName}"/></strong>
                    </div>
                </article>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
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
        <h1>Profile &amp; Biometric Settings</h1>
        <p class="page-head-sub">Manage your account credentials, body metrics, and training level.</p>
    </div>
</div>

<div class="grid-2-col">
    <div class="card">
        <div class="card-header">
            <h2 class="card-title">Personal Details &amp; Body Metrics</h2>
        </div>

        <form action="${pageContext.request.contextPath}/profile" method="POST">
            <input type="hidden" name="action" value="update_profile">
            <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">

            <div class="form-group">
                <label for="fullName" class="form-label">Full Name *</label>
                <input type="text" id="fullName" name="fullName" class="form-control"
                       value="${fn:escapeXml(user.fullName)}" minlength="2" maxlength="100" required>
            </div>

            <div class="form-group">
                <label for="email" class="form-label">Email Address (Read-Only)</label>
                <input type="email" id="email" class="form-control" value="${fn:escapeXml(user.email)}" disabled>
            </div>

            <div class="form-row">
                <div class="form-group">
                    <label for="age" class="form-label">Age (Years)</label>
                    <input type="number" id="age" name="age" class="form-control" min="10" max="120" value="${fn:escapeXml(user.age)}">
                </div>
                <div class="form-group">
                    <label for="gender" class="form-label">Gender</label>
                    <select id="gender" name="gender" class="form-select">
                        <c:forEach var="g" items="${genders}">
                            <option value="${fn:escapeXml(g.name())}" ${user.gender == g ? 'selected' : ''}>
                                <c:out value="${g.name()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>
            </div>

            <div class="form-row">
                <div class="form-group">
                    <label for="weightKg" class="form-label">Weight (kg)</label>
                    <input type="number" step="0.1" min="20" max="500" id="weightKg" name="weightKg"
                           class="form-control" value="${fn:escapeXml(user.weightKg)}">
                </div>
                <div class="form-group">
                    <label for="heightCm" class="form-label">Height (cm)</label>
                    <input type="number" step="0.1" min="80" max="250" id="heightCm" name="heightCm"
                           class="form-control" value="${fn:escapeXml(user.heightCm)}">
                </div>
            </div>

            <div class="form-group">
                <label for="fitnessLevel" class="form-label">Fitness Level</label>
                <select id="fitnessLevel" name="fitnessLevel" class="form-select">
                    <c:forEach var="lvl" items="${fitnessLevels}">
                        <option value="${fn:escapeXml(lvl.name())}" ${user.fitnessLevel == lvl ? 'selected' : ''}>
                            <c:out value="${lvl.displayName}"/> &mdash; <c:out value="${lvl.description}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="form-actions">
                <button type="submit" class="btn btn-primary">Save Profile Changes</button>
            </div>
        </form>
    </div>

    <div style="display: flex; flex-direction: column; gap: 22px;">
        <div class="card">
            <div class="card-header">
                <h2 class="card-title">Body Mass Index (BMI)</h2>
            </div>
            <c:choose>
                <c:when test="${not empty bmi}">
                    <div style="display: flex; align-items: baseline; gap: 14px; margin-bottom: 10px; flex-wrap: wrap;">
                        <span class="stat-value" style="color: var(--lime);">
                            <fmt:formatNumber value="${bmi}" maxFractionDigits="1"/>
                        </span>
                        <c:choose>
                            <c:when test="${bmi < 18.5}"><span class="badge badge-medium">Underweight</span></c:when>
                            <c:when test="${bmi <= 24.9}"><span class="badge badge-low">Normal Weight</span></c:when>
                            <c:when test="${bmi <= 29.9}"><span class="badge badge-high">Overweight</span></c:when>
                            <c:otherwise><span class="badge badge-extreme">Obese</span></c:otherwise>
                        </c:choose>
                    </div>
                    <p class="form-text">BMI is a general height-to-weight screening ratio and does not directly measure muscle mass.</p>
                </c:when>
                <c:otherwise>
                    <p class="page-head-sub">Provide both weight and height to compute your BMI automatically.</p>
                </c:otherwise>
            </c:choose>
        </div>

        <div class="card">
            <div class="card-header">
                <h2 class="card-title">Change Password</h2>
            </div>
            <form action="${pageContext.request.contextPath}/profile" method="POST">
                <input type="hidden" name="action" value="change_password">
                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">

                <div class="form-group">
                    <label for="currentPassword" class="form-label">Current Password *</label>
                    <input type="password" id="currentPassword" name="currentPassword" class="form-control" required autocomplete="current-password">
                </div>

                <div class="form-group">
                    <label for="newPassword" class="form-label">New Password * (Min 8 chars, letters + numbers)</label>
                    <input type="password" id="newPassword" name="newPassword" class="form-control" required minlength="8" autocomplete="new-password">
                </div>

                <div class="form-group">
                    <label for="confirmNewPassword" class="form-label">Confirm New Password *</label>
                    <input type="password" id="confirmNewPassword" name="confirmNewPassword" class="form-control" required minlength="8" autocomplete="new-password">
                </div>

                <div class="form-actions">
                    <button type="submit" class="btn btn-secondary">Update Password</button>
                </div>
            </form>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>

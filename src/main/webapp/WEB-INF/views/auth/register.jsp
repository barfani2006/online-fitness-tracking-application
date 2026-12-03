<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Create Account - PulseFit</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="auth-wrapper">
<main class="auth-card" style="max-width: 540px;">
    <div class="auth-header">
        <a class="brand-lockup" href="${pageContext.request.contextPath}/" style="justify-content: center;">
            <span class="brand-badge">PF</span>
            <span>PulseFit</span>
        </a>
        <h1>Create Member Account</h1>
        <p>Set up your training profile and begin tracking workouts.</p>
    </div>

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <c:choose>
        <c:when test="${registrationEnabled == false}">
            <div class="alert alert-warning" role="status">
                Public registration is currently closed by the site administrator.
            </div>
            <div style="text-align: center; margin-top: 16px;">
                <a href="${pageContext.request.contextPath}/login" class="btn btn-secondary">Return to Sign In</a>
            </div>
        </c:when>
        <c:otherwise>
            <form action="${pageContext.request.contextPath}/register" method="POST">
                <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">

                <div class="form-group">
                    <label for="fullName" class="form-label">Full Name *</label>
                    <input type="text" id="fullName" name="fullName" class="form-control"
                           placeholder="Alex Morgan" value="${fn:escapeXml(formFullName)}" required minlength="2" maxlength="100" autocomplete="name">
                </div>

                <div class="form-group">
                    <label for="email" class="form-label">Email Address *</label>
                    <input type="email" id="email" name="email" class="form-control"
                           placeholder="alex@example.com" value="${fn:escapeXml(formEmail)}" required autocomplete="email">
                </div>

                <div class="form-row">
                    <div class="form-group">
                        <label for="password" class="form-label">Password *</label>
                        <input type="password" id="password" name="password" class="form-control"
                               placeholder="Min 8 chars, letters + numbers" required minlength="8" autocomplete="new-password">
                    </div>
                    <div class="form-group">
                        <label for="confirmPassword" class="form-label">Confirm Password *</label>
                        <input type="password" id="confirmPassword" name="confirmPassword" class="form-control"
                               placeholder="Repeat password" required minlength="8" autocomplete="new-password">
                    </div>
                </div>

                <div class="form-row">
                    <div class="form-group">
                        <label for="age" class="form-label">Age (Years)</label>
                        <input type="number" id="age" name="age" class="form-control" min="10" max="120"
                               value="${fn:escapeXml(formAge)}" placeholder="Optional">
                    </div>
                    <div class="form-group">
                        <label for="gender" class="form-label">Gender</label>
                        <select id="gender" name="gender" class="form-select">
                            <option value="PREFER_NOT_TO_SAY" ${formGender == 'PREFER_NOT_TO_SAY' ? 'selected' : ''}>Prefer not to say</option>
                            <option value="MALE" ${formGender == 'MALE' ? 'selected' : ''}>Male</option>
                            <option value="FEMALE" ${formGender == 'FEMALE' ? 'selected' : ''}>Female</option>
                            <option value="OTHER" ${formGender == 'OTHER' ? 'selected' : ''}>Other</option>
                        </select>
                    </div>
                </div>

                <div class="form-row">
                    <div class="form-group">
                        <label for="weightKg" class="form-label">Weight (kg)</label>
                        <input type="number" step="0.1" min="20" max="500" id="weightKg" name="weightKg"
                               class="form-control" value="${fn:escapeXml(formWeightKg)}" placeholder="Optional">
                    </div>
                    <div class="form-group">
                        <label for="heightCm" class="form-label">Height (cm)</label>
                        <input type="number" step="0.1" min="80" max="250" id="heightCm" name="heightCm"
                               class="form-control" value="${fn:escapeXml(formHeightCm)}" placeholder="Optional">
                    </div>
                </div>

                <div class="form-group">
                    <label for="fitnessLevel" class="form-label">Current Fitness Level</label>
                    <select id="fitnessLevel" name="fitnessLevel" class="form-select">
                        <option value="BEGINNER" ${formFitnessLevel == 'BEGINNER' ? 'selected' : ''}>Beginner</option>
                        <option value="INTERMEDIATE" ${formFitnessLevel == 'INTERMEDIATE' ? 'selected' : ''}>Intermediate (3-4 days/week)</option>
                        <option value="ADVANCED" ${formFitnessLevel == 'ADVANCED' ? 'selected' : ''}>Advanced (5+ days/week)</option>
                    </select>
                </div>

                <button type="submit" class="btn btn-primary btn-block btn-lg">Create Account</button>
            </form>
        </c:otherwise>
    </c:choose>

    <div style="margin-top: 22px; text-align: center; font-size: 0.88rem; color: var(--text-secondary);">
        Already registered? <a href="${pageContext.request.contextPath}/login">Sign In</a>
    </div>
</main>
<script src="${pageContext.request.contextPath}/assets/js/app.js" defer></script>
</body>
</html>

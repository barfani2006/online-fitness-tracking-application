<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sign In - PulseFit</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="auth-wrapper">
<main class="auth-card">
    <div class="auth-header">
        <a class="brand-lockup" href="${pageContext.request.contextPath}/" style="justify-content: center;">
            <span class="brand-badge">PF</span>
            <span>PulseFit</span>
        </a>
        <h1>Welcome Back</h1>
        <p>Sign in to log sessions, track milestones, and review analytics.</p>
    </div>

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>
    <c:if test="${not empty successMessage}">
        <div class="alert alert-success" role="status"><c:out value="${successMessage}"/></div>
    </c:if>

    <form action="${pageContext.request.contextPath}/login" method="POST">
        <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.CSRF_TOKEN)}">

        <div class="form-group">
            <label for="email" class="form-label">Email Address</label>
            <input type="email" id="email" name="email" class="form-control"
                   placeholder="you@example.com" value="${fn:escapeXml(formEmail)}" required autocomplete="email" autofocus>
        </div>

        <div class="form-group">
            <label for="password" class="form-label">Password</label>
            <input type="password" id="password" name="password" class="form-control"
                   placeholder="Enter your password" required autocomplete="current-password">
        </div>

        <button type="submit" class="btn btn-primary btn-block btn-lg">Sign In</button>
    </form>

    <div style="margin-top: 22px; text-align: center; font-size: 0.88rem; color: var(--text-secondary);">
        New to PulseFit? <a href="${pageContext.request.contextPath}/register">Create a free account</a>
    </div>
    <div style="margin-top: 10px; text-align: center; font-size: 0.84rem;">
        <a href="${pageContext.request.contextPath}/" style="color: var(--text-muted);">&larr; Back to home</a>
    </div>
</main>
<script src="${pageContext.request.contextPath}/assets/js/app.js" defer></script>
</body>
</html>

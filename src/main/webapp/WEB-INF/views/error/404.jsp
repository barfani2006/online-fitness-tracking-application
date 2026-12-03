<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>404 - Page Not Found</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="auth-wrapper">
<main class="auth-card" style="text-align: center;">
    <span class="badge badge-high">404 Not Found</span>
    <h1 style="margin: 16px 0 8px;">Page Not Found</h1>
    <p style="color: var(--text-secondary); margin-bottom: 24px;">
        The requested page or fitness record could not be located.
    </p>
    <a href="${pageContext.request.contextPath}/" class="btn btn-primary">Return Home</a>
</main>
</body>
</html>

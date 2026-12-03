<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>405 - Method Not Allowed</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="auth-wrapper">
<main class="auth-card" style="text-align: center;">
    <span class="badge badge-high">405 Method Not Allowed</span>
    <h1 style="margin: 16px 0 8px;">Action Not Allowed</h1>
    <p style="color: var(--text-secondary); margin-bottom: 24px;">
        <c:out value="${not empty errorMessage ? errorMessage : 'This endpoint does not support the submitted HTTP method.'}"/>
    </p>
    <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-primary">Return to Dashboard</a>
</main>
</body>
</html>

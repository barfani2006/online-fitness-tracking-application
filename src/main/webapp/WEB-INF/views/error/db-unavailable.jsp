<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>503 - Service Temporarily Unavailable</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="auth-wrapper">
<main class="auth-card" style="text-align: center;">
    <span class="badge badge-high">503 Service Unavailable</span>
    <h1 style="margin: 16px 0 8px;">Service Temporarily Unavailable</h1>
    <p style="color: var(--text-secondary); margin-bottom: 24px;">
        <c:out value="${not empty maintenanceMessage ? maintenanceMessage : 'The application database is currently unreachable or undergoing maintenance. Please retry in a few moments.'}"/>
    </p>
    <a href="${pageContext.request.contextPath}/" class="btn btn-secondary">Retry Home</a>
</main>
</body>
</html>

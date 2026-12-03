<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>500 - Internal Server Error</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/styles.css">
</head>
<body class="auth-wrapper">
<main class="auth-card" style="text-align: center;">
    <span class="badge badge-extreme">500 Server Error</span>
    <h1 style="margin: 16px 0 8px;">Something Went Wrong</h1>
    <p style="color: var(--text-secondary); margin-bottom: 24px;">
        <c:out value="${not empty errorMessage ? errorMessage : 'An unexpected error occurred while processing your request. The issue has been logged for review.'}"/>
    </p>
    <a href="${pageContext.request.contextPath}/" class="btn btn-primary">Return Home</a>
</main>
</body>
</html>

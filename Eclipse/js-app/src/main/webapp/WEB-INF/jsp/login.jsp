<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="it">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login - Product Configurator</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/assets/css/common.css">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/assets/css/js.css">
</head>
<body class="js-app">
<main>
<h1>Product Configurator</h1>
<h2>Login</h2>
<p>Inserisci le credenziali per accedere alla tua area.</p>


<div id="message"></div>

<form id="loginForm" action="#">
    <label for="username">Username:</label>
    <input id="username" name="username" type="text" required>
    <br><br>

    <label for="password">Password:</label>
    <input id="password" name="password" type="password" required>
    <br><br>

    <button id="loginButton" type="submit">Accedi</button>
</form>

<script>
    window.APP_CONTEXT_PATH = "<%= request.getContextPath() %>";
</script>
<script type="module" src="<%= request.getContextPath() %>/assets/js/login.js"></script>
</main>
</body>
</html>

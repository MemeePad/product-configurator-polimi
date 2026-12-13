<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="it">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Supplier Home - Product Configurator</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/assets/css/common.css">
    <link rel="stylesheet" href="<%= request.getContextPath() %>/assets/css/js.css">
</head>
<body class="js-app">
<main>
<div class="dashboard-header">
    <h1>Supplier Home</h1>
    <form method="post" action="<%= request.getContextPath() %>/logout" class="inline-form">
        <button type="submit">LOGOUT</button>
    </form>
</div>
<%
    String firstName = (String) request.getAttribute("firstName");
    String lastName = (String) request.getAttribute("lastName");
%>
<p class="small-note">
    Ciao <strong><%= firstName == null ? "" : firstName %> <%= lastName == null ? "" : lastName %></strong>.
    Sei nel sito dedicato ai fornitori.
</p>
<div id="app">
    <p>Caricamento home fornitore...</p>
</div>
<script>
    window.APP_CONTEXT_PATH = "<%= request.getContextPath() %>";
</script>
<script type="module">
    import("<%= request.getContextPath() %>/assets/js/supplier/app.js?v=20260521_3").catch((error) => {
        const app = document.getElementById("app");
        if (app) {
            app.innerHTML = '<p class="message message--error">Errore nel caricamento della home fornitore: '
                + String(error) + '</p>';
        }
    });
</script>
</main>
</body>
</html>

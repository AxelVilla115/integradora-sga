<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="es-MX"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>SGA · Portal de administración</title>
<link rel="icon" href="data:,">
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/vendor/bootstrap.min.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/sga.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/admin.css"></head>
<body data-ruta="${ruta}" data-base="${pageContext.request.contextPath}">
<a class="saltar" href="#contenido">Saltar al contenido</a>
<%@ include file="../fragments/lateral-admin.jspf" %>
<header class="topbar"><button type="button" id="menuBtn" aria-label="Abrir menú" aria-controls="lateral" aria-expanded="false"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#menu"/></svg></button><span class="marca-barra"><span class="logo-sga" aria-hidden="true">SGA</span><strong>Sistema de Gestión de Audiencias (SGA)</strong></span><span class="rol"><b>MORELOS</b><i>|</i>Administrador</span></header>
<main id="contenido" tabindex="-1"><jsp:include page="/WEB-INF/views/${vista}.jsp"/></main>
<dialog id="dialogo" aria-labelledby="titulo-modal"></dialog>
<div id="avisos" role="status" aria-live="polite"></div>
<script src="${pageContext.request.contextPath}/assets/vendor/bootstrap.bundle.min.js" defer></script>
<script type="module" src="${pageContext.request.contextPath}/assets/js/admin.js?v=mesa-materias-2"></script>
</body></html>

<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<article id="ficha" aria-label="Registro de actuación">
<a class="volver" href="${pageContext.request.contextPath}/audiencias">← &nbsp; Volver a audiencias</a>
<header class="cabecera linea"><p class="antetitulo">Registro de actuación</p><h1>Sucesos de la audiencia</h1><div class="entre"><p>Documenta las intervenciones y acuerdos de la sesión</p><span id="estado-registro"></span></div></header>
<div id="resumen"></div><section class="area-tabs"><nav class="tabs" aria-label="Secciones de la actuación" id="pestanas"></nav><div id="panel-tab"></div></section>
</article><%@ include file="../fragments/editor.jspf" %>

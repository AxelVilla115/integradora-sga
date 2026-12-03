<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<article id="ficha" aria-label="Registro de actuación">
<a class="volver" href="${pageContext.request.contextPath}/audiencias">← &nbsp; Volver a audiencias</a>
<header class="cabecera linea"><p class="antetitulo">Registro de actuación</p><div class="entre"><h1>Sucesos de la audiencia</h1><div class="entre"><span id="estado-registro"></span><button type="button" id="finalizar-audiencia" class="btn boton principal" hidden>Finalizar audiencia</button></div></div><p>Documenta las intervenciones, acuerdos y determinaciones de la sesión</p></header>
<dl id="resumen" class="panel cuadricula resumen"></dl>
<section class="area-tabs acta-panel"><nav class="tabs" aria-label="Secciones de la actuación" id="pestanas"></nav><div id="panel-tab"></div></section>
</article><%@ include file="../fragments/editor.jspf" %>

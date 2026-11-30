<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<article id="ficha" aria-label="Detalle de audiencia"><a class="volver" href="${pageContext.request.contextPath}/audiencias">← &nbsp; Volver a audiencias</a>
<header class="cabecera linea"><p class="antetitulo">Detalle de audiencia</p><div class="en-linea"><h1 id="folio"></h1><span id="estado"></span></div><p>Información completa de la sesión y sus participantes</p></header>
<section class="panel participantes"><header class="en-linea"><span class="simbolo" id="icono-partes"></span><div><h2>Partes y representantes legales</h2><small>Personas vinculadas al expediente</small></div></header><div id="partes"></div></section>
<section class="panel abogado"><p class="antetitulo">Abogado de audiencia encargado</p><div class="en-linea"><span class="avatar">JD</span><div><b>Juan Daniel Reyes</b><small>Abogado de audiencia</small></div></div></section>
<div id="sesion-datos"></div></article>

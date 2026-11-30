<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
String ruta = (String) request.getAttribute("ruta");
boolean aud = "audiencias".equals(ruta), agenda = "agenda".equals(ruta);
String titulo = aud ? "Audiencias activas" : agenda ? "Pendientes" : "Demandas";
%>
<header class="cabecera"><p class="antetitulo"><%=aud ? "Agenda judicial" : agenda ? "Seguimiento judicial" : "Expedientes judiciales"%></p>
<h1><%=titulo%></h1><p><%=aud ? "Gestiona y registra las actuaciones judiciales" : agenda ? "Demandas pendientes de programar audiencia o seguimiento" : "Consulta el estado y seguimiento de las demandas registradas"%></p></header>
<form id="filtros" class="panel filtros <%=aud ? "filtros-fecha" : ""%>" role="search" aria-label="Filtrar <%=titulo%>">
<label>Materia<select class="form-select" name="materia"><option value="">Todas las materias</option><option>Judicial</option><option>Familiar</option><option>Mercantil</option><option>Social</option></select></label>
<label>Estado<select class="form-select" name="estado"><option value="">Todos los estados</option><% if(aud){ %><option>Pendiente</option><% } %><option>En proceso</option><option>Finalizada</option></select></label>
<% if(aud){ %><label>Fecha<span class="fecha-control"><input type="date" name="fecha" class="form-control" aria-label="Fecha"><span class="fecha-texto" aria-hidden="true">dd/mm/aaaa</span></span></label>
<% }else{ %><label>Folio / Expediente<span class="buscar"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#search"/></svg><input type="search" name="folio" class="form-control" placeholder="Buscar por expediente..." autocomplete="off"></span></label><% } %>
<button type="reset" class="btn boton reset"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#reset"/></svg>Restablecer filtros</button></form>
<section class="panel tabla-panel" aria-label="<%=titulo%>"><div class="tabla-scroll" role="region" aria-label="Listado con desplazamiento horizontal" tabindex="0"><table class="table tabla <%=aud ? "tabla-audiencias" : ""%>"><thead><tr><th>Expediente</th><th>Materia</th><th>Partes</th><% if(aud){ %><th>Fecha y hora</th><th>Mesa</th><% } %><th>Estado</th><th>Acción</th></tr></thead><tbody id="filas"></tbody></table></div>
<div id="vacio" hidden></div><footer class="pie-tabla"><span role="status" id="contador"></span><span><%=aud ? "Ordenadas por fecha más próxima" : agenda ? "Expedientes disponibles para programación" : "Registro institucional de expedientes"%></span></footer></section>

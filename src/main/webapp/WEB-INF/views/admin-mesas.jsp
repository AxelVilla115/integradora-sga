<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<header class="cabecera"><div class="entre"><div><p class="antetitulo">Catálogo institucional</p><h1>Mesas</h1><p>Administra el catálogo, materia y estado de las mesas de audiencia</p></div>
<button type="button" class="btn boton principal" id="crear"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#plus"/></svg>Crear mesa</button></div></header>
<form id="filtros" class="panel filtros filtros-dos" role="search" aria-label="Filtrar mesas">
<label>ID<span class="buscar"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#search"/></svg><input type="search" name="id" class="form-control" placeholder="Buscar por ID..." autocomplete="off"></span></label>
<label>Materia<select class="form-select" name="materia"><option value="">Todas las materias</option></select></label>
<button type="reset" class="btn boton reset"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#reset"/></svg>Restablecer filtros</button></form>
<section class="panel tabla-panel" aria-label="Mesas"><div class="tabla-scroll" role="region" aria-label="Listado con desplazamiento horizontal" tabindex="0"><table class="table tabla"><thead><tr><th>ID</th><th>Materia</th><th>Abogado encargado</th><th>Estado</th><th>Acción</th></tr></thead><tbody id="filas"></tbody></table></div>
<div id="vacio" hidden></div><footer class="pie-tabla"><span role="status" id="contador"></span><span>Catálogo de mesas de audiencia</span></footer></section>

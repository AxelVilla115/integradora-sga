<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<section id="vista-lista">
<header class="cabecera"><div class="entre"><div><p class="antetitulo">Administración de cuentas</p><h1>Abogados de audiencia</h1><p>Gestiona el registro, consulta y estado de los abogados de audiencia</p></div>
<button type="button" class="btn boton principal" id="crear"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#plus"/></svg>Crear abogado de audiencia</button></div></header>
<form id="filtros" class="panel filtros filtros-dos" role="search" aria-label="Filtrar abogados de audiencia">
<label>ID<span class="buscar"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#search"/></svg><input type="search" name="id" class="form-control" placeholder="Buscar por ID..." autocomplete="off"></span></label>
<label>Nombre<span class="buscar"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#search"/></svg><input type="search" name="nombre" class="form-control" placeholder="Buscar por nombre o apellido..." autocomplete="off"></span></label>
<button type="reset" class="btn boton reset"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#reset"/></svg>Restablecer filtros</button></form>
<section class="panel tabla-panel" aria-label="Abogados de audiencia"><div class="tabla-scroll" role="region" aria-label="Listado con desplazamiento horizontal" tabindex="0"><table class="table tabla"><thead><tr><th>ID</th><th>Nombre</th><th>Apellidos</th><th>Estado</th><th>Acción</th></tr></thead><tbody id="filas"></tbody></table></div>
<div id="vacio" hidden></div><footer class="pie-tabla"><span role="status" id="contador"></span><span>Directorio institucional</span></footer></section>
</section>
<section id="vista-form" hidden></section>

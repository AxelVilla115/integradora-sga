<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<header class="cabecera"><p class="antetitulo">Administración de agenda</p><h1>Audiencias</h1><p>Consulta, edita y administra las audiencias registradas en el sistema</p></header>
<form id="filtros" class="panel filtros filtros-fecha" role="search" aria-label="Filtrar audiencias">
<label>Materia<select class="form-select" name="materia"><option value="">Todas las materias</option></select></label>
<label>Estado<select class="form-select" name="estado"><option value="">Todos los estados</option><option>Finalizada</option><option>En proceso</option><option>Pendiente</option><option>Inactiva</option></select></label>
<label>Fecha<span class="fecha-control"><input type="date" name="fecha" class="form-control" aria-label="Fecha"><span class="fecha-texto" aria-hidden="true">dd/mm/aaaa</span></span></label>
<button type="reset" class="btn boton reset"><svg class="icon" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/img/iconos.svg#reset"/></svg>Restablecer filtros</button></form>
<section class="panel tabla-panel" aria-label="Audiencias"><div class="tabla-scroll" role="region" aria-label="Listado con desplazamiento horizontal" tabindex="0"><table class="table tabla tabla-audiencias"><thead><tr><th>Expediente</th><th>Materia</th><th>Abogado asignado</th><th>Fecha y hora</th><th>Mesa</th><th>Estado</th><th>Acción</th></tr></thead><tbody id="filas"></tbody></table></div>
<div id="vacio" hidden></div><footer class="pie-tabla"><span role="status" id="contador"></span><span>Agenda institucional</span></footer></section>

import * as d from "./admin-datos.js";
import { $, icono, escapar, aviso, fechaCorta, pastilla, botonIcono, campoLectura, fechaTexto, dialogo, vincularFiltros, contar, estadoVacio, confirmarEstado } from "./admin-ui.js";

export function iniciar() {
  const form = $("#filtros");
  let ticket = 0;

  function acciones(a) {
    const ver = botonIcono({ accion: "detalles", id: a.id, icon: "eye", ref: a.folio, titulo: "Detalles" });
    if (a.estado === "Finalizada") return ver; // Solo lectura: únicamente Detalles
    const activar = a.estado === "Inactiva";
    return botonIcono({ accion: "estado", id: a.id, icon: "power", ref: a.folio, estilo: activar ? "principal" : "cancelar", titulo: activar ? "Activar audiencia" : "Desactivar audiencia" })
      + botonIcono({ accion: "editar", id: a.id, icon: "edit", ref: a.folio, titulo: "Editar datos" }) + ver;
  }

  async function pintar() {
    const mio = ++ticket;
    const filtros = Object.fromEntries(new FormData(form));
    $(".fecha-texto").textContent = fechaTexto(filtros.fecha);
    let items;
    try { items = await d.listarAudiencias(filtros); }
    catch (err) { if (mio === ticket) aviso(err.message); return; }
    if (mio !== ticket) return;
    $("#filas").innerHTML = items.map(a => `<tr><th scope="row" class="folio">${escapar(a.folio)}</th><td>${escapar(a.materia)}</td>
      <td class="td-partes"><strong>${escapar(a.abogadoNombre)}</strong><small>${escapar(a.abogadoCodigo)}</small></td>
      <td><strong class="sin-corte">${fechaCorta(a.fecha)}</strong><small>${icono("clock")} ${escapar(a.hora)} h</small></td>
      <td>${escapar(a.mesaCodigo)}</td><td>${pastilla(a.estado)}</td><td><div class="acciones-fila">${acciones(a)}</div></td></tr>`).join("");
    $("#contador").textContent = contar(items.length, "audiencia", "audiencias", "mostrada", "mostradas");
    estadoVacio(items.length, form, "calendar", "audiencias");
  }

  const opciones = (items, actual, valor, texto) => items.map(x =>
    `<option value="${valor(x)}"${valor(x) === actual ? " selected" : ""}>${escapar(texto(x))}</option>`).join("");

  async function editar(a) {
    const [todosAb, todasMs] = await Promise.all([d.todosAbogados(), d.todasMesas()]);
    const abogados = todosAb.filter(x => x.activo || x.id === a.abogadoId);
    const mesas = todasMs.filter(m => m.activa || m.id === a.mesaId);
    dialogo({
      leyenda: "Administración de audiencias", titulo: "Editar datos", subtitulo: "Expediente " + escapar(a.folio), confirmar: "Guardar",
      contenido: `<div class="dos-columnas">
        <div class="campo"><label for="m-fecha">Fecha</label><input id="m-fecha" class="form-control" name="fecha" type="date" max="9999-12-31" required value="${a.fecha}"></div>
        <div class="campo"><label for="m-hora">Hora</label><input id="m-hora" class="form-control" name="hora" type="time" required value="${a.hora}"></div>
        <div class="campo"><label for="m-abogado">Abogado de audiencia asignado</label><select id="m-abogado" class="form-select" name="abogadoId" required>${opciones(abogados, a.abogadoId, x => x.id, x => x.codigo + " · " + d.nombreCompleto(x) + (x.activo ? "" : " (inactivo)"))}</select></div>
        <div class="campo"><label for="m-mesa">Mesa</label><select id="m-mesa" class="form-select" name="mesaId" required>${opciones(mesas, a.mesaId, m => m.id, m => m.codigo + " · " + m.materia + (m.activa ? "" : " (inactiva)"))}</select></div></div>`,
      aceptar: async f => { await d.actualizarAudiencia(a.id, Object.fromEntries(f)); pintar(); aviso("Datos de la audiencia actualizados correctamente"); }
    });
  }

  function detalles(a) {
    dialogo({
      leyenda: "Administración de audiencias", titulo: "Detalles de la audiencia", subtitulo: "Expediente " + escapar(a.folio),
      contenido: `<div class="dos-columnas">${campoLectura("v-fecha", "Fecha", fechaTexto(a.fecha))}${campoLectura("v-hora", "Hora", a.hora + " h")}
        ${campoLectura("v-abogado", "Abogado de audiencia asignado", a.abogadoCodigo + " · " + a.abogadoNombre)}
        ${campoLectura("v-mesa", "Mesa", a.mesaCodigo + " · " + a.materia)}</div>`
    });
  }

  function cambiarEstado(a) {
    const activar = a.estado === "Inactiva";
    confirmarEstado({
      titulo: activar ? "Activar audiencia" : "Desactivar audiencia", activar,
      mensaje: `¿Estás seguro de que deseas ${activar ? "activar" : "desactivar"} la audiencia del expediente <b>${escapar(a.folio)}</b>? La audiencia ${activar ? "volverá a formar parte de" : "dejará de aparecer en"} la agenda activa.`,
      aceptar: async () => { await d.alternarAudiencia(a.id); pintar(); aviso("Audiencia " + a.folio + " ahora está " + (activar ? "activa" : "inactiva")); }
    });
  }

  vincularFiltros(form, pintar);
  d.materias().then(lista => {
    form.elements.materia.insertAdjacentHTML("beforeend", lista.map(x => `<option>${escapar(x)}</option>`).join(""));
  }).catch(err => aviso(err.message));
  $("#filas").onclick = async ev => {
    const b = ev.target.closest("button[data-accion]");
    if (!b || b.disabled) return;
    try {
      const a = await d.consultarAudiencia(b.dataset.id);
      if (b.dataset.accion === "detalles") detalles(a);
      else if (a.estado === "Finalizada") return; // Finalizada nunca se edita ni cambia de estado
      else if (b.dataset.accion === "estado") cambiarEstado(a);
      else if (b.dataset.accion === "editar") await editar(a);
    } catch (err) { aviso(err.message); pintar(); }
  };
  pintar();
}

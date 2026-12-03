import * as d from "./admin-datos.js?v=mesa-materias-2";
import { $, escapar, aviso, pastilla, botonIcono, campoLectura, dialogo, vincularFiltros, contar, estadoVacio, confirmarEstado } from "./admin-ui.js";

export function iniciar() {
  const form = $("#filtros");
  let ticket = 0;

  async function pintar() {
    const mio = ++ticket;
    let items;
    try { items = await d.listarMesas(Object.fromEntries(new FormData(form))); }
    catch (err) { if (mio === ticket) aviso(err.message); return; }
    if (mio !== ticket) return;
    $("#filas").innerHTML = items.map(m => `<tr><th scope="row" class="folio">${escapar(m.codigo)}</th><td>${escapar(m.materia)}</td>
      <td>${escapar(m.abogadoNombre || "Sin asignar")}</td><td>${pastilla(m.activa ? "Activa" : "Inactiva")}</td><td><div class="acciones-fila">
      ${botonIcono({ accion: "estado", id: m.id, icon: "power", ref: m.codigo, estilo: m.activa ? "cancelar" : "principal", titulo: m.activa ? "Desactivar mesa" : "Activar mesa" })}
      ${botonIcono({ accion: "editar", id: m.id, icon: "edit", ref: m.codigo, titulo: "Editar datos" })}
      ${botonIcono({ accion: "detalles", id: m.id, icon: "eye", ref: m.codigo, titulo: "Detalles" })}</div></td></tr>`).join("");
    $("#contador").textContent = contar(items.length, "mesa", "mesas", "mostrada", "mostradas");
    estadoVacio(items.length, form, "table", "mesas");
  }

  const selectMateria = (lista, actual = "") => `<div class="campo"><label for="m-materia">Materia</label><select id="m-materia" class="form-select" name="materia" required>
    ${actual ? "" : '<option value="" disabled selected>Selecciona una materia</option>'}${lista.map(x => `<option${x === actual ? " selected" : ""}>${escapar(x)}</option>`).join("")}</select></div>`;
  const selectAbogado = (lista, actual = "") => `<div class="campo mt-3"><label for="m-abogado">Abogado de audiencia encargado</label><select id="m-abogado" class="form-select" name="abogadoId" required>
    ${actual ? "" : '<option value="" disabled selected>Selecciona un abogado</option>'}${lista.map(x => `<option value="${x.id}"${Number(actual) === x.id ? " selected" : ""}>${escapar(x.codigo + " · " + x.nombre + " " + x.apellidos)}</option>`).join("")}</select></div>`;

  async function crear() {
    const [lista, abogados] = await Promise.all([d.materias(), d.todosAbogados()]);
    const activos = abogados.filter(x => x.activo);
    if (!activos.length) { aviso("Activa o registra un abogado de audiencia antes de crear una mesa."); return; }
    dialogo({ leyenda: "Catálogo de mesas", titulo: "Crear mesa", subtitulo: "Registra una nueva mesa de audiencia", confirmar: "Guardar",
      contenido: selectMateria(lista) + selectAbogado(activos),
      aceptar: async f => { const m = await d.crearMesa({ materia: f.get("materia"), abogadoId: Number(f.get("abogadoId")) }); pintar(); aviso(m.codigo + " creada correctamente"); } });
  }
  async function editar(m) {
    const [lista, abogados] = await Promise.all([d.materias(), d.todosAbogados()]);
    const activos = abogados.filter(x => x.activo);
    if (!activos.length) { aviso("Activa o registra un abogado de audiencia antes de editar la mesa."); return; }
    dialogo({ leyenda: "Catálogo de mesas", titulo: "Editar datos", subtitulo: "Modifica la materia de la mesa", confirmar: "Guardar",
      contenido: campoLectura("m-id", "ID", m.codigo) + `<div class="mt-3">${selectMateria(lista, m.materia)}</div>` + selectAbogado(activos, m.abogadoId),
      aceptar: async f => { await d.actualizarMesa(m.id, { materia: f.get("materia"), abogadoId: Number(f.get("abogadoId")) }); pintar(); aviso(m.codigo + " actualizada correctamente"); } });
  }
  function detalles(m) {
    dialogo({ leyenda: "Catálogo de mesas", titulo: "Detalles de la mesa", subtitulo: "Información registrada en modo lectura",
      contenido: campoLectura("v-id", "ID", m.codigo) + `<div class="mt-3">${campoLectura("v-materia", "Materia", m.materia)}</div>`
        + `<div class="mt-3">${campoLectura("v-abogado", "Abogado de audiencia encargado", m.abogadoNombre || "Sin asignar")}</div>` });
  }
  function cambiarEstado(m) {
    const activar = !m.activa;
    confirmarEstado({
      titulo: activar ? "Activar mesa" : "Desactivar mesa", activar,
      mensaje: `¿Estás seguro de que deseas ${activar ? "activar" : "desactivar"} la mesa <b>${escapar(m.codigo)}</b>? La mesa ${activar ? "volverá a estar disponible" : "dejará de estar disponible"} para las audiencias.`,
      aceptar: async () => { await d.alternarMesa(m.id); pintar(); aviso(m.codigo + " ahora está " + (activar ? "activa" : "inactiva")); }
    });
  }

  vincularFiltros(form, pintar);
  // El filtro de materia se llena con el catálogo de la base de datos.
  d.materias().then(lista => {
    const sel = form.elements.materia;
    if (sel) sel.insertAdjacentHTML("beforeend", lista.map(x => `<option>${escapar(x)}</option>`).join(""));
  }).catch(err => aviso(err.message));
  $("#crear").onclick = () => crear().catch(err => aviso(err.message));
  $("#filas").onclick = async ev => {
    const b = ev.target.closest("button[data-accion]");
    if (!b || b.disabled) return;
    try {
      const m = await d.consultarMesa(b.dataset.id);
      if (b.dataset.accion === "estado") cambiarEstado(m);
      else if (b.dataset.accion === "detalles") detalles(m);
      else if (b.dataset.accion === "editar") await editar(m);
    } catch (err) { aviso(err.message); pintar(); }
  };
  pintar();
}

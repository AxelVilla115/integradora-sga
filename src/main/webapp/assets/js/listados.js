import * as datos from "./datos.js?v=demanda-resolucion-1";
import { $, ruta, url, params, icono, insignia, enlaceIcono, botonTabla, fechaCorta, escapar, aviso, modal } from "./ui.js?v=demanda-resolucion-1";

export function iniciarListado() {
  const aud = ruta === "audiencias", agenda = ruta === "agenda", form = $("#filtros");
  let ticket = 0, items = [];

  function acciones(item) {
    if (!aud) {
      const detalle = enlaceIcono("Ver expediente", url("expediente", { folio: item.folio, desde: ruta }), "eye");
      if (agenda) return botonTabla("Programar audiencia", "calendar", "principal", { programar: item.folio, materia: item.materia }) + detalle;
      if (ruta === "demandas") return botonTabla("Programar nueva audiencia", "calendar", "principal",
        { programar: item.folio, materia: item.materia }, !item.activa) + detalle;
      return detalle;
    }
    const ver = enlaceIcono("Detalles", url("audiencia", { id: item.id }), "eye");
    const enCurso = item.estado === "En curso" || item.estado === "En proceso";
    const registrar = botonTabla("Registro de audiencia", "gavel", "principal", { registro: item.id }, !item.activa || !enCurso);
    const cancelar = botonTabla("Cancelar audiencia", "close", "cancelar", { cancelar: item.id }, !item.activa || item.estado === "Finalizada");
    return ver + registrar + cancelar;
  }

  function actualizarMaterias() {
    const select = form.elements.materia;
    const actual = select.value;
    const anteriores = new Set([...select.options].map(o => o.value));
    for (const materia of new Set(items.map(x => x.materia))) {
      if (!anteriores.has(materia)) {
        const option = document.createElement("option"); option.value = materia; option.textContent = materia;
        select.append(option);
      }
    }
    select.value = actual;
  }

  async function pintar() {
    const mio = ++ticket;
    const filtros = Object.fromEntries(new FormData(form));
    if (aud) {
      $(".fecha-texto").textContent = filtros.fecha ? filtros.fecha.split("-").reverse().join("/") : "dd/mm/aaaa";
      try { items = await datos.listarAudiencias(); }
      catch (err) { if (mio === ticket) aviso(err.message); return; }
      items = items.filter(a => (!filtros.materia || a.materia === filtros.materia)
        && (!filtros.estado || a.estado === filtros.estado)
        && (!filtros.fecha || a.fecha === filtros.fecha));
    } else {
      try { items = await (agenda ? datos.listarAgenda() : ruta === "demandas" ? datos.listarDemandas() : datos.listarExpedientes()); }
      catch (err) { if (mio === ticket) aviso(err.message); return; }
      items = items.filter(e => (!filtros.materia || e.materia === filtros.materia)
        && (!filtros.folio || e.folio.toLowerCase().includes(filtros.folio.trim().toLowerCase())));
    }
    if (mio !== ticket) return;
    actualizarMaterias();
    $("#filas").innerHTML = items.map(item => aud
      ? `<tr><th scope="row" class="folio">${escapar(item.folio)}</th><td>${escapar(item.materia)}</td>
        <td><strong class="sin-corte">${fechaCorta(item.fecha)}</strong><small>${icono("clock")} ${escapar(item.hora)} h</small></td>
        <td>${escapar(item.mesaCodigo)}</td><td>${insignia(item.estado)}</td><td><div class="acciones-fila">${acciones(item)}</div></td></tr>`
      : `<tr><th scope="row" class="folio">${escapar(item.folio)}</th><td>${escapar(item.materia)}</td>
        <td>${agenda ? "Sin programar" : `${item.totalAudiencias} (${item.pendientes} pendientes)`}</td><td><div class="acciones-fila">${acciones(item)}</div></td></tr>`).join("");
    const n = items.length, plural = n === 1 ? "" : "s";
    $("#contador").textContent = aud ? `${n} audiencia${plural} programada${plural}`
      : agenda ? `${n} demanda${plural} pendiente${plural} de programar`
      : `${n} demanda${plural} registrada${plural}`;
    const vacio = $("#vacio"); vacio.hidden = !!n;
    if (!n) {
      const entidad = aud ? "audiencias" : agenda ? "demandas pendientes de programar" : "demandas";
      vacio.innerHTML = `${icono(aud ? "calendar" : "file")}<p>No hay ${entidad} con estos filtros</p><button class="texto-enlace" id="limpiar">Restablecer filtros</button>`;
      $("#limpiar").onclick = () => { form.reset(); };
    }
  }

  async function programar(folio, materia) {
    let mesas;
    try { mesas = await datos.listarMesas(materia); }
    catch (err) { aviso(err.message); return; }
    if (!mesas.length) { aviso("No hay mesas activas para la materia " + materia + "."); return; }
    modal({ titulo: "Programar audiencia", leyenda: escapar(folio) + " · Materia " + escapar(materia), confirmar: "Confirmar programación",
      contenido: `<div class="dos-columnas"><label>Fecha<span class="fecha-control"><input required class="form-control" name="fecha" type="date" max="9999-12-31"><span class="fecha-texto" aria-hidden="true">dd/mm/aaaa</span></span></label>
        <label>Hora<input required class="form-control" type="time" name="hora"></label></div>
        <label class="mt-3">Mesa<select class="form-select" name="mesaId" required>${mesas.map(m => `<option value="${m.id}">${escapar(m.codigo)} · ${escapar(m.materia)}</option>`).join("")}</select></label>`,
      aceptar: async f => {
        const a = await datos.programar({ folio, materia, fecha: f.get("fecha"), hora: f.get("hora"), mesaId: Number(f.get("mesaId")) });
        await pintar(); aviso("Audiencia de " + folio + " programada para " + a.fecha + " a las " + a.hora + " h");
      }
    });
    const fecha = $("#dialogo input[type=date]");
    fecha.oninput = () => fecha.nextElementSibling.textContent = fecha.value ? fecha.value.split("-").reverse().join("/") : "dd/mm/aaaa";
  }

  form.onsubmit = e => e.preventDefault();
  form.addEventListener("input", pintar);
  form.addEventListener("change", pintar);
  form.addEventListener("reset", () => setTimeout(pintar, 0));
  $("#filas").onclick = async evt => {
    const btn = evt.target.closest("button");
    if (!btn || btn.disabled) return;
    if (btn.dataset.programar) { await programar(btn.dataset.programar, btn.dataset.materia); return; }
    if (btn.dataset.registro) { location.href = url("registro", { id: btn.dataset.registro }); return; }
    if (btn.dataset.cancelar) {
      modal({ titulo: "Cancelar audiencia", confirmar: "Confirmar cancelación", volver: "Volver", peligro: true, simbolo: "close",
        contenido: `<p>¿Confirmas la cancelación de la audiencia ${escapar(btn.dataset.cancelar)}? La demanda volverá a aparecer en la agenda para programarla de nuevo.</p>`,
        aceptar: async () => { await datos.cancelar(btn.dataset.cancelar); await pintar(); aviso("La demanda regresó a la agenda sin programar."); }
      });
    }
  };
  window.addEventListener("pageshow", pintar);
  pintar();
  if (aud) window.setInterval(() => { if (!document.hidden) pintar(); }, 30000);
  if (agenda && params.has("programar")) {
    const folio = params.get("programar");
    const materia = params.get("materia");
    history.replaceState(null, "", url("agenda"));
    datos.listarAgenda().then(lista => {
      const caso = lista.find(x => x.folio === folio && (!materia || x.materia === materia));
      if (caso) programar(caso.folio, caso.materia);
    }).catch(err => aviso(err.message));
  }
}

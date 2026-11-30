import * as datos from "./datos.js";
import { $, ruta, url, params, icono, insignia, enlaceIcono, botonTabla, fechaCorta, escapar, aviso, modal } from "./ui.js";

export function iniciarListado() {
  const aud = ruta === "audiencias";
  const agenda = ruta === "agenda";
  const form = $("#filtros");
  function acciones(e,a) {
    const ficha = enlaceIcono("Ver detalles", url("expediente",{folio:e.folio,desde:ruta}),"eye");
    if (!aud) {
      const programar = botonTabla("Programar audiencia", "calendar", "principal", {programar:e.folio});
      return (agenda ? programar : "") + ficha;
    }
    const registrar = a.estado === "En proceso"
      ? enlaceIcono("Registrar",url("registro",{id:a.id}),"gavel","principal")
      : botonTabla("Registrar (solo disponible en proceso)", "gavel", "", {}, true);
    return enlaceIcono("Agenda",url("agenda",{programar:e.folio}),"calendar","dorado")
      + enlaceIcono("Detalles",url("audiencia",{id:a.id}),"eye") + registrar
      + botonTabla("Cancelar", "close", "cancelar", {cancelar:a.id});
  }
  function pintar() {
    const filtros = Object.fromEntries(new FormData(form));
    if(aud) $(".fecha-texto").textContent = filtros.fecha ? filtros.fecha.split("-").reverse().join("/") : "dd/mm/aaaa";
    const lista = aud ? datos.listarAudiencias(filtros) : datos.listarExpedientes(filtros);
    $("#filas").innerHTML = lista.map(item => {
      const e = aud ? datos.consultarExpediente(item.folio) : item;
      const [p,q] = datos.partes(e,aud);
      return `<tr><th scope="row" class="folio">${e.folio}</th><td>${e.materia}</td>
      <td class="td-partes"><strong>${escapar(p.nombre)}</strong><small>vs. ${escapar(q.nombre)}</small></td>
      ${aud ? `<td><strong class="sin-corte">${fechaCorta(item.fecha)}</strong><small>${icono("clock")} ${item.hora} h</small></td><td>${datos.mesas[e.materia]}</td>` : ""}
      <td>${insignia(item.estado)}</td><td><div class="acciones-fila">${acciones(e,item)}</div></td></tr>`;
    }).join("");
    const n = lista.length;
    const entidad = aud ? "audiencia" : agenda ? "expediente" : "demanda";
    $("#contador").textContent = n+" "+entidad+(n===1?"":"s")+" "+(agenda?"mostrado":"mostrada")+(n===1?"":"s");
    const vacio = $("#vacio");
    vacio.hidden = !!n;
    if(!n) {
      vacio.innerHTML = `${icono(aud ? "calendar" : "file")}<p>No hay ${entidad}s con estos filtros</p><button class="texto-enlace" id="limpiar">Restablecer filtros</button>`;
      $("#limpiar").onclick = () => { form.reset(); form.elements.materia.focus(); };
    }
  }
  function programar(folio) {
    const e = datos.consultarExpediente(folio);
    if(!e) return;
    modal({ titulo:"Programar audiencia", leyenda:folio+" · Materia "+e.materia, confirmar:"Confirmar programación",
      contenido:`<div class="dos-columnas"><label>Fecha<span class="fecha-control"><input required class="form-control" name="fecha" type="date" max="9999-12-31"><span class="fecha-texto" aria-hidden="true">dd/mm/aaaa</span></span></label><label>Hora<input required class="form-control" type="time" name="hora"></label></div>
      <label class="mt-3">Mesa asignada<input class="form-control" readonly value="${datos.mesas[e.materia]}"><small>La mesa se asigna automáticamente según la materia.</small></label>`,
      aceptar: f => { const a = datos.programar(folio,f.get("fecha"),f.get("hora")); pintar(); aviso("Audiencia de "+folio+" programada para "+a.fecha+" a las "+a.hora+" h"); }
    });
    const fecha = $("#dialogo input[type=date]");
    fecha.oninput = () => fecha.nextElementSibling.textContent = fecha.value ? fecha.value.split("-").reverse().join("/") : "dd/mm/aaaa";
  }
  form.onsubmit = e => e.preventDefault();
  form.addEventListener("input",pintar);
  form.addEventListener("change",pintar);
  form.addEventListener("reset",event => {
    event.preventDefault();
    for (const control of form.querySelectorAll("input, select")) control.value = "";
    pintar();
  });
  $("#filas").onclick = evt => {
    const btn = evt.target.closest("button");
    if(btn?.dataset.programar) programar(btn.dataset.programar);
    if(btn?.dataset.cancelar) {
      const a = datos.consultarAudiencia(btn.dataset.cancelar);
      modal({titulo:"Cancelar audiencia", confirmar:"Confirmar cancelación", volver:"Volver", peligro:true, simbolo:"close",
        contenido:`<p>¿Confirmas la cancelación de la audiencia <b>${a.folio}</b>? Esta acción la retirará de la agenda activa.</p>`,
        aceptar: () => { datos.cancelar(a.id); pintar(); aviso("Audiencia "+a.folio+" cancelada"); }
      });
    }
  };
  window.addEventListener("storage",pintar);
  window.addEventListener("pageshow",pintar);
  pintar();
  if(agenda && params.has("programar")) {
    const folio = params.get("programar");
    history.replaceState(null,"",url("agenda"));
    programar(folio);
  }
}

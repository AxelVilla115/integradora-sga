import * as datos from "./datos.js?v=abogado-api-1";
import { $, ruta, params, url, escapar, insignia, fechaCorta, bloqueDatos, datosSesion,
  historial, listaSolicitudesPerito, montarPestanas, aviso } from "./ui.js";
import { iniciarEditor, contenidoSeguro } from "./editor.js";

function ausente(mensaje) {
  $("#ficha").innerHTML = `<section class="panel lectura"><h1>${escapar(mensaje)}</h1><a class="volver" href="${url("audiencias")}">Volver a audiencias</a></section>`;
}

async function solicitudesPanel() {
  const solicitudes = await datos.solicitudesPerito();
  return `<p class="panel lectura">El esquema no relaciona las solicitudes de perito con un expediente. Se muestran las solicitudes vinculadas a esta cuenta.</p>${listaSolicitudesPerito(solicitudes)}`;
}

export async function iniciarFicha() {
  try {
    if (ruta === "expediente") {
      const folio = params.get("folio");
      const sesiones = await datos.historial(folio);
      if (!sesiones.length) return ausente("Expediente no encontrado");
      const agenda = params.get("desde") === "agenda";
      $("#regreso").href = url(agenda ? "agenda" : "demandas");
      $("#regreso").textContent = "←　Volver a " + (agenda ? "agenda" : "demandas");
      $("#folio").textContent = folio;
      $("#estados").innerHTML = `<span class="pastilla materia">Materia ${escapar(sesiones[0].materia)}</span>`;
      montarPestanas([["audiencias", "Audiencias"], ["peritaje", "Solicitudes de perito"]], async tab => {
        const panel = $("#panel-tab");
        if (tab === "audiencias") panel.innerHTML = historial(sesiones, true);
        else panel.innerHTML = await solicitudesPanel();
      }, "audiencias");
      return;
    }

    const a = await datos.consultarAudiencia(params.get("id"));
    if (ruta === "audiencia" || ruta === "sesion") {
      $("#estado").innerHTML = insignia(a.estado);
      $("#sesion-datos").innerHTML = datosSesion(a);
      if (ruta === "audiencia") { $("#folio").textContent = a.folio; return; }

      $("#regreso").href = url("expediente", { folio: a.folio, desde: "demandas", tab: "audiencias" });
      $("#regreso").textContent = "←　Volver a audiencias del expediente";
      $("#nombre-sesion").textContent = "Audiencia " + a.id;
      $("#identificador").textContent = a.id + " · Expediente " + a.folio;
      const acta = await datos.leerActa(a.id);
      $("#asistencia-acta").textContent = acta?.asistencia || "Sin registrar";
      $("#estado-acta").textContent = acta?.estado || "Sin acta";
      $("#texto-acta").innerHTML = acta?.contenido ? contenidoSeguro(acta.contenido) : "Sin contenido de acta registrado.";
      $("#imprimir").onclick = () => { window.print(); aviso("Documento listo para guardar como PDF"); };
      return;
    }

    if (ruta !== "registro") return;
    if (!a.activa || a.estado !== "En proceso") return ausente("El acta solo está disponible para audiencias activas en proceso");
    $("#estado-registro").innerHTML = insignia(a.estado);
    $("#resumen").innerHTML = `<dl class="panel cuadricula resumen">${bloqueDatos("Expediente", a.folio)}${bloqueDatos("Materia", a.materia)}
      ${bloqueDatos("Fecha y hora", fechaCorta(a.fecha) + " · " + a.hora + " h")}${bloqueDatos("Mesa asignada", a.mesaCodigo)}</dl>`;
    montarPestanas([["registro", "Acta"], ["datos", "Datos de audiencia"], ["audiencias", "Audiencias del expediente"], ["peritaje", "Solicitudes de perito"]], async tab => {
      const panel = $("#panel-tab"); panel.className = tab === "registro" ? "" : "fondo-tab";
      if (tab === "registro") {
        const acta = await datos.leerActa(a.id);
        iniciarEditor(a.id, acta);
      } else if (tab === "datos") panel.innerHTML = datosSesion(a);
      else if (tab === "audiencias") panel.innerHTML = historial(await datos.historial(a.folio));
      else panel.innerHTML = await solicitudesPanel();
    }, "registro");
  } catch (err) {
    if (err.estado === 404) ausente(err.message);
    else aviso(err.message);
  }
}

import * as datos from "./datos.js";
import { $, ruta, params, url, icono, escapar, insignia, fechaCorta, bloqueDatos, datosSesion,
  tarjetas, peritaje, historial, montarPestanas, aviso, botonTabla } from "./ui.js";
import { iniciarEditor, contenidoSeguro } from "./editor.js";

function ausente(mensaje) {
  $("#ficha").innerHTML = `<section class="panel lectura"><h1>${mensaje}</h1><a class="volver" href="${url("audiencias")}">Volver a audiencias</a></section>`;
}
export function iniciarFicha() {
  if(ruta === "expediente") {
    const e = datos.consultarExpediente(params.get("folio"));
    if(!e) return ausente("Expediente no encontrado");
    const agenda = params.get("desde") === "agenda";
    $("#regreso").href = url(agenda ? "agenda" : "demandas");
    $("#regreso").textContent = "←　Volver a "+(agenda ? "agenda" : "demandas");
    $("#folio").textContent = e.folio;
    $("#estados").innerHTML = `<span class="pastilla materia">Materia ${e.materia}</span>${insignia(e.estado)}`;
    if(agenda) {
      $("#pestanas").remove();
      $("#panel-tab").innerHTML = '<p class="antetitulo">Datos de la demanda</p><h2 class="titulo-grupo">Partes y representantes legales</h2>'+tarjetas(datos.partes(e));
    } else montarPestanas([["partes","Partes"],["audiencias","Audiencias"],["peritaje","Peritaje"]],tab => {
      $("#panel-tab").innerHTML = tab === "partes" ? tarjetas(datos.partes(e))
        : tab === "audiencias" ? historial(datos.historialDemanda(e.folio),e,true) : peritaje(e,false);
    },"partes");
    return;
  }
  let a = datos.consultarAudiencia(params.get("id"));
  if(!a) return ausente("Audiencia no encontrada");
  const e = datos.consultarExpediente(a.folio);
  if(ruta === "sesion") {
    a = datos.historialDemanda(e.folio).find(s => s.id === a.id);
    $("#regreso").href = url("expediente",{folio:e.folio,desde:"demandas",tab:"audiencias"});
    $("#regreso").textContent = "←　Volver a audiencias de la demanda";
    $("#nombre-sesion").textContent = a.nombre;
    $("#identificador").textContent = a.id+" · Expediente "+e.folio;
    $("#estado").innerHTML = insignia(a.estado);
    $("#sesion-datos").innerHTML = datosSesion(e,a);
    const contenido = datos.cargarBorrador(a.id) || datos.leerRegistro(a.id);
    if(contenido) $("#texto-acta").innerHTML = contenidoSeguro(contenido);
    else $("#texto-acta").textContent = a.acta || "Sin sucesos ni acuerdos redactados.";
    $("#imprimir").onclick = () => { window.print(); aviso("Documento listo para guardar como PDF"); };
    return;
  }
  if(ruta === "audiencia") {
    $("#folio").textContent = e.folio;
    $("#estado").innerHTML = insignia(a.estado);
    $("#icono-partes").innerHTML = icono("user");
    $("#partes").innerHTML = tarjetas(datos.partes(e,true),true);
    $("#sesion-datos").innerHTML = datosSesion(e,a);
    return;
  }
  if(a.estado !== "En proceso") return ausente("Registro de actuación no disponible");
  $("#estado-registro").innerHTML = insignia(a.estado);
  $("#resumen").innerHTML = `<dl class="panel cuadricula resumen">${bloqueDatos("Expediente",e.folio)}${bloqueDatos("Materia",e.materia)}${bloqueDatos("Fecha y hora",fechaCorta(a.fecha)+" · "+a.hora+" h")}${bloqueDatos("Mesa asignada",datos.mesas[e.materia])}</dl>`;
  montarPestanas([["registro","Registro"],["datos","Datos de la demanda"],["audiencias","Audiencias"],["peritaje","Peritaje"],["anexos","Anexos"]],tab => {
    const panel = $("#panel-tab"); panel.className = tab === "registro" || tab === "anexos" ? "" : "fondo-tab";
    if(tab === "registro") return iniciarEditor(a.id);
    if(tab === "datos") panel.innerHTML = tarjetas(datos.partes(e,true),true);
    if(tab === "audiencias") panel.innerHTML = historial(datos.historialActuacion(a),e,false);
    if(tab === "peritaje") panel.innerHTML = peritaje(e,true);
    if(tab === "anexos") {
      panel.innerHTML = `<div class="tabla-scroll"><table class="table tabla anexos"><thead><tr><th>Archivo</th><th>Tipo de documento</th><th>Fecha de carga</th><th>Acción</th></tr></thead><tbody>${datos.anexos.map(([nombre,tipo,fecha]) => `<tr><th scope="row">${icono("file")} ${nombre}</th><td>${tipo}</td><td>${fecha}</td><td>${botonTabla("Ver / Descargar", "eye", "", {anexo:nombre})}</td></tr>`).join("")}</tbody></table></div>`;
      panel.querySelectorAll("[data-anexo]").forEach(b => b.onclick = () => aviso("Vista previa de "+b.dataset.anexo));
    }
  },"registro");
}

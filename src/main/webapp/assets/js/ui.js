import {mesas, informe} from "./datos.js";
export const base = document.body.dataset.base;
export const ruta = document.body.dataset.ruta;
export const params = new URLSearchParams(location.search);
export const $ = selector => document.querySelector(selector);
export function url(pagina, query = {}) {
  const cadena = new URLSearchParams(query).toString();
  return base + "/" + pagina + (cadena ? "?" + cadena : "");
}
export function icono(nombre) {
  return `<svg class="icon" aria-hidden="true"><use href="${base}/assets/img/iconos.svg#${nombre}"/></svg>`;
}
export function escapar(texto) {
  return String(texto ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;"}[c]));
}
export function fechaCorta(iso) {
  const [a,m,d] = iso.split("-");
  return d + " " + "ene feb mar abr may jun jul ago sep oct nov dic".split(" ")[Number(m)-1] + " " + a;
}
export function insignia(estado) {
  const estilo = {"Finalizada":"fin","En proceso":"proceso","Pendiente":"pendiente","Cancelada":"cancelada"}[estado];
  return `<span class="pastilla ${estilo}"><i></i>${escapar(estado)}</span>`;
}
export function enlace(texto, destino, icon, estilo = "") {
  return `<a class="btn boton compacto ${estilo}" href="${escapar(destino)}">${icono(icon)}${texto}</a>`;
}
export function enlaceIcono(texto, destino, icon, estilo = "") {
  const etiqueta = escapar(texto);
  return `<a class="btn boton compacto icono ${estilo}" href="${escapar(destino)}" title="${etiqueta}" aria-label="${etiqueta}">${icono(icon)}</a>`;
}
export function botonTabla(texto, icon, estilo = "", datos = {}, deshabilitado = false) {
  const etiqueta = escapar(texto);
  const atributos = Object.entries(datos).map(([k,v]) => ` data-${k}="${escapar(v)}"`).join("");
  return `<button type="button" class="btn boton compacto icono ${estilo}" title="${etiqueta}" aria-label="${etiqueta}"${atributos}${deshabilitado ? " disabled" : ""}>${icono(icon)}</button>`;
}
let temporizador;
export function aviso(texto) {
  const caja = $("#avisos");
  clearTimeout(temporizador);
  caja.textContent = texto;
  caja.classList.add("visible");
  temporizador = setTimeout(() => caja.classList.remove("visible"), 4500);
}
export function modal({titulo, leyenda = "", contenido, confirmar, peligro, simbolo, aceptar, volver = "Cancelar"}) {
  const d = $("#dialogo");
  d.classList.toggle("confirmacion", Boolean(simbolo));
  d.innerHTML = `<form><header class="modal-cab"><div>${simbolo ? `<span class="simbolo aviso-icono ${peligro ? "rojo" : ""}">${icono(simbolo)}</span>` : ""}${leyenda ? `<p class="antetitulo">${escapar(leyenda)}</p>` : ""}<h2 id="titulo-modal">${titulo}</h2></div>${simbolo ? "" : `<button class="icon-btn" type="button" data-cerrar aria-label="Cerrar">${icono("close")}</button>`}</header>
  <div class="modal-cuerpo">${contenido}<p class="error" role="alert" id="error-modal"></p></div>
  <footer class="modal-pie"><button type="button" class="btn boton" data-cerrar>${volver}</button><button type="submit" class="btn boton ${peligro ? "peligro" : "principal"}">${confirmar}</button></footer></form>`;
  d.querySelectorAll("[data-cerrar]").forEach(b => b.onclick = () => d.close());
  d.onclick = e => { if(e.target === d) d.close(); };
  d.querySelector("form").onsubmit = e => {
    e.preventDefault();
    try { aceptar(new FormData(e.target)); d.close(); }
    catch (err) { $("#error-modal").textContent = err.message; }
  };
  d.showModal();
  (d.querySelector("input:enabled:not([readonly])") || d.querySelector("[data-cerrar]")).focus();
}
export function bloqueDatos(titulo, valor) {
  return `<div><dt>${titulo}</dt><dd>${escapar(valor)}</dd></div>`;
}
export function datosSesion(e,a) {
  return `<section class="panel"><header class="banda"><h2>Datos de la sesión</h2></header><dl class="cuadricula">
  ${bloqueDatos("Fecha",fechaCorta(a.fecha))}${bloqueDatos("Hora",a.hora+" h")}${bloqueDatos("Mesa asignada",mesas[e.materia])}${bloqueDatos("Materia",e.materia)}</dl></section>`;
}
export function tarjetas(partes, compactas = false) {
  return `<div class="dos-columnas partes ${compactas ? "internas" : ""}">${partes.map((p,i) => {
    const rol = i ? "Demandado" : "Demandante";
    return `<section class="panel tarjeta-parte">${compactas ? "" : `<header class="banda en-linea"><span class="simbolo">${icono("user")}</span><h3 class="etiqueta">${rol}</h3></header>`}
    <dl>${bloqueDatos(compactas ? rol : "Nombre completo / Razón social",p.nombre)}${bloqueDatos("Representante legal",p.representante)}
    <div class="contactos">${bloqueDatos("Número de celular",p.celular)}${bloqueDatos("Correo electrónico",p.correo)}</div></dl></section>`;
  }).join("")}</div>`;
}
export function peritaje(e, tecnico) {
  if(e.folio !== "JUD-2026-0148") return '<div class="panel lectura">Sin dictamen pericial registrado.</div>';
  return `<div class="peritaje"><article class="panel"><span class="avatar suave">${tecnico ? "LH" : "DL"}</span><h3>${informe.especialista}</h3><p>${informe.area}</p><hr><small>Folio ${informe.folio}</small></article>
  <article class="panel"><div class="antetitulo">${tecnico ? "Dictamen pericial" : "Documento validado"}</div><h3>${tecnico ? "Informe técnico validado" : "Peritaje / Dictamen pericial"}</h3><p>${tecnico ? informe.tecnico : informe.dictamen}</p>${tecnico ? "" : "<small>Contenido de solo lectura</small>"}</article></div>`;
}
export function historial(sesiones,e,conDetalle) {
  return sesiones.map(a => `<article class="panel fila-sesion"><div><b>${a.nombre}</b><small>${a.fecha ? fechaCorta(a.fecha)+" · "+a.hora+" h" : "Fecha sin registrar"}</small></div><span>${mesas[e.materia]}</span>${insignia(a.estado)}${conDetalle ? enlace("Ver detalles",url("sesion",{id:a.id}),"eye") : ""}</article>`).join("");
}
// Los enlaces funcionan con teclado, historial del navegador y URL directa.
export function montarPestanas(opciones, pintar, inicial) {
  const nav = $("#pestanas");
  function mostrar() {
    const actual = new URLSearchParams(location.search).get("tab") || inicial;
    const clave = opciones.some(([id]) => id === actual) ? actual : inicial;
    nav.replaceChildren(...opciones.map(([id,texto]) => {
      const a = document.createElement("a");
      const target = new URL(location.href);
      target.searchParams.set("tab",id);
      a.href = target.href; a.textContent = texto;
      if(id === clave) a.setAttribute("aria-current","page");
      a.onclick = event => {
        if(event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        if(id !== clave) { history.pushState(null,"",target); mostrar(); nav.querySelector("[aria-current]").focus({preventScroll:true}); }
      };
      return a;
    }));
    pintar(clave);
  }
  window.addEventListener("popstate",mostrar);
  mostrar();
}

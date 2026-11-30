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
  const estilo = {"Finalizada":"fin","En proceso":"proceso","Pendiente":"pendiente","Inactiva":"cancelada"}[estado];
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
  d.querySelector("form").onsubmit = async e => {
    e.preventDefault();
    const boton = e.submitter;
    if (boton) boton.disabled = true;
    try { await aceptar(new FormData(e.target)); d.close(); }
    catch (err) { $("#error-modal").textContent = err.message; }
    finally { if (boton) boton.disabled = false; }
  };
  d.showModal();
  (d.querySelector("input:enabled:not([readonly])") || d.querySelector("[data-cerrar]")).focus();
}
export function bloqueDatos(titulo, valor) {
  return `<div><dt>${titulo}</dt><dd>${escapar(valor)}</dd></div>`;
}
export function datosSesion(a) {
  return `<section class="panel"><header class="banda"><h2>Datos de la audiencia</h2></header><dl class="cuadricula">
  ${bloqueDatos("Expediente",a.folio)}${bloqueDatos("Materia",a.materia)}${bloqueDatos("Fecha",fechaCorta(a.fecha))}
  ${bloqueDatos("Hora",a.hora+" h")}${bloqueDatos("Mesa asignada",a.mesaCodigo)}</dl></section>`;
}
export function historial(sesiones, conDetalle = false) {
  if (!sesiones.length) return '<p class="panel lectura">No hay audiencias registradas para este expediente.</p>';
  return sesiones.map(a => `<article class="panel fila-sesion"><div><b>Audiencia ${a.id}</b><small>${fechaCorta(a.fecha)} · ${escapar(a.hora)} h</small></div>
    <span>${escapar(a.mesaCodigo)}</span>${insignia(a.estado)}${conDetalle ? enlace("Ver detalles",url("sesion",{id:a.id}),"eye") : ""}</article>`).join("");
}
export function listaSolicitudesPerito(solicitudes) {
  if (!solicitudes.length) return '<p class="panel lectura">No hay solicitudes de perito registradas para esta cuenta.</p>';
  return `<div class="tabla-scroll"><table class="table tabla"><thead><tr><th>Solicitud</th><th>Motivo</th><th>Fecha</th><th>Estado</th></tr></thead><tbody>${solicitudes.map(s =>
    `<tr><th scope="row">${s.id}</th><td>${escapar(s.motivo)}</td><td>${escapar(s.fecha.replace("T", " ").slice(0, 16))}</td><td>${insignia(s.estado)}</td></tr>`).join("")}</tbody></table></div>`;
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
    Promise.resolve(pintar(clave)).catch(err => aviso(err.message));
  }
  window.addEventListener("popstate",mostrar);
  mostrar();
}

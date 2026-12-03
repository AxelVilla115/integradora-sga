// Utilidades compartidas por las vistas de administración. Reutiliza ui.js del portal.
import { $, base, icono, escapar, aviso, fechaCorta } from "./ui.js";
export { $, icono, escapar, aviso, fechaCorta };

const ESTILO = { Activo: "", Activa: "", Inactivo: "inactivo", Inactiva: "inactivo", Finalizada: "fin", "En curso": "proceso", "En proceso": "proceso", Pendiente: "pendiente" };
export const pastilla = estado => `<span class="pastilla ${ESTILO[estado] ?? ""}"><i></i>${escapar(estado)}</span>`;

// Botón de acción de tabla: solo icono, con title y aria-label descriptivos.
export function botonIcono({ accion, id, icon, titulo, ref = "", estilo = "", deshabilitado = false }) {
  const etiqueta = escapar(ref ? titulo + ": " + ref : titulo);
  return `<button type="button" class="btn boton compacto icono ${estilo}" data-accion="${accion}" data-id="${escapar(id)}" title="${escapar(titulo)}" aria-label="${etiqueta}"${deshabilitado ? " disabled" : ""}>${icono(icon)}</button>`;
}
export const campoLectura = (id, etiqueta, valor) =>
  `<div class="campo"><label for="${id}">${etiqueta}</label><input id="${id}" class="form-control" readonly value="${escapar(valor)}"></div>`;
export const fechaTexto = iso => iso ? iso.split("-").reverse().join("/") : "dd/mm/aaaa";

// Envío asíncrono de un diálogo: bloquea el botón, cierra si todo sale bien y muestra el error del servidor si no.
async function enviar(d, e, aceptar) {
  e.preventDefault();
  const boton = e.submitter;
  if (boton) boton.disabled = true;
  try { await aceptar?.(new FormData(e.target)); d.close(); }
  catch (err) { $("#error-modal").textContent = err.message; }
  finally { if (boton) boton.disabled = false; }
}

// Diálogo de formulario o consulta con la misma estructura que modal() de ui.js. `aceptar` puede ser asíncrono.
export function dialogo({ leyenda, titulo, subtitulo = "", contenido, confirmar, cancelar = "Cancelar", aceptar }) {
  const d = $("#dialogo");
  d.classList.remove("confirmacion");
  const pie = confirmar
    ? `<button type="button" class="btn boton" data-cerrar>${cancelar}</button><button type="submit" class="btn boton principal">${confirmar}</button>`
    : `<button type="button" class="btn boton principal" data-cerrar>Cerrar</button>`;
  d.innerHTML = `<form><header class="modal-cab"><div><p class="antetitulo">${escapar(leyenda)}</p><h2 id="titulo-modal">${titulo}</h2>${subtitulo ? `<small>${subtitulo}</small>` : ""}</div>
  <button class="icon-btn" type="button" data-cerrar aria-label="Cerrar">${icono("close")}</button></header>
  <div class="modal-cuerpo">${contenido}<p class="error" role="alert" id="error-modal"></p></div><footer class="modal-pie">${pie}</footer></form>`;
  d.querySelectorAll("[data-cerrar]").forEach(b => b.onclick = () => d.close());
  d.onclick = e => { if (e.target === d) d.close(); };
  d.querySelector("form").onsubmit = e => enviar(d, e, aceptar);
  d.showModal();
  (d.querySelector("input:enabled:not([readonly]),select:enabled") || d.querySelector("[data-cerrar]")).focus();
}

// Modal de confirmación de estado, idéntico en Abogados, Audiencias y Mesas. `aceptar` puede ser asíncrono.
export function confirmarEstado({ titulo, mensaje, activar, aceptar }) {
  const d = $("#dialogo");
  d.classList.add("confirmacion");
  d.innerHTML = `<form><header class="modal-cab"><div><span class="simbolo aviso-icono ${activar ? "" : "rojo"}">${icono("power")}</span><h2 id="titulo-modal">${titulo}</h2></div></header>
  <div class="modal-cuerpo"><p>${mensaje}</p><p class="error" role="alert" id="error-modal"></p></div>
  <footer class="modal-pie"><button type="button" class="btn boton" data-cerrar>Cancelar</button><button type="submit" class="btn boton ${activar ? "principal" : "peligro"}">Confirmar</button></footer></form>`;
  d.querySelectorAll("[data-cerrar]").forEach(b => b.onclick = () => d.close());
  d.onclick = e => { if (e.target === d) d.close(); };
  d.querySelector("form").onsubmit = e => enviar(d, e, aceptar);
  d.showModal();
  d.querySelector("[data-cerrar]").focus();
}

export function vincularFiltros(form, pintar) {
  let espera;
  form.onsubmit = e => e.preventDefault();
  form.addEventListener("input", () => { clearTimeout(espera); espera = setTimeout(pintar, 250); });
  form.addEventListener("change", () => { clearTimeout(espera); pintar(); });
  form.addEventListener("reset", e => {
    e.preventDefault();
    clearTimeout(espera);
    form.querySelectorAll("input, select").forEach(c => c.value = "");
    pintar();
  });
}
export const contar = (n, s, p, ms, mp) => `${n} ${n === 1 ? s : p} ${n === 1 ? ms : mp}`;
export function estadoVacio(n, form, icon, entidad) {
  const caja = $("#vacio");
  caja.hidden = n > 0;
  if (n) return;
  caja.innerHTML = `${icono(icon)}<p>No hay ${entidad} con estos filtros</p><button type="button" class="texto-enlace" id="limpiar">Restablecer filtros</button>`;
  $("#limpiar").onclick = () => { form.reset(); form.elements[0]?.focus(); };
}

export function fijarOjo(boton, input, visible) {
  input.type = visible ? "text" : "password";
  const t = visible ? "Ocultar contraseña" : "Mostrar contraseña";
  boton.title = t;
  boton.setAttribute("aria-label", t);
  boton.setAttribute("aria-pressed", String(visible));
  boton.querySelector("use").setAttribute("href", `${base}/assets/img/iconos.svg#${visible ? "eyeoff" : "eye"}`);
}
export const alternarOjo = (boton, input) => { boton.onclick = () => fijarOjo(boton, input, input.type === "password"); };

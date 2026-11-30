import * as d from "./admin-datos.js";
import { $, icono, escapar, aviso, pastilla, botonIcono, vincularFiltros, contar, estadoVacio, confirmarEstado, alternarOjo } from "./admin-ui.js";

export function iniciar() {
  const form = $("#filtros"), lista = $("#vista-lista"), vista = $("#vista-form");
  let ticket = 0, items = [];

  async function pintar() {
    const mio = ++ticket;
    let datos;
    try { datos = await d.listarAbogados(Object.fromEntries(new FormData(form))); }
    catch (err) { if (mio === ticket) aviso(err.message); return; }
    if (mio !== ticket) return; // llegó una consulta más reciente
    items = datos;
    $("#filas").innerHTML = items.map(a => {
      const nombre = d.nombreCompleto(a);
      return `<tr><th scope="row" class="folio">${escapar(a.codigo)}</th><td><strong>${escapar(a.nombre)}</strong></td><td>${escapar(a.apellidos)}</td>
      <td>${pastilla(a.activo ? "Activo" : "Inactivo")}</td><td><div class="acciones-fila">
      ${botonIcono({ accion: "estado", id: a.id, icon: "power", ref: nombre, estilo: a.activo ? "cancelar" : "principal", titulo: a.activo ? "Desactivar abogado de audiencia" : "Activar abogado de audiencia" })}
      ${botonIcono({ accion: "editar", id: a.id, icon: "edit", ref: nombre, titulo: "Editar datos" })}
      ${botonIcono({ accion: "detalles", id: a.id, icon: "eye", ref: nombre, titulo: "Detalles" })}</div></td></tr>`;
    }).join("");
    $("#contador").textContent = contar(items.length, "abogado", "abogados", "mostrado", "mostrados");
    estadoVacio(items.length, form, "scale", "abogados");
  }

  function mostrarLista() {
    vista.hidden = true; vista.innerHTML = ""; lista.hidden = false;
    pintar();
    window.scrollTo(0, 0);
  }

  function abrir(modo, a = {}) {
    const lectura = modo === "ver", crear = modo === "crear";
    const campo = (id, etiqueta, nombre, ph, tipo = "text", extra = "") =>
      `<div class="campo"><label for="f-${id}">${etiqueta}</label><input id="f-${id}" class="form-control" name="${nombre}" type="${tipo}" placeholder="${ph}" value="${escapar(a[nombre] ?? "")}" autocomplete="off" ${lectura ? "readonly" : "required"} ${extra}></div>`;
    const sub = lectura ? "Información registrada en modo lectura" : crear ? "Todos los campos son obligatorios" : "La contraseña solo se cambia si escribes una nueva";
    // La contraseña nunca se muestra (el servidor solo guarda su hash). En consulta no se pinta; en edición es opcional.
    const clave = lectura ? "" : `<div class="campo"><label for="f-clave">${crear ? "Contraseña" : "Nueva contraseña (opcional)"}</label><span class="con-acciones"><input id="f-clave" class="form-control" name="clave" type="password" placeholder="${crear ? "Contraseña de acceso" : "Dejar vacío para conservar la actual"}" autocomplete="new-password" ${crear ? 'required minlength="8"' : ""}>
        <span class="botones"><button type="button" id="ojo" class="btn boton compacto icono" title="Mostrar contraseña" aria-label="Mostrar contraseña" aria-pressed="false">${icono("eye")}</button></span></span></div>`;
    vista.innerHTML = `<a href="#" class="volver" id="volver">← &nbsp; Volver</a>
    <h1 class="visually-hidden">${crear ? "Crear abogado de audiencia" : modo === "editar" ? "Editar datos del abogado de audiencia" : "Detalles del abogado de audiencia"}</h1>
    <form class="panel tarjeta-form" id="form-abogado"><header class="identidad"><span class="avatar suave" aria-hidden="true">A</span>
    <div><h2>Información del abogado de audiencia</h2><p>${sub}</p></div>${a.codigo ? `<strong class="pastilla materia">${escapar(a.codigo)}</strong>` : ""}</header>
    <div class="cuerpo-perfil"><div class="dos-columnas">
      ${campo("nombre", "Nombre", "nombre", "Nombre del abogado")}
      ${campo("apellidos", "Apellidos", "apellidos", "Apellidos del abogado")}
      ${campo("correo", "Correo electrónico", "correo", "correo@morelos.gob.mx", "email")}
      ${clave}
      ${campo("curp", "CURP", "curp", "CURP a 18 caracteres", "text", 'maxlength="18" style="text-transform:uppercase"')}
      ${campo("cedula", "Cédula profesional", "cedula", "Número de cédula", "text", 'inputmode="numeric" maxlength="8"')}
    </div><p class="error" id="error-form" role="alert"></p>
    ${lectura ? "" : `<footer class="acciones-form"><button type="button" class="btn boton" id="cancelar">Cancelar</button><button type="submit" class="btn boton principal">Guardar</button></footer>`}</div></form>`;
    if (!lectura) alternarOjo($("#ojo"), $("#f-clave"));
    $("#volver").onclick = e => { e.preventDefault(); mostrarLista(); };
    if (!lectura) {
      $("#cancelar").onclick = () => { mostrarLista(); aviso("Los cambios fueron descartados"); };
      $("#form-abogado").onsubmit = async ev => {
        ev.preventDefault();
        const boton = ev.submitter;
        boton.disabled = true;
        try {
          const datos = Object.fromEntries(new FormData(ev.target));
          if (crear) { const n = await d.crearAbogado(datos); mostrarLista(); aviso("Abogado de audiencia " + n.codigo + " creado correctamente"); }
          else { await d.actualizarAbogado(a.id, datos); mostrarLista(); aviso("Datos del abogado actualizados correctamente"); }
        } catch (err) { $("#error-form").textContent = err.message; boton.disabled = false; }
      };
    }
    lista.hidden = true; vista.hidden = false;
    window.scrollTo(0, 0);
    (vista.querySelector("input:not([readonly])") || $("#volver")).focus();
  }

  function cambiarEstado(a) {
    const nombre = d.nombreCompleto(a), activar = !a.activo;
    confirmarEstado({
      titulo: activar ? "Activar abogado de audiencia" : "Desactivar abogado de audiencia", activar,
      mensaje: `¿Estás seguro de que deseas ${activar ? "activar" : "desactivar"} a <b>${escapar(nombre)}</b>? La cuenta ${activar ? "recuperará el" : "dejará de tener"} acceso al sistema.`,
      aceptar: async () => { await d.alternarAbogado(a.id); pintar(); aviso(nombre + " ahora está " + (activar ? "activa" : "inactiva")); }
    });
  }

  vincularFiltros(form, pintar);
  $("#crear").onclick = () => abrir("crear");
  $("#filas").onclick = async ev => {
    const b = ev.target.closest("button[data-accion]");
    if (!b || b.disabled) return;
    let a;
    try { a = await d.consultarAbogado(b.dataset.id); } catch (err) { aviso(err.message); pintar(); return; } // dato fresco de la BD
    if (b.dataset.accion === "estado") cambiarEstado(a);
    else if (b.dataset.accion === "editar") abrir("editar", a);
    else if (b.dataset.accion === "detalles") abrir("ver", a);
  };
  pintar();
}

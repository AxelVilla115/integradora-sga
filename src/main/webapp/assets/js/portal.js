import * as datos from "./datos.js?v=demanda-resolucion-1";
import * as admin from "./admin-datos.js";
import { $, ruta, params, url, aviso, modal } from "./ui.js";
import { iniciarListado } from "./listados.js?v=demanda-resolucion-1";
import { iniciarFicha } from "./fichas.js?v=demanda-resolucion-1";

function iniciales(cuenta) {
  return (cuenta.nombre + " " + cuenta.apellidos).split(/\s+/).filter(Boolean).slice(0, 2).map(p => p[0]).join("").toUpperCase();
}

async function perfil() {
  const cuenta = await datos.leerPerfil();
  const nombre = cuenta.nombre + " " + cuenta.apellidos;
  $("#perfil-avatar").textContent = iniciales(cuenta);
  $("#perfil-nombre").textContent = nombre;
  $("#perfil-codigo").textContent = cuenta.codigo;
  $("#perfil-estado").textContent = cuenta.activo ? "Cuenta activa" : "Cuenta inactiva";
  $("#nombre").value = cuenta.nombre;
  $("#apellidos").value = cuenta.apellidos;

  const correo = $("#correo"), claveActual = $("#clave-actual"), claveNueva = $("#clave-nueva"), botonEditar = $("#editar-correo");
  function restaurar() {
    correo.value = cuenta.correo; correo.readOnly = true;
    claveActual.value = ""; claveNueva.value = "";
    botonEditar.setAttribute("aria-pressed", "false");
    $("#ayuda-correo").textContent = "Selecciona el lápiz para cambiar el correo.";
  }
  botonEditar.onclick = () => {
    correo.readOnly = !correo.readOnly;
    botonEditar.setAttribute("aria-pressed", String(!correo.readOnly));
    $("#ayuda-correo").textContent = correo.readOnly ? "El correo registrado se conserva." : "Escribe un correo válido.";
    if (!correo.readOnly) correo.focus(); else correo.value = cuenta.correo;
  };
  $("#descartar").onclick = restaurar;
  $("#perfil").onsubmit = async ev => {
    ev.preventDefault();
    const nuevoCorreo = correo.readOnly || correo.value.trim() === cuenta.correo ? undefined : correo.value.trim();
    const nuevaClave = claveNueva.value || undefined;
    if (!nuevoCorreo && !nuevaClave) { aviso("No hay cambios que guardar."); return; }
    if (nuevoCorreo && !datos.EMAIL.test(nuevoCorreo)) { correo.setCustomValidity("Escribe un correo electrónico válido."); correo.reportValidity(); return; }
    if (!claveActual.value) { claveActual.setCustomValidity("Escribe tu contraseña actual."); claveActual.reportValidity(); return; }
    claveActual.setCustomValidity(""); correo.setCustomValidity("");
    const boton = ev.submitter; boton.disabled = true;
    try {
      const actualizada = await datos.guardarPerfil({ claveActual: claveActual.value, correo: nuevoCorreo, claveNueva: nuevaClave });
      Object.assign(cuenta, actualizada);
      restaurar();
      $(".cuenta small").textContent = cuenta.correo;
      aviso("Perfil actualizado correctamente.");
    } catch (err) { aviso(err.message); }
    finally { boton.disabled = false; }
  };
  for (const input of [correo, claveActual, claveNueva]) input.oninput = () => input.setCustomValidity("");
  restaurar();
}

function menu(abierto) {
  document.body.classList.toggle("menu-abierto", abierto);
  $("#menuBtn").setAttribute("aria-expanded", String(abierto));
  $(".velo-menu").hidden = !abierto;
  if (abierto) $("#lateral nav a").focus(); else $("#menuBtn").focus();
}

async function iniciar() {
  if (ruta === "acceso") {
    const form = $("#form-admin");
    let rolEsperado;
    function abrir(rol) {
      rolEsperado = rol;
      form.hidden = false;
      $("#error-acceso").textContent = "";
      form.elements.correo.focus();
    }
    $("#entrar").onclick = () => abrir(datos.ROL_ABOGADO);
    $("#entrar-admin").onclick = () => abrir(admin.ROL_ADMIN);
    $("#cancelar-admin").onclick = () => { form.hidden = true; form.reset(); rolEsperado = null; $("#error-acceso").textContent = ""; };
    form.onsubmit = async ev => {
      ev.preventDefault();
      const boton = ev.submitter, error = $("#error-acceso");
      error.textContent = ""; boton.disabled = true;
      try {
        // El acceso es compartido por ambos portales; usa el cliente común del API de autenticación.
        const cuenta = await admin.iniciarSesion(form.elements.correo.value.trim(), form.elements.clave.value);
        const rolCuenta = String(cuenta.rol ?? "").trim().toUpperCase();
        const rolSolicitado = String(rolEsperado ?? "").trim().toUpperCase();
        if (rolCuenta !== rolSolicitado) {
          await admin.cerrarSesion();
          throw new Error(rolEsperado === datos.ROL_ABOGADO ? "Esta cuenta no tiene acceso al portal del abogado." : "Esta cuenta no tiene acceso al portal de administración.");
        }
        location.replace(url(rolEsperado === datos.ROL_ABOGADO ? "audiencias" : "admin/abogados"));
      } catch (err) { error.textContent = err.message; boton.disabled = false; }
    };
    return;
  }

  let sesion;
  try { sesion = await datos.sesion(); }
  catch (err) { if (err.estado === 401) location.replace(url("acceso")); else aviso(err.message); return; }
  if (sesion.rol !== datos.ROL_ABOGADO) { location.replace(url("acceso")); return; }

  try {
    const cuenta = await datos.leerPerfil();
    $(".cuenta .avatar").textContent = iniciales(cuenta);
    $(".cuenta b").textContent = cuenta.nombre + " " + cuenta.apellidos;
    $(".cuenta small").textContent = cuenta.correo;
  } catch (err) { aviso(err.message); return; }

  const seccion = ({ expediente: params.get("desde") === "agenda" ? "agenda" : "demandas", sesion: "demandas", audiencia: "audiencias", registro: "audiencias" })[ruta] || ruta;
  document.querySelector('[data-nav="' + seccion + '"]')?.setAttribute("aria-current", "page");
  $("#menuBtn").onclick = () => menu(!document.body.classList.contains("menu-abierto"));
  $(".velo-menu").onclick = () => menu(false);
  document.addEventListener("keydown", e => { if (e.key === "Escape" && document.body.classList.contains("menu-abierto") && !$("#dialogo").open) menu(false); });
  $("#salir").onclick = () => modal({ titulo: "¿Cerrar sesión?", simbolo: "exit",
    contenido: "<p>¿Quieres cerrar tu sesión del Sistema de Gestión de Audiencias?</p>", confirmar: "Cerrar sesión",
    aceptar: async () => { await datos.cerrarSesion(); location.replace(url("acceso")); }
  });

  if (["audiencias", "demandas", "agenda"].includes(ruta)) iniciarListado();
  else if (ruta === "perfil") perfil().catch(err => aviso(err.message));
  else iniciarFicha();
  document.title = ($("main h1")?.textContent || "Portal del abogado de audiencia") + " · SGA";
}

window.addEventListener("pageshow", e => { if (e.persisted) location.reload(); });
iniciar().catch(err => aviso(err.message));

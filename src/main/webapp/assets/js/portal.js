import * as datos from "./datos.js";
import { $, ruta, params, url, aviso, modal } from "./ui.js";
import { iniciarListado } from "./listados.js";
import { iniciarFicha } from "./fichas.js";
import * as admin from "./admin-datos.js";

function perfil() {
  const input = $("#correo");
  function edicion(activa) {
    input.readOnly = !activa;
    input.setCustomValidity("");
    $("#ayuda-correo").textContent = activa ? "El campo está habilitado. Ingresa un correo válido antes de guardar." : "Selecciona el icono de edición para modificar este correo.";
    $("#editar-correo").setAttribute("aria-pressed",String(activa));
    if(activa) { input.focus(); }
    else input.value = datos.leerCorreo();
  }
  edicion(false);
  $("#editar-correo").onclick = () => edicion(input.readOnly);
  $("#descartar").onclick = () => { edicion(false); $("#editar-correo").focus(); };
  input.oninput = () => input.setCustomValidity("");
  $("#perfil").onsubmit = ev => {
    ev.preventDefault();
    if(input.readOnly) return;
    try { datos.actualizarPerfil(input.value); edicion(false); aviso("Correo electrónico actualizado correctamente"); }
    catch(err) { input.setCustomValidity(err.message); input.reportValidity(); }
  };
}
function iniciar() {
  if(!datos.sesionAbierta() && ruta !== "acceso") { location.replace(url("acceso")); return; }
  if(ruta === "acceso") {
    $("#entrar").onclick = () => { datos.cambiarSesion(true); location.replace(url("audiencias")); };
    const formAdmin = $("#form-admin");
    $("#entrar-admin").onclick = () => { formAdmin.hidden = false; formAdmin.elements.correo.focus(); };
    $("#cancelar-admin").onclick = () => { formAdmin.hidden = true; formAdmin.reset(); $("#error-acceso").textContent = ""; };
    formAdmin.onsubmit = async ev => {
      ev.preventDefault();
      const boton = ev.submitter, error = $("#error-acceso");
      error.textContent = "";
      boton.disabled = true;
      try {
        const c = await admin.iniciarSesion(formAdmin.elements.correo.value.trim(), formAdmin.elements.clave.value);
        if (c.rol !== admin.ROL_ADMIN) { await admin.cerrarSesion(); throw new Error("Esta cuenta no tiene acceso al portal de administración."); }
        location.replace(url("admin/abogados"));
      } catch (err) { error.textContent = err.message; boton.disabled = false; }
    };
    return;
  }
  const seccion = ({expediente: params.get("desde")==="agenda" ? "agenda" : "demandas", sesion:"demandas", audiencia:"audiencias", registro:"audiencias"})[ruta] || ruta;
  document.querySelector('[data-nav="'+seccion+'"]')?.setAttribute("aria-current","page");
  function menu(abierto) {
    document.body.classList.toggle("menu-abierto",abierto);
    $("#menuBtn").setAttribute("aria-expanded",String(abierto));
    $(".velo-menu").hidden = !abierto;
    if(abierto) $("#lateral nav a").focus(); else $("#menuBtn").focus();
  }
  $("#menuBtn").onclick = () => menu(!document.body.classList.contains("menu-abierto"));
  $(".velo-menu").onclick = () => menu(false);
  document.addEventListener("keydown",e => { if(e.key === "Escape" && document.body.classList.contains("menu-abierto") && !$("#dialogo").open) menu(false); });
  $("#salir").onclick = () => modal({titulo:"¿Cerrar sesión?",simbolo:"exit",contenido:"<p>¿Estás seguro de que deseas cerrar tu sesión en el Sistema de Gestión de Audiencias?</p>",confirmar:"Cerrar sesión",aceptar:() => { datos.cambiarSesion(false); location.replace(url("acceso")); }});
  if(["audiencias","demandas","agenda"].includes(ruta)) iniciarListado();
  else if(ruta === "perfil") perfil();
  else iniciarFicha();
  document.title = ($("main h1")?.textContent || "Portal del abogado de audiencia")+" · SGA";
}
window.addEventListener("pageshow",e => {
  if(e.persisted) location.reload();
});
window.addEventListener("storage",() => {
  if(!datos.sesionAbierta() && ruta !== "acceso") location.replace(url("acceso"));
});
iniciar();

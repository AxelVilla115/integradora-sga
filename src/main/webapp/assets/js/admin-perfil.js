import * as d from "./admin-datos.js";
import { $, aviso, fijarOjo, alternarOjo } from "./admin-ui.js";

export async function iniciar() {
  const correo = $("#correo"), clave = $("#clave"), actual = $("#clave-actual"), filaActual = $("#fila-actual"),
    lapizCorreo = $("#editar-correo"), lapizClave = $("#editar-clave"), ojo = $("#ver-clave");
  let guardado;
  try { guardado = await d.leerPerfil(); } catch (err) { aviso(err.message); return; }

  function pintarCuenta() {
    $("#perfil-avatar").textContent = guardado.correo.charAt(0).toUpperCase();
    $("#perfil-cargo").textContent = guardado.cargo || "Administrador";
    $("#perfil-meta").textContent = guardado.correo + (guardado.ultimoAcceso ? " • Último acceso: " + guardado.ultimoAcceso.replace("T", " ").slice(0, 16) : "");
  }
  function ayudas() {
    $("#ayuda-correo").textContent = correo.readOnly ? "Selecciona el icono de edición para modificar este correo." : "El correo está habilitado para edición.";
    $("#ayuda-clave").textContent = clave.readOnly ? "Selecciona el lápiz para escribir una nueva contraseña." : "Mínimo 8 caracteres, un número y un carácter especial.";
    lapizCorreo.setAttribute("aria-pressed", String(!correo.readOnly));
    lapizClave.setAttribute("aria-pressed", String(!clave.readOnly));
    filaActual.hidden = correo.readOnly && clave.readOnly; // la contraseña actual solo se pide al editar
  }
  function bloquear() {
    correo.readOnly = true; clave.readOnly = true;
    correo.value = guardado.correo; clave.value = ""; actual.value = "";
    correo.setCustomValidity(""); clave.setCustomValidity(""); actual.setCustomValidity("");
    fijarOjo(ojo, clave, false);
    pintarCuenta();
    ayudas();
  }
  bloquear();
  alternarOjo(ojo, clave);
  lapizCorreo.onclick = () => {
    correo.readOnly = !correo.readOnly;
    if (correo.readOnly) { correo.value = guardado.correo; correo.setCustomValidity(""); } else correo.focus();
    ayudas();
  };
  lapizClave.onclick = () => {
    clave.readOnly = !clave.readOnly;
    if (clave.readOnly) { clave.value = ""; clave.setCustomValidity(""); } else clave.focus();
    ayudas();
  };
  for (const c of [correo, clave, actual]) c.oninput = () => c.setCustomValidity("");
  $("#descartar").onclick = () => { bloquear(); aviso("Los cambios fueron descartados"); };
  $("#perfil").onsubmit = async ev => {
    ev.preventDefault();
    if (correo.readOnly && clave.readOnly) { aviso("No hay cambios que guardar"); return; }
    const invalido = (campo, msg) => { campo.setCustomValidity(msg); campo.reportValidity(); };
    if (!correo.readOnly && !d.EMAIL.test(correo.value.trim())) return invalido(correo, "Escribe un correo electrónico válido.");
    if (!clave.readOnly && clave.value.length < 8) return invalido(clave, "La contraseña debe tener al menos 8 caracteres.");
    if (!actual.value) return invalido(actual, "Escribe tu contraseña actual para guardar los cambios.");
    const boton = ev.submitter;
    boton.disabled = true;
    try {
      guardado = await d.guardarPerfil({
        claveActual: actual.value,
        correo: correo.readOnly ? undefined : correo.value.trim(),
        claveNueva: clave.readOnly ? undefined : clave.value
      });
      const correoLateral = document.querySelector(".cuenta small");
      const avatarLateral = document.querySelector(".cuenta .avatar");
      if (correoLateral) correoLateral.textContent = guardado.correo;
      if (avatarLateral) avatarLateral.textContent = guardado.correo.charAt(0).toUpperCase();
      bloquear();
      aviso("Datos de la cuenta actualizados correctamente");
    } catch (err) { aviso(err.message); }
    finally { boton.disabled = false; }
  };
}

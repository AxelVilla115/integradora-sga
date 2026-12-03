import * as datos from "./admin-datos.js?v=mesa-materias-2";
import { $, ruta, url, aviso } from "./ui.js";
import * as abogados from "./admin-abogados.js";
import * as audiencias from "./admin-audiencias.js";
import * as mesas from "./admin-mesas.js?v=mesa-materias-2";
import * as perfil from "./admin-perfil.js";

const VISTAS = { "admin-abogados": abogados, "admin-audiencias": audiencias, "admin-mesas": mesas, "admin-perfil": perfil };

async function iniciar() {
  // La sesión vive en el servidor (cookie de sesión). Sin sesión de administrador se vuelve a la pantalla de acceso.
  let cuenta;
  try { cuenta = await datos.sesion(); }
  catch (err) {
    if (err.estado === 401 || err.estado === 403) location.replace(url("acceso"));
    else aviso(err.message);
    return;
  }
  if (cuenta.rol !== datos.ROL_ADMIN) { location.replace(url("acceso")); return; }

  $(".cuenta .avatar").textContent = cuenta.correo.charAt(0).toUpperCase();
  $(".cuenta b").textContent = cuenta.cargo || "Administrador";
  $(".cuenta small").textContent = cuenta.correo;

  document.querySelector('[data-nav="' + ruta.replace("admin-", "") + '"]')?.setAttribute("aria-current", "page");
  function menu(abierto) {
    document.body.classList.toggle("menu-abierto", abierto);
    $("#menuBtn").setAttribute("aria-expanded", String(abierto));
    $(".velo-menu").hidden = !abierto;
    if (abierto) $("#lateral nav a").focus(); else $("#menuBtn").focus();
  }
  $("#menuBtn").onclick = () => menu(!document.body.classList.contains("menu-abierto"));
  $(".velo-menu").onclick = () => menu(false);
  document.addEventListener("keydown", e => {
    if (e.key === "Escape" && document.body.classList.contains("menu-abierto") && !$("#dialogo").open) menu(false);
  });
  $("#salir").onclick = async () => {
    try { await datos.cerrarSesion(); } catch { /* si falla, igualmente se vuelve al acceso */ }
    aviso("Sesión cerrada de forma segura");
    setTimeout(() => location.replace(url("acceso")), 1000);
  };
  VISTAS[ruta]?.iniciar();
  document.title = ($("main h1")?.textContent || "Portal de administración") + " · SGA";
}
window.addEventListener("pageshow", e => { if (e.persisted) location.reload(); });
iniciar();

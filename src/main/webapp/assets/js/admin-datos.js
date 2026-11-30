// Cliente del API REST del portal de administración (/api/auth y /api/admin). Ya no hay datos locales:
// toda la información viene de la base de datos a través del backend. Todas las funciones son asíncronas.
import { base } from "./ui.js";

export const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const ROL_ADMIN = "ADMIN_AUDIENCIAS";

export class ErrorApi extends Error {
  constructor(mensaje, estado) { super(mensaje); this.estado = estado; }
}

async function api(metodo, ruta, cuerpo) {
  let res;
  try {
    res = await fetch(base + "/api" + ruta, {
      method: metodo, credentials: "same-origin",
      headers: cuerpo === undefined ? {} : { "Content-Type": "application/json" },
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo)
    });
  } catch { throw new ErrorApi("No se pudo conectar con el servidor.", 0); }
  const datos = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) {
    if (res.status === 401 && ruta !== "/auth/login") location.replace(base + "/acceso");
    throw new ErrorApi(datos?.error ?? "Error inesperado del servidor (" + res.status + ").", res.status);
  }
  return datos;
}
const consulta = filtros => {
  const p = new URLSearchParams();
  for (const [k, v] of Object.entries(filtros ?? {})) if (v) p.set(k, v);
  return p.size ? "?" + p : "";
};

// ---- Sesión
export const sesion = () => api("GET", "/auth/sesion");
export const iniciarSesion = (correo, clave) => api("POST", "/auth/login", { correo, clave });
export const cerrarSesion = () => api("POST", "/auth/logout", {});

// ---- Abogados de audiencia
export const nombreCompleto = a => a.nombre + " " + a.apellidos;
export const todosAbogados = () => api("GET", "/admin/abogados");
export const listarAbogados = f => api("GET", "/admin/abogados" + consulta({ id: f?.id, nombre: f?.nombre }));
export const consultarAbogado = id => api("GET", "/admin/abogados/" + id);
export const crearAbogado = datos => api("POST", "/admin/abogados", datos);
export const actualizarAbogado = (id, datos) => api("PUT", "/admin/abogados/" + id, datos);
export const alternarAbogado = id => api("PATCH", "/admin/abogados/" + id + "/estado", {});

// ---- Mesas y materias
let materiasCache;
export const materias = () => materiasCache ??= api("GET", "/admin/materias").catch(e => { materiasCache = undefined; throw e; });
export const todasMesas = () => api("GET", "/admin/mesas");
export const listarMesas = f => api("GET", "/admin/mesas" + consulta({ id: f?.id, materia: f?.materia }));
export const consultarMesa = id => api("GET", "/admin/mesas/" + id);
export const crearMesa = materia => api("POST", "/admin/mesas", { materia });
export const actualizarMesa = (id, materia) => api("PUT", "/admin/mesas/" + id, { materia });
export const alternarMesa = id => api("PATCH", "/admin/mesas/" + id + "/estado", {});

// ---- Audiencias
export const listarAudiencias = f => api("GET", "/admin/audiencias" + consulta({ materia: f?.materia, estado: f?.estado, fecha: f?.fecha }));
export const consultarAudiencia = id => api("GET", "/admin/audiencias/" + id);
export const actualizarAudiencia = (id, { fecha, hora, abogadoId, mesaId }) => api("PUT", "/admin/audiencias/" + id, { fecha, hora, abogadoId, mesaId });
export const alternarAudiencia = id => api("PATCH", "/admin/audiencias/" + id + "/estado", {});

// ---- Perfil de la cuenta
export const leerPerfil = () => api("GET", "/admin/perfil");
export const guardarPerfil = ({ claveActual, correo, claveNueva }) => api("PUT", "/admin/perfil", { claveActual, correo, claveNueva });

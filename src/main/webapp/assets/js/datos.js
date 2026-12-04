// Cliente API del portal del abogado. No almacena cuentas ni datos del dominio en el navegador.
import { base } from "./ui.js";

export const ROL_ABOGADO = "ABOGADO_AUDIENCIAS";
export const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export class ErrorApi extends Error {
  constructor(mensaje, estado) { super(mensaje); this.estado = estado; }
}

async function api(metodo, ruta, cuerpo) {
  let res;
  try {
    res = await fetch(base + "/api" + ruta, {
      method: metodo,
      credentials: "same-origin",
      headers: cuerpo === undefined ? {} : { "Content-Type": "application/json" },
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo)
    });
  } catch { throw new ErrorApi("No se pudo conectar con el servidor.", 0); }
  const datos = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) {
    if (res.status === 401) location.replace(base + "/acceso");
    throw new ErrorApi(datos?.error ?? "Error inesperado del servidor (" + res.status + ").", res.status);
  }
  return datos;
}

const query = valores => {
  const p = new URLSearchParams();
  for (const [k, v] of Object.entries(valores ?? {})) if (v) p.set(k, v);
  return p.size ? "?" + p : "";
};

export const sesion = () => api("GET", "/auth/sesion");
export const iniciarSesion = (correo, clave) => api("POST", "/auth/login", { correo, clave });
export const cerrarSesion = () => api("POST", "/auth/logout", {});
export const listarAudiencias = () => api("GET", "/abogado/audiencias");
export const consultarAudiencia = id => api("GET", "/abogado/audiencias/" + encodeURIComponent(id));
export const anexosAudiencia = id => api("GET", "/abogado/audiencias/" + encodeURIComponent(id) + "/anexos");
export const listarExpedientes = () => api("GET", "/abogado/expedientes");
export const listarAgenda = () => api("GET", "/abogado/agenda");
export const listarDemandas = () => api("GET", "/abogado/demandas");
export const consultarDemanda = (folio, audienciaId) => api("GET", "/abogado/demandas/" + encodeURIComponent(folio) + (audienciaId == null ? "" : "?audienciaId=" + encodeURIComponent(audienciaId)));
export const opcionesSolicitudPerito = () => api("GET", "/abogado/peritajes/opciones");
export const solicitarPerito = (audienciaId, folio, datos) => api("POST", "/abogado/audiencias/" + encodeURIComponent(audienciaId) + "/solicitud-perito/" + encodeURIComponent(folio), datos);
export const historial = folio => api("GET", "/abogado/expedientes/" + encodeURIComponent(folio) + "/audiencias");
export const listarMesas = materia => api("GET", "/abogado/mesas" + query({ materia }));
export const programar = datos => api("POST", "/abogado/audiencias", datos);
export const cancelar = id => api("PATCH", "/abogado/audiencias/" + encodeURIComponent(id) + "/cancelar", {});
export const finalizarAudiencia = id => api("PATCH", "/abogado/audiencias/" + encodeURIComponent(id) + "/finalizar", {});
export const reprogramar = (id, datos) => api("PUT", "/abogado/audiencias/" + encodeURIComponent(id) + "/reprogramar", datos);
export const leerActa = id => api("GET", "/abogado/audiencias/" + encodeURIComponent(id) + "/acta");
export const guardarActa = (id, datos) => api("PUT", "/abogado/audiencias/" + encodeURIComponent(id) + "/acta", datos);
export const leerPerfil = () => api("GET", "/abogado/perfil");
export const guardarPerfil = datos => api("PUT", "/abogado/perfil", datos);

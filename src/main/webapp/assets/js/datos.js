// Semilla de la demostración. Las variantes de rotulación corresponden a vistas distintas.
export const mesas = Object.freeze({
  Judicial: "Mesa 1 - Judicial", Familiar: "Mesa 2 - Familiar",
  Mercantil: "Mesa 3 - Mercantil", Social: "Mesa 4 - Social"
});

const parte = (nombre, representante = "Sin registrar", celular = "Sin registrar", correo = "Sin registrar") =>
  ({ nombre, representante, celular, correo });
const expedientes = [
  { folio: "JUD-2026-0148", materia: "Judicial", estado: "En proceso",
    demandante: parte("Fiscalía General del Estado de Morelos", "Lic. Adriana Salazar Cortés", "777 312 4580", "adriana.salazar@fge.morelos.gob.mx"),
    demandado: parte("Carlos Mendoza Ruiz", "Lic. Fernando Robles Ortega", "777 245 9013", "carlos.mendoza@email.com"),
    variante: [{nombre: "Fiscalía del Estado", representante: "Lic. Verónica Salazar Gómez"}, {representante: "Lic. Alejandro Cortés Méndez"}] },
  { folio: "FAM-2026-0087", materia: "Familiar", estado: "En proceso",
    demandante: parte("Mariana López Silva"), demandado: parte("Roberto Díaz Cruz") },
  { folio: "MER-2026-0031", materia: "Mercantil", estado: "Finalizada",
    demandante: parte("Comercializadora del Sur, S.A.", "Lic. Mónica Reyes Aguilar", "777 329 8146", "juridico@comercializadoradelsur.mx"),
    demandado: parte("Grupo Altavista, S.A. de C.V.", "Lic. Arturo Esquivel Núñez", "777 416 2058", "legal@grupoaltavista.mx"),
    variante: [{nombre: "Comercializadora del Sur"}, {nombre: "Grupo Altavista, S.A."}] },
  { folio: "SOC-2026-0024", materia: "Social", estado: "Finalizada",
    demandante: parte("Ana Sofía Beltrán"), demandado: parte("Servicios Integrales MX") },
  { folio: "JUD-2026-0156", materia: "Judicial", estado: "En proceso",
    demandante: parte("Estado de Morelos"), demandado: parte("Eduardo Salgado Torres") },
  { folio: "FAM-2026-0094", materia: "Familiar", estado: "En proceso",
    demandante: parte("Patricia Campos Vega"), demandado: parte("Miguel Ángel Ríos") }
];

const control = "Se declaró abierta la audiencia y se verificó la presencia de las partes y sus representantes legales. La autoridad judicial calificó de legal la detención, resolvió sobre las medidas cautelares solicitadas y notificó a las partes los plazos procesales aplicables. Ambas representaciones manifestaron quedar enteradas.";
const iniciales = [
  ["AUD-0002", "2026-11-28", "22:07", "En proceso", "Audiencia intermedia"],
  ["AUD-0003", "2026-11-29", "09:30", "Pendiente", "Audiencia familiar"],
  ["AUD-0004", "2026-11-30", "11:00", "Pendiente", "Audiencia mercantil"],
  ["AUD-0005", "2026-12-01", "10:00", "Finalizada", "Audiencia social"],
  ["AUD-0006", "2026-12-02", "13:00", "Pendiente", "Audiencia judicial"],
  ["AUD-0007", "2026-12-03", "08:30", "Finalizada", "Audiencia familiar"]
].map(([id, fecha, hora, estado, nombre], i) => ({id, fecha, hora, estado, nombre, folio: expedientes[i].folio}));
const judicial = expedientes[0].folio;
const historica = {id:"AUD-0001", folio:judicial, fecha:"2026-11-04", hora:"10:00", estado:"Finalizada", nombre:"Audiencia de control", acta: control};
const prefijo = "sga.demo.v1.";
const claveSesion = prefijo + "sesion";
const claveAudiencia = prefijo + "audiencia.";
const claveBorrador = prefijo + "borrador.";
const leer = (k, defecto) => {
  const valor = localStorage.getItem(k);
  return valor === null ? defecto : JSON.parse(valor);
};
const guardar = (k, valor) => localStorage.setItem(k, JSON.stringify(valor));
function todasLasSesiones() {
  const sesiones = new Map(iniciales.map(a => [a.id, a]));
  for (const k of Object.keys(localStorage).filter(k => k.startsWith(claveAudiencia))) {
    const a = leer(k, null);
    if (a && a.id && consultarExpediente(a.folio)) sesiones.set(a.id, a);
  }
  return [...sesiones.values()].sort((a,b) => (a.fecha + a.hora + a.id).localeCompare(b.fecha + b.hora + b.id));
}
function coincide(objeto, filtros) {
  return (!filtros.materia || objeto.materia === filtros.materia)
    && (!filtros.estado || objeto.estado === filtros.estado)
    && (!filtros.fecha || objeto.fecha === filtros.fecha)
    && objeto.folio.toLowerCase().includes((filtros.folio || "").trim().toLowerCase());
}
export function consultarExpediente(folio) { return expedientes.find(e => e.folio === folio); }
export function listarExpedientes(filtros = {}) { return expedientes.filter(e => coincide(e, filtros)); }
export function listarAudiencias(filtros = {}) {
  return todasLasSesiones().filter(a => !a.cancelada && coincide({...a, materia: consultarExpediente(a.folio).materia}, filtros));
}
export function consultarAudiencia(id) {
  return id === historica.id ? historica : todasLasSesiones().find(a => a.id === id);
}
export function historialDemanda(folio) {
  const sesiones = todasLasSesiones().filter(a => a.folio === folio);
  if (folio !== judicial) return sesiones;
  return [historica, ...sesiones.map(a => a.id === "AUD-0002" ? {...a, hora:"10:00"} : a)]
    .sort((a,b) => (a.fecha+a.hora).localeCompare(b.fecha+b.hora));
}
export function historialActuacion(a) {
  const previa = a.folio === judicial ? [
    {nombre:"Audiencia inicial", fecha:"", hora:"", estado:"Finalizada"},
    {nombre:"Audiencia de control", fecha:"2026-11-07", hora:"22:07", estado:"Finalizada"}
  ] : [];
  return [...previa, {...a, nombre:"Audiencia actual"}];
}
export function partes(e, deAudiencia = false) {
  return [e.demandante, e.demandado].map((p, i) => ({...p, ...(deAudiencia ? e.variante?.[i] : {})}));
}
export function programar(folio, fecha, hora) {
  if (!consultarExpediente(folio)) throw new Error("No se encontró el expediente.");
  const fechaReal = new Date(fecha + "T12:00:00Z");
  if (!/^\d{4}-\d{2}-\d{2}$/.test(fecha) || !/^([01]\d|2[0-3]):[0-5]\d$/.test(hora)
      || Number.isNaN(fechaReal.getTime()) || fechaReal.toISOString().slice(0,10) !== fecha)
    throw new Error("Selecciona una fecha y una hora válidas.");
  const a = {id:"AUD-" + crypto.randomUUID(), folio, fecha, hora, estado:"Pendiente", nombre:"Audiencia programada"};
  guardar(claveAudiencia + a.id, a);
  return a;
}
export function cancelar(id) {
  const a = consultarAudiencia(id);
  if (!a || a.id === historica.id) throw new Error("No se encontró la audiencia activa.");
  guardar(claveAudiencia + id, {...a, cancelada:true, estado:"Cancelada"});
}
export function leerRegistro(id) { return leer(prefijo + "registro." + id, ""); }
export function cargarBorrador(id) { return leer(claveBorrador + id, ""); }
export function guardarBorrador(id, html) {
  const a = consultarAudiencia(id);
  if (a?.estado !== "En proceso") throw new Error("Esta audiencia ya no admite cambios.");
  guardar(claveBorrador + id, html);
}
export const leerCorreo = () => leer(prefijo + "perfil.correo", "juan.reyes@morelos.gob.mx");
export function actualizarPerfil(correo) {
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo.trim())) throw new Error("Escribe un correo electrónico válido.");
  guardar(prefijo + "perfil.correo", correo.trim());
}
export const sesionAbierta = () => leer(claveSesion, true);
export const cambiarSesion = abierta => guardar(claveSesion, abierta);
export const anexos = [
  ["Escrito_inicial_demanda.pdf","Demanda","08 ene 2026"],
  ["Pruebas_documentales.pdf","Medios de prueba","12 ene 2026"],
  ["Identificaciones_partes.pdf","Identificación","14 ene 2026"]
];
export const informe = {
  especialista:"Dra. Lucía Hernández Valle", area:"Psicología forense", folio:"PER-PSI-0264",
  dictamen:"El peritaje concluye que la persona evaluada conserva capacidad para comprender los hechos y participar en el procedimiento. Se identificaron indicadores de estrés situacional sin afectación cognitiva significativa.",
  tecnico:"El dictamen integra los hallazgos técnicos, la metodología aplicada y las conclusiones periciales vinculadas al expediente."
};

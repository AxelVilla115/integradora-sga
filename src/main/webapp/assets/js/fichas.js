import * as datos from "./datos.js?v=demanda-resolucion-1";
import { $, ruta, params, url, icono, escapar, insignia, fechaCorta, bloqueDatos, datosSesion,
  historial, montarPestanas, aviso, modal } from "./ui.js?v=demanda-resolucion-1";
import { iniciarEditor, contenidoSeguro } from "./editor.js?v=demanda-resolucion-1";

function ausente(mensaje) {
  $("#ficha").innerHTML = `<section class="panel lectura"><h1>${escapar(mensaje)}</h1><a class="volver" href="${url("audiencias")}">Volver a audiencias</a></section>`;
}

function partesDemanda(datosRegistro) {
  const vacio = {nombre:"", representante:"", telefono:"", correo:""};
  const normalizar = valor => String(valor ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]/g, "");
  const esObjeto = valor => valor && typeof valor === "object";
  let raiz;
  try {
    raiz = typeof datosRegistro === "string" ? JSON.parse(datosRegistro) : datosRegistro;
    if (typeof raiz === "string") raiz = JSON.parse(raiz);
  } catch { raiz = null; }
  const rol = valor => {
    const clave = normalizar(valor);
    if (clave.includes("demandante") || clave.includes("actora") || clave.includes("actor")
        || clave.includes("promovente") || clave.includes("solicitante") || clave.includes("claimant")) return "demandante";
    if (clave.includes("demandado") || clave.includes("demandada") || clave.includes("demandados")
        || clave.includes("demandada") || clave.includes("defendant")) return "demandado";
    return null;
  };
  const candidatos = {demandante:null, demandado:null};
  const recorrer = (valor, contexto = "") => {
    if (Array.isArray(valor)) { valor.forEach(item => recorrer(item, contexto)); return; }
    if (!esObjeto(valor)) return;
    const tipo = rol(valor.tipoParte ?? valor.tipo ?? valor.calidad ?? valor.caracter ?? "");
    if (tipo && !candidatos[tipo]) candidatos[tipo] = valor;
    for (const [clave, hijo] of Object.entries(valor)) {
      const parte = rol(clave) || rol(contexto);
      if (parte && esObjeto(hijo) && !Array.isArray(hijo) && !candidatos[parte]) candidatos[parte] = hijo;
      if (parte && typeof hijo === "string" && hijo.trim() && !candidatos[parte]) candidatos[parte] = {nombreCompleto:hijo};
      if (parte && Array.isArray(hijo) && !candidatos[parte]) {
        const encontrado = hijo.find(item => esObjeto(item) && !Array.isArray(item));
        const texto = hijo.find(item => typeof item === "string" && item.trim());
        if (encontrado) candidatos[parte] = encontrado;
        else if (texto) candidatos[parte] = {nombreCompleto:texto};
      }
      recorrer(hijo, parte || contexto);
    }
  };
  recorrer(raiz);
  const recuperarCamposPlanos = tipo => {
    const plano = {};
    const buscar = valor => {
      if (!esObjeto(valor)) return;
      if (Array.isArray(valor)) { valor.forEach(buscar); return; }
      for (const [clave, dato] of Object.entries(valor)) {
        const k = normalizar(clave);
        const rolActual = rol(k);
        if (rolActual === tipo && !esObjeto(dato) && String(dato ?? "").trim()) {
          const marca = tipo === "demandante" ? /(demandante|actora|actor|promovente|solicitante|claimant)/ : /(demandado|demandada|demandados|defendant)/;
          const campo = k.replace(marca, "");
          if (campo) plano[campo] = dato;
        } else if (rol(k.slice(-tipo.length)) === tipo && !esObjeto(dato) && String(dato ?? "").trim()) {
          const campo = k.replace(tipo === "demandante" ? /(demandante|actora|actor|promovente|solicitante|claimant)$/ : /(demandado|demandada|demandados|defendant)$/, "");
          if (campo) plano[campo] = dato;
        }
        buscar(dato);
      }
    };
    buscar(raiz);
    return Object.keys(plano).length ? plano : null;
  };
  for (const tipo of ["demandante", "demandado"]) candidatos[tipo] ||= recuperarCamposPlanos(tipo);
  const tomar = (objeto, claves) => {
    let resultado;
    const buscar = valor => {
      if (resultado || !esObjeto(valor)) return;
      if (Array.isArray(valor)) { valor.forEach(buscar); return; }
      for (const [clave, hijo] of Object.entries(valor)) {
        if (claves.has(normalizar(clave)) && !esObjeto(hijo) && String(hijo ?? "").trim()) { resultado = String(hijo).trim(); return; }
      }
      Object.values(valor).forEach(buscar);
    };
    buscar(objeto);
    return resultado || "";
  };
  const armar = objeto => {
    if (typeof objeto === "string") return {...vacio, nombre:objeto.trim()};
    if (!esObjeto(objeto) || Array.isArray(objeto)) return vacio;
    const razon = tomar(objeto, new Set(["nombrecompleto", "razonsocial", "nombrepersona", "nombre", "nombres"]));
    const apellidos = tomar(objeto, new Set(["apellidos"])) || [
      tomar(objeto, new Set(["apellidopaterno", "primerapellido"])),
      tomar(objeto, new Set(["apellidomaterno", "segundoapellido"]))
    ].filter(Boolean).join(" ");
    let representante = tomar(objeto, new Set(["representantelegal", "representante", "apoderado", "nombrerepresentante"].map(normalizar)));
    if (!representante) {
      const buscarRepresentante = valor => {
        if (!esObjeto(valor)) return null;
        if (Array.isArray(valor)) { for (const item of valor) { const r = buscarRepresentante(item); if (r) return r; } return null; }
        for (const [clave, hijo] of Object.entries(valor)) {
          if (["representantelegal", "representante", "apoderado"].includes(normalizar(clave)) && esObjeto(hijo)) {
            const nombre = tomar(hijo, new Set(["nombrecompleto", "nombre", "nombres", "razonsocial"]));
            const apellidosRep = tomar(hijo, new Set(["apellidos"])) || [
              tomar(hijo, new Set(["apellidopaterno", "primerapellido"])),
              tomar(hijo, new Set(["apellidomaterno", "segundoapellido"]))
            ].filter(Boolean).join(" ");
            if (nombre || apellidosRep) return [nombre, apellidosRep].filter(Boolean).join(" ");
          }
          const r = buscarRepresentante(hijo); if (r) return r;
        }
        return null;
      };
      representante = buscarRepresentante(objeto) || "";
    }
    return {
      nombre: [razon, apellidos].filter(Boolean).join(" "),
      representante,
      telefono: tomar(objeto, new Set(["celular", "telefonocelular", "telefono", "telefonooficina", "movil"])),
      correo: tomar(objeto, new Set(["correo", "correoelectronico", "email", "mail"])),
      domicilio: tomar(objeto, new Set(["domicilio", "direccion", "direccioncompleta"]))
    };
  };
  const partes = {demandante: armar(candidatos.demandante), demandado: armar(candidatos.demandado)};
  const tieneDatos = p => [p.nombre, p.representante, p.telefono, p.correo, p.domicilio].some(Boolean);
  if (!tieneDatos(partes.demandante) && !tieneDatos(partes.demandado))
    return `<section class="panel lectura">No hay información de partes registrada para esta demanda.</section>`;
  return `<section class="panel participantes"><header><div><h2>Partes y representantes legales</h2><small>Personas vinculadas al expediente</small></div></header>
    <div class="dos-columnas">${["demandante", "demandado"].filter(tipo => tieneDatos(partes[tipo])).map(tipo => {
      const p = partes[tipo];
      const dato = v => escapar(v || "Sin registrar");
      return `<article class="panel internas tarjeta-parte"><dl>
        <div><dt>${tipo === "demandante" ? "Demandante" : "Demandado"}</dt><dd>${dato(p.nombre)}</dd></div>
        <div><dt>Representante legal</dt><dd>${dato(p.representante)}</dd></div>
        <div class="contactos"><div><dt>Teléfono</dt><dd>${dato(p.telefono)}</dd></div><div><dt>Correo electrónico</dt><dd>${dato(p.correo)}</dd></div></div>
        ${p.domicilio ? `<div class="contactos"><div><dt>Domicilio</dt><dd>${dato(p.domicilio)}</dd></div></div>` : ""}
      </dl></article>`;
    }).join("")}</div></section>`;
}

function panelPeritajes(demanda) {
  const peritajes = demanda.peritajes || [];
  if (!peritajes.length) return `<section class="panel solicitud-perito"><div class="solicitud-perito-contenido">${icono("user")}
    <h2>Sin perito asignado</h2><p>Este expediente todavía no cuenta con un especialista.</p>
    ${demanda.solicitudPeritoEnviada
      ? '<button type="button" class="btn boton principal" disabled>Solicitud enviada</button>'
      : '<button type="button" class="btn boton principal" id="solicitar-perito">Solicitar perito</button>'}
    </div></section>`;
  return peritajes.map(p => {
    const nombre = p.nombre || "Perito sin nombre registrado";
    const iniciales = nombre.split(/\s+/).map(x => x[0]).slice(0, 2).join("");
    const dato = valor => escapar(valor ?? "Sin registrar");
    const documento = p.documentoDisponible && p.idDictamen != null
      ? `<iframe class="visor-peritaje" title="Documento del dictamen de ${escapar(nombre)}" src="${url(`api/abogado/demandas/${encodeURIComponent(demanda.folio)}/peritajes/${p.idDictamen}/documento`)}"></iframe>`
      : `<div class="panel lectura placeholder-documento"><b>Documento no disponible</b><span>No se encontró el PDF o la imagen del peritaje.</span></div>`;
    return `<section class="peritaje-registro"><div class="peritaje">
      <article class="panel ficha-perito"><span class="avatar-perito">${escapar(iniciales || "P")}</span><h3>${escapar(nombre)}</h3><p>${dato(p.especialidad)}</p><dl class="datos-perito">
        <div><dt>Cédula profesional</dt><dd>${dato(p.cedula)}</dd></div><div><dt>Teléfono</dt><dd>${dato(p.telefono)}</dd></div>
        <div><dt>Correo electrónico</dt><dd>${dato(p.correo)}</dd></div><div><dt>Municipio</dt><dd>${dato(p.municipio)}</dd></div>
        <div><dt>Disponibilidad</dt><dd>${p.disponible ? "Disponible" : "No disponible"}</dd></div><div><dt>Carga activa</dt><dd>${Number(p.cargaActiva) || 0}</dd></div>
      </dl><small class="folio-perito">Folio ${dato(p.folioSolicitud)}</small></article>
      <article class="panel descripcion-peritaje"><p class="antetitulo">DICTAMEN PERICIAL</p><h3>Peritaje / Dictamen pericial</h3>
        <p>${dato(p.descripcion || "No se ha registrado una descripción del peritaje.")}</p>
        <small>Estado: ${dato(p.estadoRevision)}${p.fechaEntrega ? ` · Entregado: ${escapar(p.fechaEntrega.slice(0, 10))}` : ""}</small>
      </article></div><div class="documento-peritaje">${documento}</div></section>`;
  }).join("");
}

function pintarPanelPeritaje(panel, demanda) {
  panel.innerHTML = panelPeritajes(demanda);
  const boton = $("#solicitar-perito");
  if (!boton) return;
  boton.onclick = async () => {
    try {
      const opciones = await datos.opcionesSolicitudPerito();
      if (!opciones.municipios.length || !opciones.especialidades.length) {
        aviso("No hay municipios o especialidades disponibles para solicitar un perito.");
        return;
      }
      const hoy = new Date();
      const fechaMinima = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate());
      const fechaTexto = fecha => `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, "0")}-${String(fecha.getDate()).padStart(2, "0")}`;
      modal({
        titulo: "Solicitar perito", leyenda: "Expediente " + escapar(demanda.folio), confirmar: "Enviar solicitud",
        contenido: `<div class="dos-columnas solicitud-perito-campos">
          <label>Municipio de la demanda<select class="form-select" name="municipioId" required><option value="">Selecciona un municipio</option>${opciones.municipios.map(x => `<option value="${x.id}">${escapar(x.nombre)}</option>`).join("")}</select></label>
          <label>Especialidad<select class="form-select" name="especialidadId" required><option value="">Selecciona una especialidad</option>${opciones.especialidades.map(x => `<option value="${x.id}">${escapar(x.nombre)}</option>`).join("")}</select></label>
        </div><label class="campo-solicitud-perito">Juzgado de origen<input class="form-control" name="juzgado" maxlength="150" required placeholder="Nombre del juzgado"></label>
        <label class="campo-solicitud-perito">Descripción del caso<textarea class="form-control area-solicitud-perito" name="descripcion" required placeholder="Describe brevemente el caso y el peritaje requerido"></textarea></label>
        <label class="campo-solicitud-perito">Fecha límite<input class="form-control" type="date" name="fechaLimite" min="${fechaTexto(fechaMinima)}" required></label>`,
        aceptar: async f => {
          const datosSolicitud = Object.fromEntries(f);
          datosSolicitud.municipioId = Number(datosSolicitud.municipioId);
          datosSolicitud.especialidadId = Number(datosSolicitud.especialidadId);
          await datos.solicitarPerito(demanda.folio, datosSolicitud);
          pintarPanelPeritaje(panel, await datos.consultarDemanda(demanda.folio));
          aviso("La solicitud de perito fue enviada.");
        }
      });
      const formulario = $("#dialogo form");
      const botonEnviar = formulario?.querySelector('button[type="submit"]');
      const validarSolicitud = () => {
        if (botonEnviar) botonEnviar.disabled = !formulario.checkValidity()
          || !String(formulario.elements.juzgado.value).trim()
          || !String(formulario.elements.descripcion.value).trim();
      };
      formulario?.addEventListener("input", validarSolicitud);
      formulario?.addEventListener("change", validarSolicitud);
      validarSolicitud();
    } catch (err) { aviso(err.message); }
  };
}

function panelAnexos(anexos, audienciaId) {
  if (!anexos.length) return '<section class="panel lectura anexos-vacios"><h2>Anexos de la audiencia</h2><p>No hay anexos disponibles para esta audiencia.</p></section>';
  const tamano = bytes => {
    if (bytes < 1024) return bytes + " B";
    const unidades = ["KB", "MB", "GB"];
    let valor = bytes / 1024, i = 0;
    while (valor >= 1024 && i < unidades.length - 1) { valor /= 1024; i++; }
    return valor.toFixed(valor >= 10 ? 0 : 1) + " " + unidades[i];
  };
  return `<div class="panel tabla-panel"><div class="tabla-scroll"><table class="table tabla anexos"><thead><tr><th>Archivo</th><th>Tipo de documento</th><th>Fecha de carga</th><th>Tamaño</th><th>Acción</th></tr></thead><tbody>${anexos.map(anexo => {
    let destino = "";
    try {
      const u = new URL(anexo.urlArchivo);
      if (["https:", "http:"].includes(u.protocol)) destino = escapar(u.href);
    } catch {
      if (anexo.urlArchivo && !anexo.urlArchivo.startsWith("//"))
        destino = escapar(url(`api/abogado/audiencias/${audienciaId}/anexos/${anexo.id}/documento`));
    }
    const fecha = anexo.fechaCarga ? escapar(anexo.fechaCarga.replace("T", " ").slice(0, 16)) : "Sin fecha";
    const accion = destino ? `<a class="btn boton compacto" href="${destino}" target="_blank" rel="noopener noreferrer">${icono("eye")}Ver / Descargar</a>` : '<span class="texto-secundario">Archivo no disponible</span>';
    return `<tr><th scope="row">${escapar(anexo.nombreArchivo)}</th><td>${escapar(anexo.tipoDocumento)}</td><td>${fecha}</td><td>${tamano(Number(anexo.tamanoBytes) || 0)}</td><td>${accion}</td></tr>`;
  }).join("")}</tbody></table></div></div>`;
}


export async function iniciarFicha() {
  try {
    if (ruta === "expediente") {
      const folio = params.get("folio");
      const demanda = await datos.consultarDemanda(folio);
      const sesiones = await datos.historial(folio);
      const agenda = params.get("desde") === "agenda";
      $("#regreso").href = url(agenda ? "agenda" : "demandas");
      $("#regreso").textContent = "←　Volver a " + (agenda ? "agenda" : "demandas");
      $("#folio").textContent = folio;
      const estado = sesiones.find(s => s.activa && (s.estado === "En curso" || s.estado === "En proceso"))?.estado
        || sesiones.find(s => s.activa && s.estado === "Pendiente")?.estado
        || (sesiones.length && sesiones.every(s => s.estado === "Finalizada") ? "Finalizada" : null);
      $("#estados").innerHTML = `<span class="pastilla materia">Materia ${escapar(demanda.materia)}</span>${estado ? insignia(estado) : ""}${demanda.resolucionEmitida ? '<span class="indicador-resolucion">Resolución emitida</span>' : ""}`;
      const pestanas = agenda
        ? [["partes", "Partes"]]
        : [["partes", "Partes"], ["audiencias", "Audiencias"], ["peritaje", "Peritaje"]];
      if (agenda) {
        const nav = $("#pestanas");
        nav.hidden = true;
        $("#panel-tab").innerHTML = partesDemanda(demanda.datosRegistro);
      } else montarPestanas(pestanas, async tab => {
        const panel = $("#panel-tab");
        if (tab === "partes") panel.innerHTML = partesDemanda(demanda.datosRegistro);
        else if (tab === "audiencias") panel.innerHTML = historial(sesiones, true);
        else pintarPanelPeritaje(panel, demanda);
      }, params.get("tab") || "partes");
      return;
    }

    let a = await datos.consultarAudiencia(params.get("id"));
    if (ruta === "audiencia") {
      const demanda = await datos.consultarDemanda(a.folio);
      $("#regreso").href = url("audiencias");
      $("#regreso").textContent = "←　Volver a audiencias";
      $("#folio").textContent = a.folio;
      $("#estados").innerHTML = insignia(a.estado);
      $("#pestanas").hidden = true;
      const asignado = a.abogadoNombre ? `<section class="panel abogado"><p class="antetitulo">Abogado de audiencia encargado</p><strong>${escapar(a.abogadoNombre)}</strong></section>` : "";
      $("#panel-tab").innerHTML = `${partesDemanda(demanda.datosRegistro)}${asignado}${datosSesion(a)}`;
      return;
    }
    if (ruta === "sesion") {
      $("#estado").innerHTML = insignia(a.estado);
      $("#sesion-datos").innerHTML = datosSesion(a);
      $("#regreso").href = url("expediente", { folio: a.folio, desde: "demandas", tab: "audiencias" });
      $("#regreso").textContent = "←　Volver a audiencias del expediente";
      $("#nombre-sesion").textContent = "Audiencia " + a.id;
      $("#identificador").textContent = a.id + " · Expediente " + a.folio;
      const acta = await datos.leerActa(a.id);
      $("#estado-acta").textContent = acta?.estado || "Sin acta";
      const indicadorActa = $("#indicador-resolucion-acta");
      indicadorActa.hidden = !(acta?.resolutiva && acta.estado?.toLowerCase() === "cerrada");
      $("#texto-acta").innerHTML = acta?.contenido ? contenidoSeguro(acta.contenido) : "Sin contenido de acta registrado.";
      $("#imprimir").onclick = () => { window.print(); aviso("Documento listo para guardar como PDF"); };
      return;
    }

    if (ruta !== "registro") return;
    if (a.estado !== "En curso" && a.estado !== "En proceso")
      return ausente(a.estado === "Finalizada"
        ? "Esta audiencia ya fue finalizada y su acta está disponible en los detalles."
        : "El registro de sucesos se habilitará cuando llegue la fecha y hora de inicio de la audiencia.");
    $("#estado-registro").innerHTML = insignia(a.estado);
    const botonFinalizar = $("#finalizar-audiencia");
    botonFinalizar.hidden = false;
    botonFinalizar.onclick = () => {
      const esResolutiva = $("#acta-resolutiva")?.checked === true;
      modal({
      titulo: "Finalizar audiencia", confirmar: "Finalizar audiencia", volver: "Seguir en audiencia",
      contenido: `<p>¿Confirmas que deseas finalizar la audiencia ${escapar(a.folio)}? Se guardará el registro y ya no podrá editarse.</p>${esResolutiva ? "<p><strong>El acta es resolutiva:</strong> la demanda y todas sus audiencias quedarán desactivadas.</p>" : ""}`,
      aceptar: async () => {
        const editor = $("#editor");
        if (!editor?.textContent.trim()) throw new Error("Escribe y guarda el registro de sucesos antes de finalizar.");
        acta = await datos.guardarActa(a.id, {
          contenido: contenidoSeguro(editor.innerHTML), resolutiva: $("#acta-resolutiva").checked
        });
        a = await datos.finalizarAudiencia(a.id);
        $("#estado-registro").innerHTML = insignia(a.estado);
        botonFinalizar.disabled = true;
        editor.contentEditable = "false";
        $(".barra-editor")?.querySelectorAll("button,select").forEach(control => control.disabled = true);
        const resolutiva = $("#acta-resolutiva"); if (resolutiva) resolutiva.disabled = true;
        const guardar = $("#guardar-acta"); if (guardar) guardar.disabled = true;
        const reprogramar = $("#reprogramar-audiencia"); if (reprogramar) reprogramar.disabled = true;
        aviso("La audiencia fue finalizada y el acta quedó cerrada.");
      }
      });
    };
    const [demanda, sesiones, actaInicial] = await Promise.all([
      datos.consultarDemanda(a.folio), datos.historial(a.folio), datos.leerActa(a.id)
    ]);
    let acta = actaInicial;
    function pintarResumen() {
      $("#resumen").innerHTML = `${bloqueDatos("Expediente", a.folio)}${bloqueDatos("Materia", a.materia)}
        ${bloqueDatos("Fecha y hora", fechaCorta(a.fecha) + " · " + a.hora + " h")}${bloqueDatos("Mesa asignada", a.mesaCodigo)}`;
      $("#estado-registro").innerHTML = insignia(a.estado);
    }
    pintarResumen();
    montarPestanas([["registro", "Registro"], ["demanda", "Datos de la demanda"], ["audiencias", "Audiencias"], ["peritaje", "Peritaje"], ["anexos", "Anexos"]], async tab => {
      const panel = $("#panel-tab");
      panel.className = tab === "registro" ? "" : "fondo-tab";
      botonFinalizar.hidden = tab !== "registro" || a.estado === "Finalizada";
      if (tab === "registro") {
        iniciarEditor(a.id, acta);
        if (a.estado === "Finalizada") {
          const editor = $("#editor"); if (editor) editor.contentEditable = "false";
          $(".barra-editor")?.querySelectorAll("button,select").forEach(control => control.disabled = true);
          const resolutiva = $("#acta-resolutiva"); if (resolutiva) resolutiva.disabled = true;
          const guardar = $("#guardar-acta"); if (guardar) guardar.disabled = true;
          const reprogramar = $("#reprogramar-audiencia"); if (reprogramar) reprogramar.disabled = true;
          botonFinalizar.disabled = true;
        }
        $("#reprogramar-audiencia").onclick = () => modal({
          titulo: "Reprogramar audiencia", leyenda: "Programación de sesión", confirmar: "Confirmar reprogramación",
          contenido: `<div class="panel datos-reprogramacion"><b>${escapar(a.folio)}</b><small>Materia: ${escapar(a.materia)}</small></div>
            <div class="dos-columnas campos-reprogramacion"><label>Fecha<input class="form-control" type="date" name="fecha" required value="${escapar(a.fecha)}"></label>
            <label>Hora<input class="form-control" type="time" name="hora" required value="${escapar(a.hora)}"></label></div>
            <label class="mesa-reprogramacion">Mesa asignada<input class="form-control" value="${escapar(a.mesaCodigo + " · " + a.materia)}" readonly><small>La mesa asignada no puede modificarse.</small></label>`,
          aceptar: async f => {
            a = await datos.reprogramar(a.id, { fecha: f.get("fecha"), hora: f.get("hora") });
            if (a.estado === "Pendiente") {
              location.replace(url("audiencias"));
              return;
            }
            pintarResumen(); aviso("La audiencia quedó reprogramada para " + fechaCorta(a.fecha) + " a las " + a.hora + " h.");
          }
        });
      } else if (tab === "demanda") panel.innerHTML = partesDemanda(demanda.datosRegistro);
      else if (tab === "audiencias") panel.innerHTML = historial(sesiones);
      else if (tab === "peritaje") pintarPanelPeritaje(panel, demanda);
      else panel.innerHTML = panelAnexos(await datos.anexosAudiencia(a.id), a.id);
    }, params.get("tab") || "registro");
  } catch (err) {
    if (err.estado === 404) ausente(err.message);
    else aviso(err.message);
  }
}

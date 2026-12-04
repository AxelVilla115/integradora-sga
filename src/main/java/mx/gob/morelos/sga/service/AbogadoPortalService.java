package mx.gob.morelos.sga.service;

import java.time.LocalDate;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import mx.gob.morelos.sga.dao.AbogadoPortalDAO;
import mx.gob.morelos.sga.dao.AuditoriaDAO;
import mx.gob.morelos.sga.dao.AudienciaDAO;
import mx.gob.morelos.sga.dao.Tx;
import mx.gob.morelos.sga.dao.UsuarioDAO;
import mx.gob.morelos.sga.model.AbogadoCuenta;
import mx.gob.morelos.sga.model.AnexoPortal;
import mx.gob.morelos.sga.model.ActaPortal;
import mx.gob.morelos.sga.model.Audiencia;
import mx.gob.morelos.sga.model.AudienciaPortal;
import mx.gob.morelos.sga.model.ExpedientePortal;
import mx.gob.morelos.sga.model.DocumentoPeritaje;
import mx.gob.morelos.sga.model.DemandaDetallePortal;
import mx.gob.morelos.sga.model.Mesa;
import mx.gob.morelos.sga.model.OpcionesPeritaje;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.ArchivoPeritaje;
import mx.gob.morelos.sga.util.Validador;

/** Casos de uso y autorización de datos para el abogado autenticado. */
public final class AbogadoPortalService {
    private final AbogadoPortalDAO dao = new AbogadoPortalDAO();
    private final UsuarioDAO usuarios = new UsuarioDAO();
    private final AudienciaDAO audiencias = new AudienciaDAO();

    public AbogadoCuenta perfil(long idUsuario) {
        return Tx.leer(c -> requerirCuenta(dao.perfil(c, idUsuario)));
    }

    public AbogadoCuenta actualizarPerfil(long idUsuario, String claveActual, String correo, String claveNueva) {
        Tx.escribir(c -> {
            requerirCuenta(dao.perfil(c, idUsuario));
            usuarios.actualizarCuenta(c, idUsuario, claveActual, correo, claveNueva);
            return null;
        });
        return perfil(idUsuario);
    }

    public List<AudienciaPortal> audiencias(long idUsuario) {
        return Tx.escribir(c -> {
            audiencias.sincronizarEstados(c);
            return dao.audiencias(c, requerirIdAbogado(dao.perfil(c, idUsuario))).stream()
                    .filter(a -> "Finalizada".equalsIgnoreCase(a.estado())
                            || (a.activa() && !"Sin programar".equalsIgnoreCase(a.estado()))).toList();
        });
    }

    public AudienciaPortal audiencia(long idUsuario, long idAudiencia) {
        return Tx.escribir(c -> {
            audiencias.sincronizarEstados(c);
            AudienciaPortal a = dao.audiencia(c, idAudiencia, requerirIdAbogado(dao.perfil(c, idUsuario)));
            if (a == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            return a;
        });
    }

    public List<AnexoPortal> anexosAudiencia(long idUsuario, long idAudiencia) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            if (dao.audiencia(c, idAudiencia, idAbogado) == null)
                throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            return dao.anexosAudiencia(c, idAudiencia, idAbogado);
        });
    }

    public DocumentoPeritaje documentoAnexo(long idUsuario, long idAudiencia, long idAnexo) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            AnexoPortal anexo = dao.anexoAudiencia(c, idAudiencia, idAnexo, idAbogado);
            if (anexo == null) throw ApiException.noEncontrada("No se encontró el anexo de esta audiencia.");
            DocumentoPeritaje archivo = ArchivoPeritaje.abrir(anexo.urlArchivo(), anexo.nombreArchivo());
            if (archivo == null) throw ApiException.noEncontrada("El archivo del anexo no está disponible.");
            return archivo;
        });
    }

    public List<ExpedientePortal> expedientes(long idUsuario) {
        return Tx.leer(c -> dao.expedientes(c, requerirIdAbogado(dao.perfil(c, idUsuario))));
    }

    public List<ExpedientePortal> agenda(long idUsuario) {
        return Tx.leer(c -> dao.agenda(c, requerirIdAbogado(dao.perfil(c, idUsuario))));
    }

    public List<ExpedientePortal> demandas(long idUsuario) {
        return Tx.leer(c -> dao.demandas(c, requerirIdAbogado(dao.perfil(c, idUsuario))));
    }

    public DemandaDetallePortal demanda(long idUsuario, String folio) {
        return demanda(idUsuario, folio, null);
    }

    public DemandaDetallePortal demanda(long idUsuario, String folio, Long idAudiencia) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            ExpedientePortal demanda = dao.demandas(c, idAbogado).stream().filter(d -> d.folio().equals(folio)).findFirst()
                    .orElseThrow(() -> ApiException.noEncontrada("No se encontró la demanda registrada."));
            if (idAudiencia != null) {
                var audiencia = dao.audiencia(c, idAudiencia, idAbogado);
                if (audiencia == null || !audiencia.folio().equals(folio)) throw ApiException.noEncontrada("No se encontró la audiencia.");
            }
            return new DemandaDetallePortal(demanda.folio(), demanda.materia(), demanda.totalAudiencias(),
                    demanda.pendientes(), dao.descripcionHechos(c, folio), dao.datosRegistro(c, folio),
                    dao.peritajes(c, folio, idAudiencia), idAudiencia != null && dao.solicitudPeritoEnviada(c, folio, idAudiencia), dao.resolucionEmitida(c, folio));
        });
    }

    public OpcionesPeritaje opcionesSolicitudPerito(long idUsuario) {
        return Tx.leer(c -> {
            requerirIdAbogado(dao.perfil(c, idUsuario));
            return new OpcionesPeritaje(dao.municipiosPeritaje(c));
        });
    }

    public String solicitarPerito(long idUsuario, long idAudiencia, String folio, long idMunicipio,
                                  String descripcion, LocalDate fechaLimite) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            var audiencia = dao.audiencia(c, idAudiencia, idAbogado);
            if (audiencia == null || !audiencia.folio().equals(folio)) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");

            long idRegistro = dao.bloquearRegistroParaSolicitud(c, folio);
            if (dao.solicitudPeritoEnviada(c, folio, idAudiencia))
                throw ApiException.conflicto("Ya existe una solicitud de perito para esta audiencia.");
            if (dao.municipiosPeritaje(c).stream().noneMatch(m -> m.id() == idMunicipio))
                throw ApiException.invalida("Selecciona un municipio válido.");
            String caso = descripcion == null ? "" : descripcion.trim();
            if (caso.isEmpty()) throw ApiException.invalida("Describe el caso para el perito.");
            if (fechaLimite.isBefore(LocalDate.now(Validador.ZONA))) throw ApiException.invalida("La fecha límite no puede ser anterior a hoy.");

            String numeroExpediente = dao.numeroExpediente(c, folio);
            long idAdmin = dao.adminRegistroPeritaje(c);
            String folioSolicitud = "SP-" + idRegistro + "-" + UUID.randomUUID().toString().substring(0, 12);
            dao.insertarSolicitudPeritaje(c, idAudiencia, idAdmin, idMunicipio, folioSolicitud,
                    numeroExpediente, caso, Timestamp.valueOf(fechaLimite.atTime(23, 59, 59)));
            AuditoriaDAO.registrar(c, idUsuario, "PERITAJE", folio, "SOLICITAR",
                    "Solicitud " + folioSolicitud + " para el expediente " + numeroExpediente);
            return folioSolicitud;
        });
    }


    public DocumentoPeritaje documentoPeritaje(long idUsuario, String folio, long idDictamen) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            boolean autorizado = dao.demandas(c, idAbogado).stream().anyMatch(d -> d.folio().equals(folio));
            if (!autorizado) throw ApiException.noEncontrada("No se encontró la demanda.");
            var peritaje = dao.peritajes(c, folio).stream()
                    .filter(p -> p.idDictamen() != null && p.idDictamen() == idDictamen).findFirst()
                    .orElseThrow(() -> ApiException.noEncontrada("No se encontró el documento del peritaje."));
            String ruta = dao.rutaDocumento(c, folio, idDictamen);
            DocumentoPeritaje archivo = ArchivoPeritaje.abrir(ruta, peritaje.nombreArchivo());
            if (archivo == null) throw ApiException.noEncontrada("El documento de peritaje no está disponible.");
            return archivo;
        });
    }

    public List<AudienciaPortal> historial(long idUsuario, String folio) {
        return Tx.escribir(c -> {
            audiencias.sincronizarEstados(c);
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            if (!dao.demandaRegistrada(c, folio, idAbogado)) throw ApiException.noEncontrada("No se encontró la demanda en la mesa asignada a esta cuenta.");
            return dao.audiencias(c, idAbogado).stream().filter(a -> a.folio().equals(folio)).toList();
        });
    }

    public List<Mesa> mesas(long idUsuario, String materia) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            return dao.mesasActivas(c, materia, idAbogado);
        });
    }

    public AudienciaPortal programar(long idUsuario, String folio, String materia, LocalDate fecha, String hora, long idMesa) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            ExpedientePortal caso = dao.demandas(c, idAbogado).stream()
                    .filter(e -> e.activa() && e.folio().equals(folio) && e.materia().equals(materia)).findFirst()
                    .orElseThrow(() -> ApiException.noEncontrada("La demanda ya no está activa o no corresponde a esta cuenta."));
            boolean mesaValida = dao.mesasActivas(c, caso.materia(), idAbogado).stream().anyMatch(m -> m.id() == idMesa);
            if (!mesaValida) throw ApiException.regla("Selecciona una mesa activa asignada a tu cuenta y de la materia de la demanda.");
            Audiencia nueva = audiencias.crear(c, folio, fecha, hora, idMesa, idAbogado, idUsuario);
            return dao.audiencia(c, nueva.id(), idAbogado);
        });
    }

    public AudienciaPortal cancelar(long idUsuario, long idAudiencia) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            audiencias.sincronizarEstados(c);
            AudienciaPortal propia = dao.bloquearAudiencia(c, idAudiencia, idAbogado);
            if (propia == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            audiencias.desprogramar(c, idAudiencia, idUsuario);
            return dao.audiencia(c, idAudiencia, idAbogado);
        });
    }

    public AudienciaPortal finalizar(long idUsuario, long idAudiencia) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            audiencias.sincronizarEstados(c);
            AudienciaPortal propia = dao.bloquearAudiencia(c, idAudiencia, idAbogado);
            if (propia == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            var acta = dao.acta(c, idAudiencia);
            if (acta == null || acta.contenido() == null || acta.contenido().isBlank())
                throw ApiException.regla("Guarda el registro de sucesos antes de finalizar la audiencia.");
            audiencias.finalizar(c, idAudiencia, idUsuario);
            dao.cerrarActa(c, idAudiencia);
            if (acta.resolutiva()) dao.desactivarDemandaResolutiva(c, idAudiencia);
            return dao.audiencia(c, idAudiencia, idAbogado);
        });
    }

    public AudienciaPortal reprogramar(long idUsuario, long idAudiencia, LocalDate fecha, String hora) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            audiencias.sincronizarEstados(c);
            AudienciaPortal propia = dao.bloquearAudiencia(c, idAudiencia, idAbogado);
            if (propia == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            audiencias.reprogramar(c, idAudiencia, fecha, hora, idUsuario);
            return dao.audiencia(c, idAudiencia, idAbogado);
        });
    }

    public ActaPortal acta(long idUsuario, long idAudiencia) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            if (dao.audiencia(c, idAudiencia, idAbogado) == null)
                throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            return dao.acta(c, idAudiencia);
        });
    }

    public void guardarActa(long idUsuario, long idAudiencia, String contenido, boolean resolutiva) {
        Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            audiencias.sincronizarEstados(c);
            AudienciaPortal audiencia = dao.bloquearAudiencia(c, idAudiencia, idAbogado);
            if (audiencia == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            if (!"En curso".equalsIgnoreCase(audiencia.estado()) && !"En proceso".equalsIgnoreCase(audiencia.estado()))
                throw ApiException.regla("El acta solo se puede editar mientras la audiencia está en curso.");
            dao.guardarActa(c, idAudiencia, contenido, resolutiva);
            AuditoriaDAO.registrar(c, idUsuario, "ACTA", String.valueOf(idAudiencia), "GUARDAR", "Acta de audiencia actualizada.");
            return null;
        });
    }

    private static AbogadoCuenta requerirCuenta(AbogadoCuenta cuenta) {
        if (cuenta == null || !cuenta.activo()) throw ApiException.prohibida("La cuenta de abogado de audiencia no está activa.");
        return cuenta;
    }

    private static long requerirIdAbogado(AbogadoCuenta cuenta) {
        return requerirCuenta(cuenta).idAbogado();
    }
}

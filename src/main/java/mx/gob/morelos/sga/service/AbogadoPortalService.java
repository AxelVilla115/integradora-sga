package mx.gob.morelos.sga.service;

import java.time.LocalDate;
import java.util.List;
import mx.gob.morelos.sga.dao.AbogadoPortalDAO;
import mx.gob.morelos.sga.dao.AuditoriaDAO;
import mx.gob.morelos.sga.dao.AudienciaDAO;
import mx.gob.morelos.sga.dao.Tx;
import mx.gob.morelos.sga.dao.UsuarioDAO;
import mx.gob.morelos.sga.model.AbogadoCuenta;
import mx.gob.morelos.sga.model.ActaPortal;
import mx.gob.morelos.sga.model.Audiencia;
import mx.gob.morelos.sga.model.AudienciaPortal;
import mx.gob.morelos.sga.model.ExpedientePortal;
import mx.gob.morelos.sga.model.Mesa;
import mx.gob.morelos.sga.model.SolicitudPeritoPortal;
import mx.gob.morelos.sga.util.ApiException;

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
        return Tx.leer(c -> dao.audiencias(c, requerirIdAbogado(dao.perfil(c, idUsuario))));
    }

    public AudienciaPortal audiencia(long idUsuario, long idAudiencia) {
        return Tx.leer(c -> {
            AudienciaPortal a = dao.audiencia(c, idAudiencia, requerirIdAbogado(dao.perfil(c, idUsuario)));
            if (a == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            return a;
        });
    }

    public List<ExpedientePortal> expedientes(long idUsuario) {
        return Tx.leer(c -> dao.expedientes(c, requerirIdAbogado(dao.perfil(c, idUsuario))));
    }

    public List<AudienciaPortal> historial(long idUsuario, String folio) {
        return Tx.leer(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            if (!dao.expedienteAsignado(c, folio, idAbogado)) throw ApiException.noEncontrada("No se encontró el expediente asignado a esta cuenta.");
            return dao.audiencias(c, idAbogado).stream().filter(a -> a.folio().equals(folio)).toList();
        });
    }

    public List<Mesa> mesas(long idUsuario, String materia) {
        return Tx.leer(c -> {
            requerirCuenta(dao.perfil(c, idUsuario));
            return dao.mesasActivas(c, materia);
        });
    }

    public AudienciaPortal programar(long idUsuario, String folio, String materia, LocalDate fecha, String hora, long idMesa) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            ExpedientePortal caso = dao.expedientes(c, idAbogado).stream()
                    .filter(e -> e.folio().equals(folio) && e.materia().equals(materia)).findFirst()
                    .orElseThrow(() -> ApiException.noEncontrada("No se encontró el expediente asignado a esta cuenta."));
            boolean mesaValida = dao.mesasActivas(c, caso.materia()).stream().anyMatch(m -> m.id() == idMesa);
            if (!mesaValida) throw ApiException.regla("Selecciona una mesa activa de la materia del expediente.");
            Audiencia nueva = audiencias.crear(c, folio, fecha, hora, idMesa, idAbogado, idUsuario);
            return dao.audiencia(c, nueva.id(), idAbogado);
        });
    }

    public AudienciaPortal cancelar(long idUsuario, long idAudiencia) {
        return Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            AudienciaPortal propia = dao.bloquearAudiencia(c, idAudiencia, idAbogado);
            if (propia == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            audiencias.cambiarEstado(c, idAudiencia, false, idUsuario);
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

    public void guardarActa(long idUsuario, long idAudiencia, String asistencia, String contenido) {
        Tx.escribir(c -> {
            long idAbogado = requerirIdAbogado(dao.perfil(c, idUsuario));
            AudienciaPortal audiencia = dao.bloquearAudiencia(c, idAudiencia, idAbogado);
            if (audiencia == null) throw ApiException.noEncontrada("No se encontró la audiencia asignada a esta cuenta.");
            if (!audiencia.activa() || !"En proceso".equalsIgnoreCase(audiencia.estado()))
                throw ApiException.regla("El acta solo se puede editar mientras la audiencia está activa y en proceso.");
            dao.guardarActa(c, idAudiencia, asistencia, contenido);
            AuditoriaDAO.registrar(c, idUsuario, "ACTA", String.valueOf(idAudiencia), "GUARDAR", "Acta de audiencia actualizada.");
            return null;
        });
    }

    public List<SolicitudPeritoPortal> solicitudesPerito(long idUsuario) {
        return Tx.leer(c -> dao.solicitudesPerito(c, requerirIdAbogado(dao.perfil(c, idUsuario))));
    }

    private static AbogadoCuenta requerirCuenta(AbogadoCuenta cuenta) {
        if (cuenta == null || !cuenta.activo()) throw ApiException.prohibida("La cuenta de abogado de audiencia no está activa.");
        return cuenta;
    }

    private static long requerirIdAbogado(AbogadoCuenta cuenta) {
        return requerirCuenta(cuenta).idAbogado();
    }
}

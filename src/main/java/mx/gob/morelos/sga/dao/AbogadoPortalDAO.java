package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import mx.gob.morelos.sga.model.AbogadoCuenta;
import mx.gob.morelos.sga.model.AnexoPortal;
import mx.gob.morelos.sga.util.ArchivoPeritaje;
import mx.gob.morelos.sga.model.ActaPortal;
import mx.gob.morelos.sga.model.AudienciaPortal;
import mx.gob.morelos.sga.model.ExpedientePortal;
import mx.gob.morelos.sga.model.Mesa;
import mx.gob.morelos.sga.model.OpcionPeritaje;
import mx.gob.morelos.sga.model.PeritajePortal;

/** Consultas del portal de abogado limitadas a la cuenta autenticada. */
public final class AbogadoPortalDAO {
    public AbogadoCuenta perfil(Connection c, long idUsuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT a.ID_ABOGADO_AUDIENCIA, a.CLAVE_EMPLEADO, a.NOMBRE, a.APELLIDOS, u.CORREO, a.CURP, "
                + "a.CEDULA_PROFESIONAL, a.ACTIVO, u.ACTIVO FROM ABOGADOS_AUDIENCIA a "
                + "JOIN USUARIOS u ON u.ID_USUARIO = a.ID_USUARIO WHERE u.ID_USUARIO = ?")) {
            ps.setLong(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new AbogadoCuenta(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6).trim(), rs.getString(7), rs.getInt(8) == 1 && rs.getInt(9) == 1);
            }
        }
    }

    public List<AudienciaPortal> audiencias(Connection c, long idAbogado) throws SQLException {
        String sql = "SELECT au.ID_AUDIENCIA, r.FOLIO, ma.NOMBRE, au.ID_MESA, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA, aa.NOMBRE, aa.APELLIDOS "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN OFICIALIA_REGISTROS r ON r.ID_REGISTRO = ex.ID_REGISTRO "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA AND m.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA "
                + "JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "JOIN ABOGADOS_AUDIENCIA aa ON aa.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA "
                + "WHERE au.ID_ABOGADO_AUDIENCIA = ? ORDER BY au.FECHA, au.HORA, au.ID_AUDIENCIA";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAbogado);
            try (ResultSet rs = ps.executeQuery()) {
                List<AudienciaPortal> r = new ArrayList<>();
                while (rs.next()) r.add(mapearAudiencia(rs));
                return r;
            }
        }
    }

    public AudienciaPortal audiencia(Connection c, long idAudiencia, long idAbogado) throws SQLException {
        String sql = "SELECT au.ID_AUDIENCIA, r.FOLIO, ma.NOMBRE, au.ID_MESA, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA, aa.NOMBRE, aa.APELLIDOS "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN OFICIALIA_REGISTROS r ON r.ID_REGISTRO = ex.ID_REGISTRO "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA AND m.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA "
                + "JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "JOIN ABOGADOS_AUDIENCIA aa ON aa.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA "
                + "WHERE au.ID_AUDIENCIA = ? AND au.ID_ABOGADO_AUDIENCIA = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAudiencia);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapearAudiencia(rs) : null; }
        }
    }

    public AudienciaPortal bloquearAudiencia(Connection c, long idAudiencia, long idAbogado) throws SQLException {
        String sql = "SELECT au.ID_AUDIENCIA, r.FOLIO, ma.NOMBRE, au.ID_MESA, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA, aa.NOMBRE, aa.APELLIDOS "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN OFICIALIA_REGISTROS r ON r.ID_REGISTRO = ex.ID_REGISTRO "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA AND m.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA "
                + "JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "JOIN ABOGADOS_AUDIENCIA aa ON aa.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA "
                + "WHERE au.ID_AUDIENCIA = ? AND au.ID_ABOGADO_AUDIENCIA = ? FOR UPDATE OF au.ID_AUDIENCIA";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAudiencia);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapearAudiencia(rs) : null; }
        }
    }

    public List<AnexoPortal> anexosAudiencia(Connection c, long idAudiencia, long idAbogado) throws SQLException {
        String sql = "SELECT ax.ID_ANEXO, ax.NOMBRE_ARCHIVO, ax.TIPO_DOCUMENTO, ax.URL_ARCHIVO, "
                + "ax.TAMANO_BYTES, ax.MIME_TYPE, ax.FECHA_CARGA "
                + "FROM OFICIALIA_ANEXOS ax "
                + "JOIN OFICIALIA_REGISTROS r ON r.ID_REGISTRO = ax.ID_REGISTRO "
                + "JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO "
                + "JOIN AUDIENCIAS au ON au.ID_EXPEDIENTE = ex.ID_EXPEDIENTE "
                + "WHERE au.ID_AUDIENCIA = ? AND au.ID_ABOGADO_AUDIENCIA = ? AND ax.ACTIVO = 1 "
                + "ORDER BY ax.FECHA_CARGA DESC, ax.ID_ANEXO DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAudiencia);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) {
                List<AnexoPortal> r = new ArrayList<>();
                while (rs.next()) {
                    Timestamp fecha = rs.getTimestamp(7);
                    r.add(new AnexoPortal(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getLong(5), rs.getString(6), fecha == null ? null : fecha.toLocalDateTime().toString()));
                }
                return r;
            }
        }
    }

    public AnexoPortal anexoAudiencia(Connection c, long idAudiencia, long idAnexo, long idAbogado) throws SQLException {
        for (AnexoPortal anexo : anexosAudiencia(c, idAudiencia, idAbogado))
            if (anexo.id() == idAnexo) return anexo;
        return null;
    }

    private static AudienciaPortal mapearAudiencia(ResultSet rs) throws SQLException {
        boolean activa = rs.getInt(8) == 1;
        String estado = rs.getString(7);
        return new AudienciaPortal(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), MesaDAO.codigo(rs.getLong(4)),
                rs.getDate(5).toLocalDate().toString(), rs.getString(6), !activa && !"Finalizada".equalsIgnoreCase(estado) ? "Inactiva" : estado, activa,
                (rs.getString(9) + " " + rs.getString(10)).trim());
    }

    public List<ExpedientePortal> expedientes(Connection c, long idAbogado) throws SQLException {
        String sql = "SELECT ex.NUMERO_EXPEDIENTE, ma.NOMBRE, COUNT(*), "
                + "SUM(CASE WHEN au.ACTIVA = 1 AND au.ESTADO = 'Pendiente' THEN 1 ELSE 0 END) "
                + "FROM OFICIALIA_REGISTROS orr "
                + "JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = orr.ID_REGISTRO "
                + "JOIN AUDIENCIAS au ON au.ID_EXPEDIENTE = ex.ID_EXPEDIENTE "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "WHERE au.ID_ABOGADO_AUDIENCIA = ? GROUP BY ex.NUMERO_EXPEDIENTE, ma.NOMBRE "
                + "ORDER BY ex.NUMERO_EXPEDIENTE, ma.NOMBRE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAbogado);
            try (ResultSet rs = ps.executeQuery()) {
                List<ExpedientePortal> r = new ArrayList<>();
                while (rs.next()) r.add(new ExpedientePortal(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
                return r;
            }
        }
    }

    /** Demandas registradas y con expediente, listas para programar en una mesa del abogado. */
    public List<ExpedientePortal> agenda(Connection c, long idAbogado) throws SQLException {
        String sql = "SELECT r.FOLIO, NVL(ma.NOMBRE, 'Sin registrar'), 0, 0 "
                + "FROM OFICIALIA_REGISTROS r JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO "
                + "JOIN MESAS mesa ON mesa.ID_MESA = ex.ID_MESA AND mesa.ID_ABOGADO_AUDIENCIA = ? "
                + "LEFT JOIN MATERIAS ma ON ma.ID_MATERIA = r.ID_MATERIA "
                + "WHERE UPPER(r.TIPO_TRAMITE) = 'DEMANDA' AND UPPER(r.ESTATUS) = 'REGISTRADO' "
                + "AND NOT EXISTS (SELECT 1 FROM AUDIENCIAS au WHERE au.ID_EXPEDIENTE = ex.ID_EXPEDIENTE "
                + "AND au.ACTIVA = 1 AND UPPER(au.ESTADO) <> 'SIN PROGRAMAR') "
                + "ORDER BY r.ID_REGISTRO DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAbogado);
            try (ResultSet rs = ps.executeQuery()) {
                List<ExpedientePortal> r = new ArrayList<>();
                while (rs.next()) r.add(new ExpedientePortal(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
                return r;
            }
        }
    }

    /** Registros de Oficialía capturados como demanda, con el resumen de audiencias de la cuenta. */
    public List<ExpedientePortal> demandas(Connection c, long idAbogado) throws SQLException {
        String sql = "SELECT r.FOLIO, NVL(ma.NOMBRE, 'Sin registrar'), NVL(a.TOTAL_AUDIENCIAS, 0), NVL(a.PENDIENTES, 0), "
                + "CASE WHEN UPPER(r.ESTATUS) = 'REGISTRADO' THEN 1 ELSE 0 END "
                + "FROM OFICIALIA_REGISTROS r LEFT JOIN MATERIAS ma ON ma.ID_MATERIA = r.ID_MATERIA "
                + "LEFT JOIN (SELECT ex.ID_REGISTRO, COUNT(*) TOTAL_AUDIENCIAS, "
                + "SUM(CASE WHEN au.ACTIVA = 1 AND au.ESTADO = 'Pendiente' THEN 1 ELSE 0 END) PENDIENTES "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA "
                + "WHERE au.ID_ABOGADO_AUDIENCIA = ? AND m.ID_ABOGADO_AUDIENCIA = ? GROUP BY ex.ID_REGISTRO) a "
                + "ON a.ID_REGISTRO = r.ID_REGISTRO "
                + "WHERE UPPER(r.TIPO_TRAMITE) = 'DEMANDA' "
                + "AND EXISTS (SELECT 1 FROM OFICIALIA_EXPEDIENTES ex JOIN MESAS m ON m.ID_MESA = ex.ID_MESA "
                + "WHERE ex.ID_REGISTRO = r.ID_REGISTRO AND m.ID_ABOGADO_AUDIENCIA = ?) "
                + "ORDER BY r.ID_REGISTRO DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAbogado);
            ps.setLong(2, idAbogado);
            ps.setLong(3, idAbogado);
            try (ResultSet rs = ps.executeQuery()) {
                List<ExpedientePortal> r = new ArrayList<>();
                while (rs.next()) r.add(new ExpedientePortal(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5) == 1));
                return r;
            }
        }
    }

    public String descripcionHechos(Connection c, String folio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT DESCRIPCION_HECHOS FROM OFICIALIA_REGISTROS WHERE FOLIO = ?")) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    /** Lee directamente el JSON de partes de la demanda autorizada. */
    public String datosRegistro(Connection c, String folio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT PARTES_JSON FROM OFICIALIA_REGISTROS WHERE FOLIO = ?")) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    public boolean resolucionEmitida(Connection c, String folio) throws SQLException {
        String sql = "SELECT 1 FROM OFICIALIA_REGISTROS r "
                + "JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO "
                + "JOIN AUDIENCIAS au ON au.ID_EXPEDIENTE = ex.ID_EXPEDIENTE "
                + "JOIN ACTAS ac ON ac.ID_AUDIENCIA = au.ID_AUDIENCIA "
                + "WHERE r.FOLIO = ? AND ac.ES_RESOLUTIVA = 1 AND UPPER(ac.ESTADO) = 'CERRADA' "
                + "FETCH FIRST 1 ROWS ONLY";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public String rutaDocumento(Connection c, String folio, long idDictamen) throws SQLException {
        String sql = "SELECT d.RUTA_ARCHIVO_PDF FROM OFICIALIA_REGISTROS r "
                + "LEFT JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO "
                + "JOIN SOLICITUDES s ON (s.FOLIO = r.FOLIO "
                + "OR (ex.NUMERO_EXPEDIENTE IS NOT NULL AND s.NUMERO_EXPEDIENTE = ex.NUMERO_EXPEDIENTE)) "
                + "JOIN DICTAMENES d ON d.ID_SOLICITUD = s.ID_SOLICITUD "
                + "WHERE r.FOLIO = ? AND d.ID_DICTAMEN = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, folio); ps.setLong(2, idDictamen);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    /** Dictámenes periciales ligados al expediente por folio o número de expediente. */
    public List<PeritajePortal> peritajes(Connection c, String folio) throws SQLException {
        return peritajes(c, folio, null);
    }

    public List<PeritajePortal> peritajes(Connection c, String folio, Long idAudiencia) throws SQLException {
        String sql = "SELECT d.ID_DICTAMEN, s.ID_SOLICITUD, NVL(a.ID_PERITO, d.ID_PERITO), "
                + "p.NOMBRE, p.APELLIDOS, p.NUMERO_CEDULA, NULL, u.CORREO, esp.NOMBRE, mun.NOMBRE, "
                + "p.DISPONIBLE, p.CARGA_ACTIVA, d.OBSERVACIONES_PERITO, d.RUTA_ARCHIVO_PDF, d.ESTADO_REVISION, "
                + "d.FECHA_ENTREGA, d.RUTA_ARCHIVO_PDF, s.FOLIO "
                + "FROM OFICIALIA_REGISTROS r LEFT JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO "
                + "JOIN SOLICITUDES s ON (s.FOLIO = r.FOLIO "
                + "OR (ex.NUMERO_EXPEDIENTE IS NOT NULL AND s.NUMERO_EXPEDIENTE = ex.NUMERO_EXPEDIENTE)) "
                + "LEFT JOIN ASIGNACIONES a ON a.ID_SOLICITUD = s.ID_SOLICITUD AND a.ACTIVA = 1 "
                + "LEFT JOIN DICTAMENES d ON d.ID_SOLICITUD = s.ID_SOLICITUD "
                + "AND d.ID_PERITO = NVL(a.ID_PERITO, d.ID_PERITO) "
                + "JOIN PERITOS p ON p.ID_PERITO = NVL(a.ID_PERITO, d.ID_PERITO) "
                + "LEFT JOIN USUARIOS u ON u.ID_USUARIO = p.ID_USUARIO "
                + "LEFT JOIN ESPECIALIDADES esp ON esp.ID_ESPECIALIDAD = p.ID_ESPECIALIDAD "
                + "LEFT JOIN MUNICIPIOS mun ON mun.ID_MUNICIPIO = p.ID_MUNICIPIO "
                + "WHERE r.FOLIO = ? " + (idAudiencia == null ? "" : "AND s.ID_AUDIENCIA = ? ")
                + "AND (a.ID_PERITO IS NOT NULL OR d.ID_PERITO IS NOT NULL) "
                + "ORDER BY d.FECHA_ENTREGA DESC NULLS LAST, s.FECHA_REGISTRO DESC";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, folio);
            if (idAudiencia != null) ps.setLong(2, idAudiencia);
            try (ResultSet rs = ps.executeQuery()) {
                List<PeritajePortal> r = new ArrayList<>();
                while (rs.next()) {
                    long idPerito = rs.getLong(3);
                    Long idDictamen = rs.getObject(1) == null ? null : rs.getLong(1);
                    java.sql.Timestamp entrega = rs.getTimestamp(16);
                    String ruta = rs.getString(17);
                    r.add(new PeritajePortal(idDictamen, rs.getLong(2), idPerito, rs.getString(18),
                            (rs.getString(4) == null ? "" : rs.getString(4)) + (rs.getString(5) == null ? "" : " " + rs.getString(5)),
                            rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10),
                            rs.getInt(11) == 1, rs.getInt(12), rs.getString(13), rs.getString(14), rs.getString(15),
                            entrega == null ? null : entrega.toLocalDateTime().toString(), ruta != null && ArchivoPeritaje.existe(ruta)));
                }
                return r;
            }
        }
    }

    public List<OpcionPeritaje> municipiosPeritaje(Connection c) throws SQLException {
        return opcionesCatalogo(c, "SELECT ID_MUNICIPIO, NOMBRE FROM MUNICIPIOS ORDER BY NOMBRE");
    }

    public List<OpcionPeritaje> especialidadesPeritaje(Connection c) throws SQLException {
        return opcionesCatalogo(c, "SELECT ID_ESPECIALIDAD, NOMBRE FROM ESPECIALIDADES ORDER BY NOMBRE");
    }

    private static List<OpcionPeritaje> opcionesCatalogo(Connection c, String sql) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<OpcionPeritaje> r = new ArrayList<>();
            while (rs.next()) r.add(new OpcionPeritaje(rs.getLong(1), rs.getString(2)));
            return r;
        }
    }

    public long bloquearRegistroParaSolicitud(Connection c, String folio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ID_REGISTRO FROM OFICIALIA_REGISTROS WHERE FOLIO = ? FOR UPDATE")) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw mx.gob.morelos.sga.util.ApiException.noEncontrada("No se encontró la demanda registrada.");
                return rs.getLong(1);
            }
        }
    }

    public String numeroExpediente(Connection c, String folio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ex.NUMERO_EXPEDIENTE FROM OFICIALIA_REGISTROS r "
                + "JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO WHERE r.FOLIO = ?")) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw mx.gob.morelos.sga.util.ApiException.regla("La demanda aún no tiene número de expediente.");
                return rs.getString(1);
            }
        }
    }

    public boolean solicitudPeritoEnviada(Connection c, String folio, long idAudiencia) throws SQLException {
        String sql = "SELECT 1 FROM OFICIALIA_REGISTROS r LEFT JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_REGISTRO = r.ID_REGISTRO "
                + "JOIN SOLICITUDES s ON (s.FOLIO = r.FOLIO OR "
                + "(ex.NUMERO_EXPEDIENTE IS NOT NULL AND s.NUMERO_EXPEDIENTE = ex.NUMERO_EXPEDIENTE)) "
                + "JOIN AUDIENCIAS au ON au.ID_AUDIENCIA = s.ID_AUDIENCIA AND au.ID_EXPEDIENTE = ex.ID_EXPEDIENTE "
                + "WHERE r.FOLIO = ? AND au.ID_AUDIENCIA = ? FETCH FIRST 1 ROWS ONLY";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, folio); ps.setLong(2, idAudiencia);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public long adminRegistroPeritaje(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT MIN(ID_ADMIN) FROM ADMINISTRADORES");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            long id = rs.getLong(1);
            if (rs.wasNull()) throw mx.gob.morelos.sga.util.ApiException.regla("No hay un administrador registrado para recibir la solicitud de perito.");
            return id;
        }
    }

    public void insertarSolicitudPeritaje(Connection c, long idAudiencia, long idAdmin, long idMunicipio,
                                           String folioSolicitud,
                                           String numeroExpediente, String descripcion, Timestamp fechaLimite) throws SQLException {
        String sql = "INSERT INTO SOLICITUDES (ID_AUDIENCIA, ID_MUNICIPIO, ID_ESPECIALIDAD, ID_ADMIN_REGISTRO, FOLIO, "
                + "JUZGADO_ORIGEN, NUMERO_EXPEDIENTE, DESCRIPCION_CASO, FECHA_REGISTRO, FECHA_LIMITE, ESTADO) "
                + "VALUES (?, ?, NULL, ?, ?, 'No especificado', ?, ?, CURRENT_TIMESTAMP, ?, 'Pendiente')";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAudiencia);
            ps.setLong(2, idMunicipio);
            ps.setLong(3, idAdmin);
            ps.setString(4, folioSolicitud);
            ps.setString(5, numeroExpediente);
            ps.setString(6, descripcion);
            ps.setTimestamp(7, fechaLimite);
            ps.executeUpdate();
        }
    }

    public boolean demandaRegistrada(Connection c, String folio, long idAbogado) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM OFICIALIA_REGISTROS r WHERE r.FOLIO = ? "
                + "AND UPPER(r.TIPO_TRAMITE) = 'DEMANDA' "
                + "AND EXISTS (SELECT 1 FROM OFICIALIA_EXPEDIENTES ex JOIN MESAS m ON m.ID_MESA = ex.ID_MESA "
                + "WHERE ex.ID_REGISTRO = r.ID_REGISTRO AND m.ID_ABOGADO_AUDIENCIA = ?) "
                + "FETCH FIRST 1 ROWS ONLY")) {
            ps.setString(1, folio);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public List<Mesa> mesasActivas(Connection c, String materia, long idAbogado) throws SQLException {
        String sql = "SELECT m.ID_MESA, ma.NOMBRE, m.ESTADO FROM MESAS m JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "WHERE UPPER(m.ESTADO) = 'ACTIVA' AND m.ID_ABOGADO_AUDIENCIA = ?"
                + (materia == null ? "" : " AND UPPER(ma.NOMBRE) = UPPER(?)")
                + " ORDER BY m.ID_MESA";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAbogado);
            if (materia != null) ps.setString(2, materia);
            try (ResultSet rs = ps.executeQuery()) {
                List<Mesa> r = new ArrayList<>();
                while (rs.next()) {
                    long id = rs.getLong(1);
                    r.add(new Mesa(id, MesaDAO.codigo(id), rs.getString(2), true));
                }
                return r;
            }
        }
    }

    public ActaPortal acta(Connection c, long idAudiencia) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ASISTENCIA, CONTENIDO, ES_RESOLUTIVA, ESTADO, FECHA_CREACION, FECHA_CIERRE FROM ACTAS WHERE ID_AUDIENCIA = ?")) {
            ps.setLong(1, idAudiencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Timestamp creacion = rs.getTimestamp(5), cierre = rs.getTimestamp(6);
                return new ActaPortal(rs.getString(1), rs.getString(2), rs.getInt(3) == 1, rs.getString(4),
                        creacion == null ? null : creacion.toLocalDateTime().toString(),
                        cierre == null ? null : cierre.toLocalDateTime().toString());
            }
        }
    }

    public void guardarActa(Connection c, long idAudiencia, String contenido, boolean resolutiva) throws SQLException {
        Long idActa = null;
        try (PreparedStatement ps = c.prepareStatement("SELECT ID_ACTA FROM ACTAS WHERE ID_AUDIENCIA = ? FOR UPDATE")) {
            ps.setLong(1, idAudiencia);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) idActa = rs.getLong(1); }
        }
        if (idActa == null) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO ACTAS (ID_AUDIENCIA, ASISTENCIA, CONTENIDO, ES_RESOLUTIVA, FECHA_CREACION) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)")) {
                ps.setLong(1, idAudiencia);
                ps.setString(2, "No indicada");
                ps.setString(3, contenido);
                ps.setInt(4, resolutiva ? 1 : 0);
                ps.executeUpdate();
            }
        } else {
            try (PreparedStatement ps = c.prepareStatement("UPDATE ACTAS SET CONTENIDO = ?, ES_RESOLUTIVA = ? WHERE ID_ACTA = ?")) {
                ps.setString(1, contenido);
                ps.setInt(2, resolutiva ? 1 : 0);
                ps.setLong(3, idActa);
                ps.executeUpdate();
            }
        }
    }

    /** Inactiva la demanda y todas sus audiencias tras cerrar un acta resolutiva. */
    public void desactivarDemandaResolutiva(Connection c, long idAudiencia) throws SQLException {
        long idRegistro;
        long idExpediente;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ex.ID_REGISTRO, ex.ID_EXPEDIENTE FROM AUDIENCIAS au "
                + "JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "WHERE au.ID_AUDIENCIA = ? FOR UPDATE OF ex.ID_REGISTRO")) {
            ps.setLong(1, idAudiencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw mx.gob.morelos.sga.util.ApiException.noEncontrada("No se encontró la demanda de la audiencia.");
                idRegistro = rs.getLong(1);
                idExpediente = rs.getLong(2);
            }
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE OFICIALIA_REGISTROS SET ESTATUS = 'INACTIVO' WHERE ID_REGISTRO = ?")) {
            ps.setLong(1, idRegistro);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE AUDIENCIAS SET ACTIVA = 0 WHERE ID_EXPEDIENTE = ?")) {
            ps.setLong(1, idExpediente);
            ps.executeUpdate();
        }
    }

    public void cerrarActa(Connection c, long idAudiencia) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE ACTAS SET ESTADO = 'Cerrada', FECHA_CIERRE = CURRENT_TIMESTAMP WHERE ID_AUDIENCIA = ?")) {
            ps.setLong(1, idAudiencia);
            ps.executeUpdate();
        }
    }
}

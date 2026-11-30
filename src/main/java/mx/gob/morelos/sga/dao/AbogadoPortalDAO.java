package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import mx.gob.morelos.sga.model.AbogadoCuenta;
import mx.gob.morelos.sga.model.ActaPortal;
import mx.gob.morelos.sga.model.AudienciaPortal;
import mx.gob.morelos.sga.model.ExpedientePortal;
import mx.gob.morelos.sga.model.Mesa;
import mx.gob.morelos.sga.model.SolicitudPeritoPortal;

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
        String sql = "SELECT au.ID_AUDIENCIA, ex.NUMERO_EXPEDIENTE, ma.NOMBRE, au.ID_MESA, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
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
        String sql = "SELECT au.ID_AUDIENCIA, ex.NUMERO_EXPEDIENTE, ma.NOMBRE, au.ID_MESA, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "WHERE au.ID_AUDIENCIA = ? AND au.ID_ABOGADO_AUDIENCIA = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAudiencia);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapearAudiencia(rs) : null; }
        }
    }

    public AudienciaPortal bloquearAudiencia(Connection c, long idAudiencia, long idAbogado) throws SQLException {
        String sql = "SELECT au.ID_AUDIENCIA, ex.NUMERO_EXPEDIENTE, ma.NOMBRE, au.ID_MESA, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "WHERE au.ID_AUDIENCIA = ? AND au.ID_ABOGADO_AUDIENCIA = ? FOR UPDATE OF au.ID_AUDIENCIA";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, idAudiencia);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapearAudiencia(rs) : null; }
        }
    }

    private static AudienciaPortal mapearAudiencia(ResultSet rs) throws SQLException {
        boolean activa = rs.getInt(8) == 1;
        return new AudienciaPortal(rs.getLong(1), rs.getString(2), rs.getString(3), MesaDAO.codigo(rs.getLong(4)),
                rs.getDate(5).toLocalDate().toString(), rs.getString(6), activa ? rs.getString(7) : "Inactiva", activa);
    }

    public List<ExpedientePortal> expedientes(Connection c, long idAbogado) throws SQLException {
        String sql = "SELECT ex.NUMERO_EXPEDIENTE, ma.NOMBRE, COUNT(*), "
                + "SUM(CASE WHEN au.ACTIVA = 1 AND au.ESTADO = 'Pendiente' THEN 1 ELSE 0 END) "
                + "FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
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

    public boolean expedienteAsignado(Connection c, String folio, long idAbogado) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM AUDIENCIAS au JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
                + "WHERE ex.NUMERO_EXPEDIENTE = ? AND au.ID_ABOGADO_AUDIENCIA = ? FETCH FIRST 1 ROWS ONLY")) {
            ps.setString(1, folio);
            ps.setLong(2, idAbogado);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public List<Mesa> mesasActivas(Connection c, String materia) throws SQLException {
        String sql = "SELECT m.ID_MESA, ma.NOMBRE, m.ESTADO FROM MESAS m JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
                + "WHERE UPPER(m.ESTADO) = 'ACTIVA'" + (materia == null ? "" : " AND UPPER(ma.NOMBRE) = UPPER(?)")
                + " ORDER BY m.ID_MESA";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (materia != null) ps.setString(1, materia);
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

    public List<SolicitudPeritoPortal> solicitudesPerito(Connection c, long idAbogado) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ID_SOLICITUD_AUDIENCIA, MOTIVO_SOLICITUD, FECHA_SOLICITUD, ESTADO "
                + "FROM SOLICITUD_PERITO WHERE ID_ABOGADO_AUDIENCIA = ? ORDER BY FECHA_SOLICITUD DESC")) {
            ps.setLong(1, idAbogado);
            try (ResultSet rs = ps.executeQuery()) {
                List<SolicitudPeritoPortal> r = new ArrayList<>();
                while (rs.next()) {
                    Timestamp fecha = rs.getTimestamp(3);
                    r.add(new SolicitudPeritoPortal(rs.getLong(1), rs.getString(2), fecha.toLocalDateTime().toString(), rs.getString(4)));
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

    public void guardarActa(Connection c, long idAudiencia, String asistencia, String contenido) throws SQLException {
        Long idActa = null;
        try (PreparedStatement ps = c.prepareStatement("SELECT ID_ACTA FROM ACTAS WHERE ID_AUDIENCIA = ? FOR UPDATE")) {
            ps.setLong(1, idAudiencia);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) idActa = rs.getLong(1); }
        }
        if (idActa == null) {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO ACTAS (ID_AUDIENCIA, ASISTENCIA, CONTENIDO, FECHA_CREACION) VALUES (?, ?, ?, CURRENT_TIMESTAMP)")) {
                ps.setLong(1, idAudiencia);
                ps.setString(2, asistencia);
                ps.setString(3, contenido);
                ps.executeUpdate();
            }
        } else {
            try (PreparedStatement ps = c.prepareStatement("UPDATE ACTAS SET ASISTENCIA = ?, CONTENIDO = ? WHERE ID_ACTA = ?")) {
                ps.setString(1, asistencia);
                ps.setString(2, contenido);
                ps.setLong(3, idActa);
                ps.executeUpdate();
            }
        }
    }
}

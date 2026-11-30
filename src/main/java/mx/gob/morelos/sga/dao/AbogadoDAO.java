package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mx.gob.morelos.sga.model.Abogado;
import mx.gob.morelos.sga.model.AbogadoDatos;
import mx.gob.morelos.sga.util.Texto;

/** Consultas y persistencia JDBC del perfil de ABOGADOS_AUDIENCIA. */
public final class AbogadoDAO {
    private static final String SELECT =
        "SELECT a.ID_ABOGADO_AUDIENCIA, a.CLAVE_EMPLEADO, a.NOMBRE, a.APELLIDOS, a.CURP, a.CEDULA_PROFESIONAL, a.ACTIVO, u.CORREO "
        + "FROM ABOGADOS_AUDIENCIA a JOIN USUARIOS u ON u.ID_USUARIO = a.ID_USUARIO ";

    private static Abogado mapear(ResultSet rs) throws SQLException {
        return new Abogado(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(8),
                rs.getString(5).trim(), rs.getString(6), rs.getInt(7) == 1);
    }

    private static Abogado leer(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE a.ID_ABOGADO_AUDIENCIA = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapear(rs) : null; }
        }
    }

    // ---------------------------------------------------------------- Read
    /** Filtra por código (ABG-001) y nombre completo, ignorando mayúsculas y acentos. */
    public List<Abogado> listar(String id, String nombre) {
        return Tx.leer(c -> {
            StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1");
            List<Object> p = new ArrayList<>();
            if (!Texto.vacio(id)) { sql.append(" AND UPPER(a.CLAVE_EMPLEADO) LIKE ? ESCAPE '\\'"); p.add(Texto.patronContiene(id)); }
            if (!Texto.vacio(nombre)) {
                sql.append(" AND TRANSLATE(UPPER(a.NOMBRE || ' ' || a.APELLIDOS), 'ÁÉÍÓÚÜÑ', 'AEIOUUN') LIKE ? ESCAPE '\\'");
                p.add(Texto.patronContiene(nombre));
            }
            sql.append(" ORDER BY a.ID_ABOGADO_AUDIENCIA");
            try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
                Tx.asignar(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Abogado> r = new ArrayList<>();
                    while (rs.next()) r.add(mapear(rs));
                    return r;
                }
            }
        });
    }

    public Abogado buscar(long id) {
        return Tx.leer(c -> leer(c, id));
    }

    /** Lee con la conexión de la transacción que coordina el Service. */
    public Abogado buscar(Connection c, long id) throws SQLException {
        return leer(c, id);
    }

    // ---------------------------------------------------- Writes in caller Tx
    /** Contexto bloqueado que necesita el Service para sincronizar la cuenta asociada. */
    public record RegistroBloqueado(long idUsuario, boolean activo) {}

    public RegistroBloqueado bloquear(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ID_USUARIO, ACTIVO FROM ABOGADOS_AUDIENCIA WHERE ID_ABOGADO_AUDIENCIA = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new RegistroBloqueado(rs.getLong(1), rs.getInt(2) == 1);
            }
        }
    }

    /** Inserta únicamente el perfil; la cuenta de USUARIOS y la bitácora las coordina el Service. */
    public Abogado crear(Connection c, AbogadoDatos d, long idUsuario) throws SQLException {
        long id;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO ABOGADOS_AUDIENCIA (ID_USUARIO, CLAVE_EMPLEADO, NOMBRE, APELLIDOS, CURP, CEDULA_PROFESIONAL) VALUES (?, ?, ?, ?, ?, ?)",
                new String[] {"ID_ABOGADO_AUDIENCIA"})) {
            ps.setLong(1, idUsuario);
            ps.setString(2, "TMP-" + idUsuario);
            ps.setString(3, d.nombre());
            ps.setString(4, d.apellidos());
            ps.setString(5, d.curp());
            ps.setString(6, d.cedula());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getLong(1); }
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE ABOGADOS_AUDIENCIA SET CLAVE_EMPLEADO = ? WHERE ID_ABOGADO_AUDIENCIA = ?")) {
            ps.setString(1, String.format("ABG-%03d", id));
            ps.setLong(2, id);
            ps.executeUpdate();
        }
        return leer(c, id);
    }

    /** Actualiza únicamente las columnas del perfil del abogado. */
    public Abogado actualizar(Connection c, long id, AbogadoDatos d) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE ABOGADOS_AUDIENCIA SET NOMBRE = ?, APELLIDOS = ?, CURP = ?, CEDULA_PROFESIONAL = ? WHERE ID_ABOGADO_AUDIENCIA = ?")) {
            ps.setString(1, d.nombre());
            ps.setString(2, d.apellidos());
            ps.setString(3, d.curp());
            ps.setString(4, d.cedula());
            ps.setLong(5, id);
            ps.executeUpdate();
        }
        return leer(c, id);
    }

    public Abogado cambiarEstado(Connection c, long id, boolean activo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE ABOGADOS_AUDIENCIA SET ACTIVO = ? WHERE ID_ABOGADO_AUDIENCIA = ?")) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
        return leer(c, id);
    }

    public void eliminar(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM ABOGADOS_AUDIENCIA WHERE ID_ABOGADO_AUDIENCIA = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }
}

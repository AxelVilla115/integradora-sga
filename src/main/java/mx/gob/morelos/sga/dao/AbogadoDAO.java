package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mx.gob.morelos.sga.model.Abogado;
import mx.gob.morelos.sga.model.AbogadoDatos;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Seguridad;
import mx.gob.morelos.sga.util.Texto;

/** CRUD de abogados de audiencia: ABOGADOS_AUDIENCIA (perfil) + USUARIOS (correo, contraseña, estado de la cuenta). */
public final class AbogadoDAO {
    private static final String ROL = "ABOGADO_AUDIENCIA";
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

    /** Bloquea la fila y devuelve {ID_USUARIO, ACTIVO}. */
    private static long[] bloquear(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ID_USUARIO, ACTIVO FROM ABOGADOS_AUDIENCIA WHERE ID_ABOGADO_AUDIENCIA = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.noEncontrada("No se encontró el abogado de audiencia.");
                return new long[] {rs.getLong(1), rs.getLong(2)};
            }
        }
    }

    // ---------------------------------------------------------------- Read
    /** Filtra por código (ABG-001) y por nombre completo, ignorando mayúsculas y acentos. */
    public List<Abogado> listar(String id, String nombre) {
        return Tx.leer(c -> {
            StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1");
            List<Object> p = new ArrayList<>();
            if (!Texto.vacio(id)) { sql.append(" AND UPPER(a.CLAVE_EMPLEADO) LIKE ? ESCAPE '\\'"); p.add(Texto.patronContiene(id)); }
            if (!Texto.vacio(nombre)) {
                sql.append(" AND UPPER(CONVERT(a.NOMBRE || ' ' || a.APELLIDOS, 'US7ASCII')) LIKE ? ESCAPE '\\'");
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
        Abogado a = Tx.leer(c -> leer(c, id));
        if (a == null) throw ApiException.noEncontrada("No se encontró el abogado de audiencia.");
        return a;
    }

    // -------------------------------------------------------------- Create
    public Abogado crear(AbogadoDatos d, long idAdminUsuario) {
        return Tx.escribir(c -> {
            long idUsuario = UsuarioDAO.crearUsuario(c, ROL, d.correo(), Seguridad.hash(d.clave()));
            long id;
            // La clave de empleado es única y obligatoria: se inserta una provisional y se fija con el ID generado.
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
            Abogado nuevo = leer(c, id);
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", nuevo.codigo(), "CREAR", "Alta de " + nuevo.nombreCompleto() + " (" + nuevo.correo() + ")");
            return nuevo;
        });
    }

    // -------------------------------------------------------------- Update
    /** Edita los datos. La contraseña solo se cambia si {@code d.clave()} no es null. */
    public Abogado actualizar(long id, AbogadoDatos d, long idAdminUsuario) {
        return Tx.escribir(c -> {
            long idUsuario = bloquear(c, id)[0];
            try (PreparedStatement ps = c.prepareStatement(
                    d.clave() == null ? "UPDATE USUARIOS SET CORREO = ? WHERE ID_USUARIO = ?"
                                      : "UPDATE USUARIOS SET CORREO = ?, CONTRASENA_HASH = ? WHERE ID_USUARIO = ?")) {
                int i = 1;
                ps.setString(i++, d.correo());
                if (d.clave() != null) ps.setString(i++, Seguridad.hash(d.clave()));
                ps.setLong(i, idUsuario);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE ABOGADOS_AUDIENCIA SET NOMBRE = ?, APELLIDOS = ?, CURP = ?, CEDULA_PROFESIONAL = ? WHERE ID_ABOGADO_AUDIENCIA = ?")) {
                ps.setString(1, d.nombre());
                ps.setString(2, d.apellidos());
                ps.setString(3, d.curp());
                ps.setString(4, d.cedula());
                ps.setLong(5, id);
                ps.executeUpdate();
            }
            Abogado a = leer(c, id);
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", a.codigo(), "ACTUALIZAR",
                    "Datos editados" + (d.clave() != null ? " (contraseña restablecida)" : ""));
            return a;
        });
    }

    /** Activa o desactiva. {@code activo == null} alterna el estado actual. Mantiene sincronizados ABOGADOS_AUDIENCIA y USUARIOS. */
    public Abogado cambiarEstado(long id, Boolean activo, long idAdminUsuario) {
        return Tx.escribir(c -> {
            long[] f = bloquear(c, id);
            boolean actual = f[1] == 1, destino = activo == null ? !actual : activo;
            if (destino == actual) throw ApiException.conflicto("El abogado ya está " + (actual ? "activo." : "inactivo."));
            try (PreparedStatement ps = c.prepareStatement("UPDATE ABOGADOS_AUDIENCIA SET ACTIVO = ? WHERE ID_ABOGADO_AUDIENCIA = ?")) {
                ps.setInt(1, destino ? 1 : 0);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE USUARIOS SET ACTIVO = ? WHERE ID_USUARIO = ?")) {
                ps.setInt(1, destino ? 1 : 0);
                ps.setLong(2, f[0]);
                ps.executeUpdate();
            }
            Abogado a = leer(c, id);
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", a.codigo(), destino ? "ACTIVAR" : "DESACTIVAR", null);
            return a;
        });
    }

    // -------------------------------------------------------------- Delete
    /** Eliminación física. Falla con 409 si el abogado tiene audiencias, solicitudes o bitácora asociadas. */
    public void eliminar(long id, long idAdminUsuario) {
        Tx.escribir(c -> {
            long idUsuario = bloquear(c, id)[0];
            Abogado a = leer(c, id);
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM ABOGADOS_AUDIENCIA WHERE ID_ABOGADO_AUDIENCIA = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM USUARIOS WHERE ID_USUARIO = ?")) {
                ps.setLong(1, idUsuario);
                ps.executeUpdate();
            }
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", a.codigo(), "ELIMINAR", "Baja definitiva de " + a.nombreCompleto());
            return null;
        });
    }
}

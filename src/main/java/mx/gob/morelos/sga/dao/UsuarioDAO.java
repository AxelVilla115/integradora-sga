package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import mx.gob.morelos.sga.model.Credencial;
import mx.gob.morelos.sga.model.Perfil;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Seguridad;

/** USUARIOS / ROLES / ADMINISTRADORES: autenticación y perfil de la cuenta. */
public final class UsuarioDAO {

    /** Inserta en USUARIOS (activo) y devuelve el ID_USUARIO. Se usa dentro de una transacción ajena. */
    public static long crearUsuario(Connection c, String rol, String correo, String hash) throws SQLException {
        long idRol;
        try (PreparedStatement ps = c.prepareStatement("SELECT ID_ROL FROM ROLES WHERE NOMBRE = ?")) {
            ps.setString(1, rol);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.interna("El rol " + rol + " no existe en la tabla ROLES. Ejecuta el DDL completo.", null);
                idRol = rs.getLong(1);
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO USUARIOS (ID_ROL, CORREO, CONTRASENA_HASH, ACTIVO) VALUES (?, ?, ?, 1)", new String[] {"ID_USUARIO"})) {
            ps.setLong(1, idRol);
            ps.setString(2, correo);
            ps.setString(3, hash);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getLong(1); }
        }
    }

    /** Actualiza correo y, si se proporciona, hash de contraseña de una cuenta de abogado. */
    public void actualizarAbogado(Connection c, long idUsuario, String correo, String hash) throws SQLException {
        String sql = hash == null
                ? "UPDATE USUARIOS SET CORREO = ? WHERE ID_USUARIO = ?"
                : "UPDATE USUARIOS SET CORREO = ?, CONTRASENA_HASH = ? WHERE ID_USUARIO = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, correo);
            if (hash != null) ps.setString(i++, hash);
            ps.setLong(i, idUsuario);
            ps.executeUpdate();
        }
    }

    public void cambiarEstado(Connection c, long idUsuario, boolean activo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE USUARIOS SET ACTIVO = ? WHERE ID_USUARIO = ?")) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setLong(2, idUsuario);
            ps.executeUpdate();
        }
    }

    public void eliminar(Connection c, long idUsuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM USUARIOS WHERE ID_USUARIO = ?")) {
            ps.setLong(1, idUsuario);
            ps.executeUpdate();
        }
    }

    public Credencial buscarPorCorreo(String correo) {
        return Tx.leer(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT u.ID_USUARIO, u.CORREO, u.CONTRASENA_HASH, u.ACTIVO, r.NOMBRE, ad.ID_ADMIN, ad.CARGO "
                    + "FROM USUARIOS u JOIN ROLES r ON r.ID_ROL = u.ID_ROL "
                    + "LEFT JOIN ADMINISTRADORES ad ON ad.ID_USUARIO = u.ID_USUARIO WHERE LOWER(u.CORREO) = ?")) {
                ps.setString(1, correo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    Long idAdmin = rs.getLong(6);
                    if (rs.wasNull()) idAdmin = null;
                    return new Credencial(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4) == 1, rs.getString(5),
                            idAdmin, rs.getString(7));
                }
            }
        });
    }

    public void registrarAcceso(long idUsuario) {
        Tx.escribir(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE USUARIOS SET ULTIMO_ACCESO = CURRENT_TIMESTAMP WHERE ID_USUARIO = ?")) {
                ps.setLong(1, idUsuario);
                ps.executeUpdate();
            }
            return null;
        });
    }

    public Perfil perfil(long idUsuario) {
        return Tx.leer(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT u.CORREO, r.NOMBRE, ad.CARGO, u.ULTIMO_ACCESO FROM USUARIOS u JOIN ROLES r ON r.ID_ROL = u.ID_ROL "
                    + "LEFT JOIN ADMINISTRADORES ad ON ad.ID_USUARIO = u.ID_USUARIO WHERE u.ID_USUARIO = ?")) {
                ps.setLong(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw ApiException.noEncontrada("No se encontró la cuenta.");
                    Timestamp t = rs.getTimestamp(4);
                    return new Perfil(rs.getString(1), rs.getString(2), rs.getString(3), t == null ? null : t.toLocalDateTime().toString());
                }
            }
        });
    }

    /**
     * Cambia correo y/o contraseña de la propia cuenta. Exige la contraseña actual (DFR 2.2).
     * {@code nuevoCorreo} o {@code nuevaClave} pueden ser null cuando no cambian.
     */
    public Perfil actualizarCuenta(long idUsuario, String claveActual, String nuevoCorreo, String nuevaClave) {
        Tx.escribir(c -> { actualizarCuenta(c, idUsuario, claveActual, nuevoCorreo, nuevaClave); return null; });
        return perfil(idUsuario);
    }

    /** Variante transaccional para coordinar el cambio desde un servicio de perfil. */
    public void actualizarCuenta(Connection c, long idUsuario, String claveActual, String nuevoCorreo, String nuevaClave) throws SQLException {
        String hash;
        try (PreparedStatement ps = c.prepareStatement("SELECT CONTRASENA_HASH FROM USUARIOS WHERE ID_USUARIO = ? FOR UPDATE")) {
            ps.setLong(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.noEncontrada("No se encontró la cuenta.");
                hash = rs.getString(1);
            }
        }
        if (!Seguridad.verificar(claveActual, hash)) throw ApiException.prohibida("La contraseña actual es incorrecta.");
        StringBuilder sql = new StringBuilder("UPDATE USUARIOS SET ");
        java.util.List<Object> p = new java.util.ArrayList<>();
        java.util.List<String> cambios = new java.util.ArrayList<>();
        if (nuevoCorreo != null) { sql.append("CORREO = ?"); p.add(nuevoCorreo); cambios.add("correo"); }
        if (nuevaClave != null) {
            if (!p.isEmpty()) sql.append(", ");
            sql.append("CONTRASENA_HASH = ?"); p.add(Seguridad.hash(nuevaClave)); cambios.add("contraseña");
        }
        sql.append(" WHERE ID_USUARIO = ?");
        p.add(idUsuario);
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            Tx.asignar(ps, p);
            ps.executeUpdate();
        }
        AuditoriaDAO.registrar(c, idUsuario, "PERFIL", String.valueOf(idUsuario), "ACTUALIZAR", "Campos modificados: " + String.join(", ", cambios));
    }
}

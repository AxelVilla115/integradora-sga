package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Bitácora (tabla AUDITORIA). Se escribe dentro de la misma transacción que el cambio auditado. */
public final class AuditoriaDAO {
    static final String MODULO = "AUDIENCIAS";
    private AuditoriaDAO() {}

    public static void registrar(Connection c, long idUsuario, String entidad, String idRegistro, String accion, String detalle) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO AUDITORIA (ID_USUARIO, MODULO, ENTIDAD, ID_REGISTRO_AFECTADO, ACCION, DETALLE) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, idUsuario);
            ps.setString(2, MODULO);
            ps.setString(3, entidad);
            ps.setString(4, idRegistro);
            ps.setString(5, accion);
            ps.setString(6, detalle);
            ps.executeUpdate();
        }
    }
}

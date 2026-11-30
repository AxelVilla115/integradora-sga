package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import mx.gob.morelos.sga.config.Conexion;
import mx.gob.morelos.sga.util.Errores;

/** Ejecuta trabajo JDBC con conexión del pool; las escrituras van en una transacción (commit/rollback). */
public final class Tx {
    @FunctionalInterface
    public interface Trabajo<T> { T ejecutar(Connection c) throws SQLException; }
    private Tx() {}

    public static <T> T leer(Trabajo<T> trabajo) {
        try (Connection c = Conexion.obtener()) {
            return trabajo.ejecutar(c);
        } catch (SQLException e) { throw Errores.traducir(e); }
    }

    public static <T> T escribir(Trabajo<T> trabajo) {
        try (Connection c = Conexion.obtener()) {
            c.setAutoCommit(false);
            try {
                T r = trabajo.ejecutar(c);
                c.commit();
                return r;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignorada) { /* se propaga el error original */ }
                throw e;
            } finally {
                try { c.setAutoCommit(true); } catch (SQLException ignorada) { /* la conexión se devuelve al pool */ }
            }
        } catch (SQLException e) { throw Errores.traducir(e); }
    }

    /** Asigna parámetros posicionales (String, Long, Integer, java.sql.Date...). */
    static void asignar(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
    }
}

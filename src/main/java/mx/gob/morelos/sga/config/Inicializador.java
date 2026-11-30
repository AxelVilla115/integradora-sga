package mx.gob.morelos.sga.config;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import mx.gob.morelos.sga.dao.Tx;
import mx.gob.morelos.sga.dao.UsuarioDAO;
import mx.gob.morelos.sga.util.Seguridad;
import mx.gob.morelos.sga.util.Validador;

/**
 * Datos mínimos para que el módulo funcione sobre el esquema recién creado. Es idempotente:
 *  - catálogo de materias (las mesas dependen de él; el DDL no lo siembra);
 *  - un administrador de audiencias, solo si se definen SGA_ADMIN_CORREO y SGA_ADMIN_CLAVE.
 */
public final class Inicializador {
    private static final String[] MATERIAS = {"Judicial", "Familiar", "Mercantil", "Social"};
    private Inicializador() {}

    public static void ejecutar() {
        Tx.escribir(c -> {
            for (String m : MATERIAS) {
                try (PreparedStatement ps = c.prepareStatement(
                        "MERGE INTO MATERIAS T USING (SELECT ? AS NOMBRE FROM DUAL) S ON (UPPER(T.NOMBRE) = UPPER(S.NOMBRE)) "
                        + "WHEN NOT MATCHED THEN INSERT (NOMBRE) VALUES (S.NOMBRE)")) {
                    ps.setString(1, m);
                    ps.executeUpdate();
                }
            }
            String correo = Configuracion.valor("admin.correo", null), clave = Configuracion.valor("admin.clave", null);
            if (correo != null && clave != null) {
                correo = Validador.correo(correo);
                Validador.clave(clave);
                try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM USUARIOS WHERE LOWER(CORREO) = ?")) {
                    ps.setString(1, correo);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) == 0) {
                            long idUsuario = UsuarioDAO.crearUsuario(c, "ADMIN_AUDIENCIAS", correo, Seguridad.hash(clave));
                            try (PreparedStatement ins = c.prepareStatement("INSERT INTO ADMINISTRADORES (ID_USUARIO, CARGO) VALUES (?, ?)")) {
                                ins.setLong(1, idUsuario);
                                ins.setString(2, Configuracion.valor("admin.cargo", "Administrador de Audiencias"));
                                ins.executeUpdate();
                            }
                            System.out.println("Administrador inicial creado: " + correo);
                        }
                    }
                }
            }
            return null;
        });
    }
}

package mx.gob.morelos.sga.util;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Traduce los errores ORA-xxxxx más comunes a respuestas comprensibles para el usuario. */
public final class Errores {
    private static final Logger LOG = Logger.getLogger(Errores.class.getName());
    private static final Map<String, String> UNICOS = new LinkedHashMap<>();
    static {
        UNICOS.put("UQ_USUARIOS_CORREO", "Ya existe una cuenta con ese correo electrónico.");
        UNICOS.put("UQ_ABOGADO_CURP", "Ya existe un abogado con esa CURP.");
        UNICOS.put("UQ_ABOGADO_CEDULA", "Ya existe un abogado con esa cédula profesional.");
        UNICOS.put("UQ_ABOGADO_CLAVE", "La clave de empleado ya está en uso.");
    }
    private Errores() {}

    public static ApiException traducir(SQLException e) {
        String msg = String.valueOf(e.getMessage());
        switch (e.getErrorCode()) {
            case 1:
                for (Map.Entry<String, String> u : UNICOS.entrySet()) if (msg.contains(u.getKey())) return ApiException.conflicto(u.getValue());
                return ApiException.conflicto("Ya existe un registro con esos datos.");
            case 2292:
                return ApiException.conflicto("El registro tiene información relacionada y no puede eliminarse. Desactívalo en su lugar.");
            case 2291:
                return ApiException.regla("Se hace referencia a un registro que no existe.");
            case 12899:
                return ApiException.invalida("Uno de los valores excede la longitud permitida.");
            default:
                LOG.log(Level.SEVERE, "Error de base de datos", e);
                return ApiException.interna("Error al acceder a la base de datos.", e);
        }
    }
}

package mx.gob.morelos.sga.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Lee la configuración: -Dsga.clave  >  variable SGA_CLAVE  >  sga.properties  >  valor por defecto. */
public final class Configuracion {
    private static final Properties PROPS = new Properties();
    static {
        try (InputStream in = Configuracion.class.getResourceAsStream("/sga.properties")) {
            if (in != null) PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }
    private Configuracion() {}

    public static String valor(String clave, String defecto) {
        String v = System.getProperty("sga." + clave);
        if (v == null || v.isBlank()) v = System.getenv("SGA_" + clave.replace('.', '_').toUpperCase());
        if (v == null || v.isBlank()) v = PROPS.getProperty(clave);
        return v == null || v.isBlank() ? defecto : v.trim();
    }

    public static int entero(String clave, int defecto) {
        try { return Integer.parseInt(valor(clave, String.valueOf(defecto))); }
        catch (NumberFormatException e) { return defecto; }
    }
}

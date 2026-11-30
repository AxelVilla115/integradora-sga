package mx.gob.morelos.sga.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Texto {
    private static final Pattern CODIGO = Pattern.compile("^[A-Za-z]+-(\\d+)$");
    private Texto() {}

    public static boolean vacio(String s) { return s == null || s.isBlank(); }

    /** Mayúsculas y sin acentos, para búsquedas que ignoran ambos. */
    public static String normalizar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT).trim();
    }

    /** Patrón LIKE "contiene" con los comodines del usuario escapados (usar con ESCAPE '\'). */
    public static String patronContiene(String s) {
        return "%" + normalizar(s).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    /** Acepta "12" o un código visible como "ABG-012" / "MESA-003" y devuelve el identificador numérico. */
    public static long idNumerico(String s) {
        if (s != null) {
            String t = s.trim();
            Matcher m = CODIGO.matcher(t);
            try {
                if (m.matches()) return Long.parseLong(m.group(1));
                if (t.matches("\\d{1,18}")) return Long.parseLong(t);
            } catch (NumberFormatException ignorada) { /* cae al error */ }
        }
        throw ApiException.invalida("El identificador '" + s + "' no es válido.");
    }
}

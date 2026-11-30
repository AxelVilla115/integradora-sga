package mx.gob.morelos.sga.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.regex.Pattern;

/** Validaciones del DFR (secciones 1.2, 2.3, 3.x, 4.5). Todas lanzan ApiException 400 con un mensaje para el usuario. */
public final class Validador {
    public static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern NOMBRE = Pattern.compile("^\\p{L}+(?: \\p{L}+)*$");
    private static final Pattern CURP = Pattern.compile("^[A-Z0-9]{18}$");
    private static final Pattern CEDULA = Pattern.compile("^\\d{7,8}$");
    private static final Pattern HORA = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private Validador() {}

    public static String correo(String v) {
        String c = v == null ? "" : v.trim().toLowerCase(Locale.ROOT);
        if (c.length() > 320 || !EMAIL.matcher(c).matches()) throw ApiException.invalida("Escribe un correo electrónico válido.");
        return c;
    }

    /** Mínimo 8 caracteres, un número y un carácter especial. */
    public static void clave(String v) {
        if (v == null || v.length() < 8 || v.length() > 128 || !v.matches(".*\\d.*") || !v.matches(".*[^\\p{L}\\d].*"))
            throw ApiException.invalida("La contraseña debe tener al menos 8 caracteres, un número y un carácter especial.");
    }

    public static String nombre(String v, String etiqueta, int max) {
        String n = v == null ? "" : v.trim().replaceAll("\\s+", " ");
        if (n.isEmpty() || n.length() > max || !NOMBRE.matcher(n).matches())
            throw ApiException.invalida(etiqueta + " solo puede contener letras y espacios (máximo " + max + " caracteres).");
        return n;
    }

    public static String curp(String v) {
        String c = v == null ? "" : v.trim().toUpperCase(Locale.ROOT);
        if (!CURP.matcher(c).matches()) throw ApiException.invalida("La CURP debe tener 18 caracteres alfanuméricos.");
        return c;
    }

    public static String cedula(String v) {
        String c = v == null ? "" : v.trim();
        if (!CEDULA.matcher(c).matches()) throw ApiException.invalida("La cédula profesional debe tener 7 u 8 dígitos.");
        return c;
    }

    public static LocalDate fecha(String v) {
        try { return LocalDate.parse(v == null ? "" : v.trim()); }
        catch (DateTimeException e) { throw ApiException.invalida("Escribe una fecha válida con formato AAAA-MM-DD."); }
    }

    public static String hora(String v) {
        String h = v == null ? "" : v.trim();
        if (!HORA.matcher(h).matches()) throw ApiException.invalida("Escribe una hora válida con formato HH:mm.");
        return h;
    }
}

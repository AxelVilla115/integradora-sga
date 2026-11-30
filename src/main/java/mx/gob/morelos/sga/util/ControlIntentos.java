package mx.gob.morelos.sga.util;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** DFR 1.1: 3 intentos fallidos bloquean la cuenta 30 minutos. El estado vive en memoria del servidor. */
public final class ControlIntentos {
    public static final int MAX_INTENTOS = 3;
    public static final Duration BLOQUEO = Duration.ofMinutes(30);
    private record Estado(int fallos, Instant hasta) {}
    private static final ConcurrentHashMap<String, Estado> ESTADOS = new ConcurrentHashMap<>();
    private ControlIntentos() {}

    /** Minutos restantes de bloqueo, o 0 si la cuenta puede intentar. */
    public static long minutosBloqueado(String correo) {
        Estado e = ESTADOS.get(correo);
        if (e == null || e.hasta() == null) return 0;
        Duration resto = Duration.between(Instant.now(), e.hasta());
        if (resto.isNegative() || resto.isZero()) { ESTADOS.remove(correo); return 0; }
        return Math.max(1, (resto.getSeconds() + 59) / 60);
    }

    /** Registra un fallo; devuelve true si con él la cuenta queda bloqueada. */
    public static boolean fallo(String correo) {
        if (ESTADOS.size() > 10_000) ESTADOS.values().removeIf(x -> x.hasta() != null && x.hasta().isBefore(Instant.now()));
        Estado nuevo = ESTADOS.merge(correo, new Estado(1, null), (a, b) -> {
            int n = a.fallos() + 1;
            return new Estado(n, n >= MAX_INTENTOS ? Instant.now().plus(BLOQUEO) : null);
        });
        return nuevo.hasta() != null;
    }

    public static void exito(String correo) { ESTADOS.remove(correo); }
}

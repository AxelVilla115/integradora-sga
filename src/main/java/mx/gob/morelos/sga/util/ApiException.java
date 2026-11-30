package mx.gob.morelos.sga.util;

/** Error de negocio o de petición con el código HTTP que debe devolverse al cliente. */
public final class ApiException extends RuntimeException {
    private final int estado;

    private ApiException(int estado, String mensaje, Throwable causa) { super(mensaje, causa); this.estado = estado; }

    public int estado() { return estado; }

    public static ApiException invalida(String m)      { return new ApiException(400, m, null); }
    public static ApiException noAutenticado(String m) { return new ApiException(401, m, null); }
    public static ApiException prohibida(String m)     { return new ApiException(403, m, null); }
    public static ApiException noEncontrada(String m)  { return new ApiException(404, m, null); }
    public static ApiException conflicto(String m)     { return new ApiException(409, m, null); }
    public static ApiException regla(String m)         { return new ApiException(422, m, null); }
    public static ApiException bloqueada(String m)     { return new ApiException(423, m, null); }
    public static ApiException interna(String m, Throwable causa) { return new ApiException(500, m, causa); }
}

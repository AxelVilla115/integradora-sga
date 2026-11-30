package mx.gob.morelos.sga.model;

/** Identidad guardada en la HttpSession tras iniciar sesión. */
public record SesionUsuario(long idUsuario, String correo, String rol, String cargo) {
    public static final String ATRIBUTO = "sga.usuario";
    public static final String ROL_ADMIN = "ADMIN_AUDIENCIAS";
    public static final String ROL_ABOGADO = "ABOGADO_AUDIENCIAS";
}

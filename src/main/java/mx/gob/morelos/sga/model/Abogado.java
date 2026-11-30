package mx.gob.morelos.sga.model;

/** Abogado de audiencia (ABOGADOS_AUDIENCIA + correo de USUARIOS). La contraseña nunca se expone. */
public record Abogado(long id, String codigo, String nombre, String apellidos, String correo, String curp, String cedula, boolean activo) {
    public String nombreCompleto() { return nombre + " " + apellidos; }
}

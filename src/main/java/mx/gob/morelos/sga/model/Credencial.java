package mx.gob.morelos.sga.model;

/** Datos necesarios para autenticar. Uso interno: nunca se serializa. */
public record Credencial(long idUsuario, String correo, String hash, boolean activo, String rol, Long idAdmin, String cargo) {}

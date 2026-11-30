package mx.gob.morelos.sga.model;

/** Datos del perfil de abogado que sí existen en el esquema Oracle. */
public record AbogadoCuenta(long idAbogado, String codigo, String nombre, String apellidos,
                            String correo, String curp, String cedula, boolean activo) {}

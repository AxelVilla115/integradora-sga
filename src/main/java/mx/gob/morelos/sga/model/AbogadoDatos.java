package mx.gob.morelos.sga.model;

/** Datos ya validados para crear o editar un abogado. {@code clave} es null si no se cambia. */
public record AbogadoDatos(String nombre, String apellidos, String correo, String clave, String curp, String cedula) {}

package mx.gob.morelos.sga.model;

/** Acta de la tabla ACTAS asociada a una audiencia. */
public record ActaPortal(String asistencia, String contenido, boolean resolutiva,
                         String estado, String fechaCreacion, String fechaCierre) {}

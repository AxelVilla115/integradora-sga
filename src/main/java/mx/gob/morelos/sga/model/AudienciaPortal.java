package mx.gob.morelos.sga.model;

/** Vista de una audiencia vinculada al abogado autenticado. */
public record AudienciaPortal(long id, String folio, String materia, String mesaCodigo,
                              String fecha, String hora, String estado, boolean activa) {}

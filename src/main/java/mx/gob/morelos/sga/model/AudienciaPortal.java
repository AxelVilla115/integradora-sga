package mx.gob.morelos.sga.model;

/** Vista de una audiencia vinculada al abogado autenticado. */
public record AudienciaPortal(long id, String folio, String materia, long mesaId, String mesaCodigo,
                              String fecha, String hora, String estado, boolean activa,
                              String abogadoNombre) {}

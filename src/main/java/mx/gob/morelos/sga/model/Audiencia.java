package mx.gob.morelos.sga.model;

/**
 * Audiencia. {@code estado} es el estado visible: "Inactiva" si ACTIVA = 0; en otro caso el valor de ESTADO
 * (Pendiente, En proceso, Finalizada). {@code folio} es el número de expediente.
 */
public record Audiencia(long id, String folio, String materia, long mesaId, String mesaCodigo,
                        long abogadoId, String abogadoCodigo, String abogadoNombre,
                        String fecha, String hora, String estado, boolean activa) {}

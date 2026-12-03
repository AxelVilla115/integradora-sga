package mx.gob.morelos.sga.model;

/** Demanda registrada en Oficialía o expediente derivado de las audiencias asignadas al abogado. */
public record ExpedientePortal(String folio, String materia, int totalAudiencias, int pendientes, boolean activa) {
    public ExpedientePortal(String folio, String materia, int totalAudiencias, int pendientes) {
        this(folio, materia, totalAudiencias, pendientes, true);
    }
}

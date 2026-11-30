package mx.gob.morelos.sga.model;

/** Expediente derivado de las audiencias asignadas al abogado. */
public record ExpedientePortal(String folio, String materia, int totalAudiencias, int pendientes) {}

package mx.gob.morelos.sga.model;

/** Solicitud de perito vinculada directamente al abogado. */
public record SolicitudPeritoPortal(long id, String motivo, String fecha, String estado) {}

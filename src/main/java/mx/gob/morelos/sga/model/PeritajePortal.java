package mx.gob.morelos.sga.model;

/** Peritaje y perito asignado a una solicitud relacionada con la demanda. */
public record PeritajePortal(Long idDictamen, long idSolicitud, long idPerito,
                             String folioSolicitud, String nombre, String cedula, String telefono, String correo,
                             String especialidad, String municipio, boolean disponible, int cargaActiva,
                             String descripcion, String nombreArchivo, String estadoRevision,
                             String fechaEntrega, boolean documentoDisponible) {}

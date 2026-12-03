package mx.gob.morelos.sga.model;

import java.util.List;

/** Detalle de demanda, con hechos, JSON de partes y peritajes relacionados. */
public record DemandaDetallePortal(String folio, String materia, int totalAudiencias,
                                   int pendientes, String descripcionHechos, String datosRegistro,
                                   List<PeritajePortal> peritajes, boolean solicitudPeritoEnviada,
                                   boolean resolucionEmitida) {}

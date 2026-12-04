package mx.gob.morelos.sga.model;

import java.util.List;

/** Catálogo de municipios para una solicitud de perito. */
public record OpcionesPeritaje(List<OpcionPeritaje> municipios) {}

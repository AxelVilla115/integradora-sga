package mx.gob.morelos.sga.model;

import java.util.List;

/** Catálogos que requiere la solicitud de perito. */
public record OpcionesPeritaje(List<OpcionPeritaje> municipios, List<OpcionPeritaje> especialidades) {}

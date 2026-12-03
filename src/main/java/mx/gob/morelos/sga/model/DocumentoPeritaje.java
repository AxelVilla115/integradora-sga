package mx.gob.morelos.sga.model;

import java.nio.file.Path;

/** Archivo de un dictamen ya autorizado para la demanda consultada. */
public record DocumentoPeritaje(Path ruta, String nombre, String tipoContenido) {}

package mx.gob.morelos.sga.model;

/** Archivo adjunto de Oficialía ligado al expediente de una audiencia. */
public record AnexoPortal(long id, String nombreArchivo, String tipoDocumento, String urlArchivo,
                          long tamanoBytes, String mimeType, String fechaCarga) {}

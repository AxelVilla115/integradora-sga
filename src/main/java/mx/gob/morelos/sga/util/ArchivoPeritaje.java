package mx.gob.morelos.sga.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import mx.gob.morelos.sga.model.DocumentoPeritaje;
import mx.gob.morelos.sga.config.Configuracion;

/** Resuelve documentos únicamente dentro de la raíz de almacenamiento configurada. */
public final class ArchivoPeritaje {
    private ArchivoPeritaje() {}

    private static Path raiz() {
        return Path.of(Configuracion.valor("archivos.root", "uploads")).toAbsolutePath().normalize();
    }

    private static Path resolver(String guardada) {
        if (guardada == null || guardada.isBlank()) return null;
        try {
            Path raiz = raiz();
            Path entrada = Path.of(guardada);
            Path archivo;
            if (entrada.isAbsolute()) archivo = entrada.normalize();
            else {
                String relativo = entrada.normalize().toString();
                String nombreRaiz = raiz.getFileName() == null ? "" : raiz.getFileName().toString();
                if (!nombreRaiz.isEmpty() && (relativo.equals(nombreRaiz) || relativo.startsWith(nombreRaiz + java.io.File.separator)))
                    relativo = relativo.equals(nombreRaiz) ? "" : relativo.substring(nombreRaiz.length() + 1);
                archivo = raiz.resolve(relativo).normalize();
            }
            if (!archivo.startsWith(raiz) || !Files.isRegularFile(archivo)) return null;
            Path raizReal = raiz.toRealPath();
            Path archivoReal = archivo.toRealPath();
            return archivoReal.startsWith(raizReal) ? archivoReal : null;
        } catch (java.io.IOException | RuntimeException e) { return null; }
    }

    private static String tipoContenido(Path archivo) {
        String ext = archivo.getFileName().toString().toLowerCase(Locale.ROOT);
        return ext.endsWith(".pdf") ? "application/pdf"
                : ext.endsWith(".png") ? "image/png"
                : ext.endsWith(".jpg") || ext.endsWith(".jpeg") ? "image/jpeg"
                : ext.endsWith(".gif") ? "image/gif" : ext.endsWith(".webp") ? "image/webp" : null;
    }

    public static boolean existe(String guardada) {
        Path archivo = resolver(guardada);
        return archivo != null && tipoContenido(archivo) != null;
    }

    public static DocumentoPeritaje abrir(String guardada, String nombre) {
        Path archivo = resolver(guardada);
        if (archivo == null) return null;
        String tipo = tipoContenido(archivo);
        if (tipo == null) return null;
        String seguro = nombre == null || nombre.isBlank() ? archivo.getFileName().toString() : Path.of(nombre).getFileName().toString();
        return new DocumentoPeritaje(archivo, seguro, tipo);
    }
}

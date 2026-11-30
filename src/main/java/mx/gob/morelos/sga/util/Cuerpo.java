package mx.gob.morelos.sga.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Acceso tipado y tolerante al cuerpo JSON de una petición. */
public final class Cuerpo {
    private final JsonObject o;
    public Cuerpo(JsonObject o) { this.o = o; }

    public boolean tiene(String campo) { JsonElement e = o.get(campo); return e != null && !e.isJsonNull(); }

    /** Valor sin recortar (para contraseñas). null si no viene. */
    public String crudo(String campo) {
        JsonElement e = o.get(campo);
        if (e == null || e.isJsonNull()) return null;
        if (!e.isJsonPrimitive()) throw ApiException.invalida("El campo '" + campo + "' no es válido.");
        return e.getAsString();
    }

    /** Valor recortado; null si falta o está vacío. */
    public String texto(String campo) {
        String s = crudo(campo);
        return s == null || s.isBlank() ? null : s.trim();
    }

    public String requerido(String campo, String etiqueta) {
        String s = texto(campo);
        if (s == null) throw ApiException.invalida(etiqueta + " es obligatorio.");
        return s;
    }

    public Boolean booleano(String campo) {
        String s = texto(campo);
        if (s == null) return null;
        if (s.equalsIgnoreCase("true")) return true;
        if (s.equalsIgnoreCase("false")) return false;
        throw ApiException.invalida("El campo '" + campo + "' debe ser verdadero o falso.");
    }
}

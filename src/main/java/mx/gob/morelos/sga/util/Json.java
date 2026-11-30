package mx.gob.morelos.sga.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public final class Json {
    private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();
    private Json() {}

    /** Lee el cuerpo como objeto JSON. Un cuerpo vacío se interpreta como {}. */
    public static Cuerpo cuerpo(HttpServletRequest req) throws IOException {
        String s = new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (s.isBlank()) return new Cuerpo(new com.google.gson.JsonObject());
        try {
            JsonElement el = JsonParser.parseString(s);
            if (!el.isJsonObject()) throw ApiException.invalida("El cuerpo debe ser un objeto JSON.");
            return new Cuerpo(el.getAsJsonObject());
        } catch (JsonParseException e) {
            throw ApiException.invalida("El cuerpo de la solicitud no es un JSON válido.");
        }
    }

    public static void escribir(HttpServletResponse res, int estado, Object cuerpo) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(GSON.toJson(cuerpo));
    }

    public static void error(HttpServletResponse res, int estado, String mensaje) throws IOException {
        escribir(res, estado, Map.of("error", mensaje));
    }
}

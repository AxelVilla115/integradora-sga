package mx.gob.morelos.sga.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;
import mx.gob.morelos.sga.model.SesionUsuario;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Texto;

/**
 * Base de los controladores REST: JSON UTF-8 de entrada y salida, soporte de PATCH y conversión de
 * {@link ApiException} en respuestas {"error": "..."} con el código HTTP correspondiente.
 */
abstract class ApiServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(ApiServlet.class.getName());

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        res.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        try {
            String metodo = req.getMethod();
            boolean escritura = metodo.equals("POST") || metodo.equals("PUT") || metodo.equals("PATCH");
            String tipo = req.getContentType();
            boolean hayCuerpo = req.getContentLength() > 0 || (req.getContentLength() < 0 && tipo != null);
            if (escritura && hayCuerpo && (tipo == null || !tipo.toLowerCase().startsWith("application/json")))
                throw ApiException.invalida("El Content-Type debe ser application/json.");
            if (metodo.equals("PATCH")) doPatch(req, res); else super.service(req, res);
        } catch (ApiException e) {
            Json.error(res, e.estado(), e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Error no controlado en " + req.getRequestURI(), e);
            Json.error(res, 500, "Error interno del servidor.");
        }
    }

    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        Json.error(res, 405, "Método no permitido.");
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException { Json.error(res, 405, "Método no permitido."); }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException { Json.error(res, 405, "Método no permitido."); }
    @Override protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException { Json.error(res, 405, "Método no permitido."); }
    @Override protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException { Json.error(res, 405, "Método no permitido."); }

    /** Segmentos de la ruta tras el patrón del servlet: "/12/estado" → ["12", "estado"]. */
    protected static String[] segmentos(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? new String[0] : Arrays.stream(p.split("/")).filter(s -> !s.isEmpty()).toArray(String[]::new);
    }

    /** Identificador del recurso: primer segmento ("12" o "ABG-012"). */
    protected static long id(String[] ruta) {
        if (ruta.length == 0) throw ApiException.invalida("Falta el identificador del recurso.");
        return Texto.idNumerico(ruta[0]);
    }

    protected static void exigirRuta(String[] ruta, int longitud, String segmentoFinal) {
        if (ruta.length != longitud || (segmentoFinal != null && !ruta[longitud - 1].equals(segmentoFinal)))
            throw ApiException.noEncontrada("Ruta no encontrada.");
    }

    protected static SesionUsuario usuario(HttpServletRequest req) {
        var s = req.getSession(false);
        Object u = s == null ? null : s.getAttribute(SesionUsuario.ATRIBUTO);
        if (!(u instanceof SesionUsuario su)) throw ApiException.noAutenticado("Inicia sesión para continuar.");
        return su;
    }
}

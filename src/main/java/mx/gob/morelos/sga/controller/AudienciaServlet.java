package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.gob.morelos.sga.dao.AudienciaDAO;
import mx.gob.morelos.sga.util.Cuerpo;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Texto;
import mx.gob.morelos.sga.util.Validador;

/**
 * Audiencias (administración). Los identificadores de abogado y mesa aceptan "3" o "ABG-003" / "MESA-003".
 *   GET   /api/admin/audiencias?materia=&estado=&fecha=AAAA-MM-DD
 *   GET   /api/admin/audiencias/{id}
 *   POST  /api/admin/audiencias                {folio, fecha, hora, mesaId, abogadoId}
 *   PUT   /api/admin/audiencias/{id}           {fecha, hora, mesaId, abogadoId}
 *   PATCH /api/admin/audiencias/{id}/estado    {activa?}
 */
public final class AudienciaServlet extends ApiServlet {
    private final AudienciaDAO dao = new AudienciaDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        if (ruta.length == 0) Json.escribir(res, 200, dao.listar(req.getParameter("materia"), req.getParameter("estado"), req.getParameter("fecha")));
        else { exigirRuta(ruta, 1, null); Json.escribir(res, 200, dao.buscar(id(ruta))); }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 0, null);
        Cuerpo b = Json.cuerpo(req);
        var a = dao.crear(b.requerido("folio", "El número de expediente"), Validador.fecha(b.texto("fecha")), Validador.hora(b.texto("hora")),
                Texto.idNumerico(b.requerido("mesaId", "La mesa")), Texto.idNumerico(b.requerido("abogadoId", "El abogado de audiencia")),
                usuario(req).idUsuario());
        Json.escribir(res, 201, a);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 1, null);
        Cuerpo b = Json.cuerpo(req);
        var a = dao.actualizar(id(ruta), Validador.fecha(b.texto("fecha")), Validador.hora(b.texto("hora")),
                Texto.idNumerico(b.requerido("abogadoId", "El abogado de audiencia")), Texto.idNumerico(b.requerido("mesaId", "La mesa")),
                usuario(req).idUsuario());
        Json.escribir(res, 200, a);
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 2, "estado");
        Json.escribir(res, 200, dao.cambiarEstado(id(ruta), Json.cuerpo(req).booleano("activa"), usuario(req).idUsuario()));
    }
}

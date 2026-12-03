package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.gob.morelos.sga.dao.MesaDAO;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Texto;

/**
 * Mesas (DFR módulo 3).
 *   GET    /api/admin/mesas?id=&materia=
 *   GET    /api/admin/mesas/{id}
 *   POST   /api/admin/mesas                {materia, abogadoId}
 *   PUT    /api/admin/mesas/{id}           {materia, abogadoId}
 *   PATCH  /api/admin/mesas/{id}/estado    {activa?}
 *   DELETE /api/admin/mesas/{id}
 *   GET    /api/admin/materias             catálogo de materias
 */
public final class MesaServlet extends ApiServlet {
    private final MesaDAO dao = new MesaDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (req.getServletPath().endsWith("/materias")) { Json.escribir(res, 200, dao.materias()); return; }
        String[] ruta = segmentos(req);
        if (ruta.length == 0) Json.escribir(res, 200, dao.listar(req.getParameter("id"), req.getParameter("materia")));
        else { exigirRuta(ruta, 1, null); Json.escribir(res, 200, dao.buscar(id(ruta))); }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 0, null);
        var b = Json.cuerpo(req);
        String materia = b.requerido("materia", "La materia");
        long abogadoId = Texto.idNumerico(b.requerido("abogadoId", "El abogado de audiencia"));
        Json.escribir(res, 201, dao.crear(materia, abogadoId, usuario(req).idUsuario()));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 1, null);
        var b = Json.cuerpo(req);
        String materia = b.requerido("materia", "La materia");
        long abogadoId = Texto.idNumerico(b.requerido("abogadoId", "El abogado de audiencia"));
        Json.escribir(res, 200, dao.actualizar(id(ruta), materia, abogadoId, usuario(req).idUsuario()));
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 2, "estado");
        Json.escribir(res, 200, dao.cambiarEstado(id(ruta), Json.cuerpo(req).booleano("activa"), usuario(req).idUsuario()));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 1, null);
        dao.eliminar(id(ruta), usuario(req).idUsuario());
        res.setStatus(204);
    }
}

package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.gob.morelos.sga.model.AbogadoDatos;
import mx.gob.morelos.sga.service.AbogadoService;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Cuerpo;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Validador;

/**
 * Abogados de audiencia (DFR módulo 2).
 *   GET    /api/admin/abogados?id=&nombre=
 *   GET    /api/admin/abogados/{id}
 *   POST   /api/admin/abogados                 {nombre, apellidos, correo, clave, curp, cedula}
 *   PUT    /api/admin/abogados/{id}            {nombre, apellidos, correo, curp, cedula, clave?}
 *   PATCH  /api/admin/abogados/{id}/estado     {activo?}   (sin cuerpo alterna)
 *   DELETE /api/admin/abogados/{id}
 */
public final class AbogadoServlet extends ApiServlet {
    private final AbogadoService servicio = new AbogadoService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        if (ruta.length == 0) Json.escribir(res, 200, servicio.listar(req.getParameter("id"), req.getParameter("nombre")));
        else { exigirRuta(ruta, 1, null); Json.escribir(res, 200, servicio.buscar(id(ruta))); }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 0, null);
        AbogadoDatos d = datos(Json.cuerpo(req), true);
        Json.escribir(res, 201, servicio.crear(d, usuario(req).idUsuario()));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 1, null);
        Json.escribir(res, 200, servicio.actualizar(id(ruta), datos(Json.cuerpo(req), false), usuario(req).idUsuario()));
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 2, "estado");
        Json.escribir(res, 200, servicio.cambiarEstado(id(ruta), Json.cuerpo(req).booleano("activo"), usuario(req).idUsuario()));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        exigirRuta(ruta, 1, null);
        servicio.eliminar(id(ruta), usuario(req).idUsuario());
        res.setStatus(204);
    }

    /** Valida con las reglas del DFR 2.3. En la edición la contraseña es opcional. */
    private static AbogadoDatos datos(Cuerpo b, boolean crear) {
        String clave = b.crudo("clave");
        if (clave != null && clave.isEmpty()) clave = null;
        if (clave != null || crear) {
            if (clave == null) throw ApiException.invalida("La contraseña es obligatoria.");
            Validador.clave(clave);
        }
        return new AbogadoDatos(
            Validador.nombre(b.texto("nombre"), "El nombre", 100),
            Validador.nombre(b.texto("apellidos"), "Los apellidos", 150),
            Validador.correo(b.texto("correo")),
            clave,
            Validador.curp(b.texto("curp")),
            Validador.cedula(b.texto("cedula")));
    }
}

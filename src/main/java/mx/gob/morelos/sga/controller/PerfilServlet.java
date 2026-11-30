package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.gob.morelos.sga.dao.UsuarioDAO;
import mx.gob.morelos.sga.model.SesionUsuario;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Cuerpo;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Validador;

/**
 * Perfil de la cuenta del administrador autenticado.
 *   GET /api/admin/perfil
 *   PUT /api/admin/perfil   {claveActual, correo?, claveNueva?}
 */
public final class PerfilServlet extends ApiServlet {
    private final UsuarioDAO dao = new UsuarioDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 0, null);
        Json.escribir(res, 200, dao.perfil(usuario(req).idUsuario()));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 0, null);
        SesionUsuario u = usuario(req);
        Cuerpo b = Json.cuerpo(req);
        String actual = b.crudo("claveActual");
        if (actual == null || actual.isEmpty()) throw ApiException.invalida("Escribe tu contraseña actual para guardar los cambios.");
        String correo = b.texto("correo") == null ? null : Validador.correo(b.texto("correo"));
        if (correo != null && correo.equals(u.correo())) correo = null;
        String nueva = b.crudo("claveNueva");
        if (nueva != null && nueva.isEmpty()) nueva = null;
        if (nueva != null) Validador.clave(nueva);
        if (correo == null && nueva == null) throw ApiException.invalida("No hay cambios que guardar.");
        var perfil = dao.actualizarCuenta(u.idUsuario(), actual, correo, nueva);
        if (correo != null) req.getSession().setAttribute(SesionUsuario.ATRIBUTO, new SesionUsuario(u.idUsuario(), perfil.correo(), u.rol(), u.cargo()));
        Json.escribir(res, 200, perfil);
    }
}

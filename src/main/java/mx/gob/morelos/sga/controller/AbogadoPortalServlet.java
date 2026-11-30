package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.gob.morelos.sga.model.SesionUsuario;
import mx.gob.morelos.sga.service.AbogadoPortalService;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Cuerpo;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Texto;
import mx.gob.morelos.sga.util.Validador;

/** API REST de datos del portal del abogado, acotada a la cuenta autenticada. */
public final class AbogadoPortalServlet extends ApiServlet {
    private final AbogadoPortalService servicio = new AbogadoPortalService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] r = segmentos(req);
        long usuario = usuario(req).idUsuario();
        if (r.length == 1 && r[0].equals("perfil")) Json.escribir(res, 200, servicio.perfil(usuario));
        else if (r.length == 1 && r[0].equals("audiencias")) Json.escribir(res, 200, servicio.audiencias(usuario));
        else if (r.length == 2 && r[0].equals("audiencias")) Json.escribir(res, 200, servicio.audiencia(usuario, id(new String[] {r[1]})));
        else if (r.length == 1 && r[0].equals("expedientes")) Json.escribir(res, 200, servicio.expedientes(usuario));
        else if (r.length == 3 && r[0].equals("expedientes") && r[2].equals("audiencias"))
            Json.escribir(res, 200, servicio.historial(usuario, r[1]));
        else if (r.length == 1 && r[0].equals("mesas")) Json.escribir(res, 200, servicio.mesas(usuario, req.getParameter("materia")));
        else if (r.length == 1 && r[0].equals("solicitudes-perito")) Json.escribir(res, 200, servicio.solicitudesPerito(usuario));
        else if (r.length == 3 && r[0].equals("audiencias") && r[2].equals("acta")) {
            var a = servicio.acta(usuario, id(new String[] {r[1]}));
            Json.escribir(res, 200, a);
        } else throw ApiException.noEncontrada("Ruta no encontrada.");
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] r = segmentos(req);
        long idUsuario = usuario(req).idUsuario();
        Cuerpo b = Json.cuerpo(req);
        if (r.length == 1 && r[0].equals("perfil")) {
            String actual = b.crudo("claveActual");
            if (actual == null || actual.isEmpty()) throw ApiException.invalida("Escribe tu contraseña actual para guardar los cambios.");
            String correo = b.texto("correo") == null ? null : Validador.correo(b.texto("correo"));
            String nueva = b.crudo("claveNueva");
            if (nueva != null && nueva.isEmpty()) nueva = null;
            if (nueva != null) Validador.clave(nueva);
            if (correo == null && nueva == null) throw ApiException.invalida("No hay cambios que guardar.");
            var perfil = servicio.actualizarPerfil(idUsuario, actual, correo, nueva);
            if (correo != null) req.getSession().setAttribute(SesionUsuario.ATRIBUTO,
                    new SesionUsuario(idUsuario, perfil.correo(), SesionUsuario.ROL_ABOGADO, null));
            Json.escribir(res, 200, perfil);
            return;
        }
        if (r.length == 3 && r[0].equals("audiencias") && r[2].equals("acta")) {
            String asistencia = b.requerido("asistencia", "La asistencia");
            if (asistencia.length() > 30) throw ApiException.invalida("La asistencia no puede exceder 30 caracteres.");
            String contenido = b.crudo("contenido");
            if (contenido == null || contenido.isBlank()) throw ApiException.invalida("El contenido del acta es obligatorio.");
            servicio.guardarActa(idUsuario, id(new String[] {r[1]}), asistencia, contenido);
            Json.escribir(res, 200, servicio.acta(idUsuario, id(new String[] {r[1]})));
            return;
        }
        throw ApiException.noEncontrada("Ruta no encontrada.");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 1, "audiencias");
        Cuerpo b = Json.cuerpo(req);
        var a = servicio.programar(usuario(req).idUsuario(), b.requerido("folio", "El expediente"),
                b.requerido("materia", "La materia"),
                Validador.fecha(b.texto("fecha")), Validador.hora(b.texto("hora")),
                Texto.idNumerico(b.requerido("mesaId", "La mesa")));
        Json.escribir(res, 201, a);
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] r = segmentos(req);
        exigirRuta(r, 3, "cancelar");
        if (!r[0].equals("audiencias")) throw ApiException.noEncontrada("Ruta no encontrada.");
        Json.escribir(res, 200, servicio.cancelar(usuario(req).idUsuario(), id(new String[] {r[1]})));
    }
}

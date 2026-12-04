package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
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
        if (r.length == 5 && r[0].equals("demandas") && r[2].equals("peritajes") && r[4].equals("documento")) {
            var archivo = servicio.documentoPeritaje(usuario, r[1], id(new String[] {r[3]}));
            res.setStatus(200);
            res.setContentType(archivo.tipoContenido());
            res.setHeader("X-Content-Type-Options", "nosniff");
            String nombre = URLEncoder.encode(archivo.nombre(), StandardCharsets.UTF_8).replace("+", "%20");
            res.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + nombre);
            res.setContentLengthLong(Files.size(archivo.ruta()));
            Files.copy(archivo.ruta(), res.getOutputStream());
        }
        else if (r.length == 5 && r[0].equals("audiencias") && r[2].equals("anexos") && r[4].equals("documento")) {
            var archivo = servicio.documentoAnexo(usuario, id(new String[] {r[1]}), id(new String[] {r[3]}));
            res.setStatus(200);
            res.setContentType(archivo.tipoContenido());
            res.setHeader("X-Content-Type-Options", "nosniff");
            String nombre = URLEncoder.encode(archivo.nombre(), StandardCharsets.UTF_8).replace("+", "%20");
            res.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + nombre);
            res.setContentLengthLong(Files.size(archivo.ruta()));
            Files.copy(archivo.ruta(), res.getOutputStream());
        }
        else if (r.length == 1 && r[0].equals("perfil")) Json.escribir(res, 200, servicio.perfil(usuario));
        else if (r.length == 1 && r[0].equals("audiencias")) Json.escribir(res, 200, servicio.audiencias(usuario));
        else if (r.length == 2 && r[0].equals("audiencias")) Json.escribir(res, 200, servicio.audiencia(usuario, id(new String[] {r[1]})));
        else if (r.length == 3 && r[0].equals("audiencias") && r[2].equals("anexos"))
            Json.escribir(res, 200, servicio.anexosAudiencia(usuario, id(new String[] {r[1]})));
        else if (r.length == 2 && r[0].equals("peritajes") && r[1].equals("opciones"))
            Json.escribir(res, 200, servicio.opcionesSolicitudPerito(usuario));
        else if (r.length == 1 && r[0].equals("expedientes")) Json.escribir(res, 200, servicio.expedientes(usuario));
        else if (r.length == 1 && r[0].equals("agenda")) Json.escribir(res, 200, servicio.agenda(usuario));
        else if (r.length == 1 && r[0].equals("demandas")) Json.escribir(res, 200, servicio.demandas(usuario));
        else if (r.length == 2 && r[0].equals("demandas")) {
            String audiencia = req.getParameter("audienciaId");
            Json.escribir(res, 200, audiencia == null ? servicio.demanda(usuario, r[1])
                    : servicio.demanda(usuario, r[1], Texto.idNumerico(audiencia)));
        }
        else if (r.length == 3 && r[0].equals("expedientes") && r[2].equals("audiencias"))
            Json.escribir(res, 200, servicio.historial(usuario, r[1]));
        else if (r.length == 1 && r[0].equals("mesas")) Json.escribir(res, 200, servicio.mesas(usuario, req.getParameter("materia")));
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
            String contenido = b.crudo("contenido");
            if (contenido == null || contenido.isBlank()) throw ApiException.invalida("El contenido del acta es obligatorio.");
            servicio.guardarActa(idUsuario, id(new String[] {r[1]}), contenido,
                    Boolean.TRUE.equals(b.booleano("resolutiva")));
            Json.escribir(res, 200, servicio.acta(idUsuario, id(new String[] {r[1]})));
            return;
        }
        if (r.length == 3 && r[0].equals("audiencias") && r[2].equals("reprogramar")) {
            var audiencia = servicio.reprogramar(idUsuario, id(new String[] {r[1]}),
                    Validador.fecha(b.texto("fecha")), Validador.hora(b.texto("hora")));
            Json.escribir(res, 200, audiencia);
            return;
        }
        throw ApiException.noEncontrada("Ruta no encontrada.");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] r = segmentos(req);
        Cuerpo b = Json.cuerpo(req);
        if (r.length == 4 && r[0].equals("audiencias") && r[2].equals("solicitud-perito")) {
            String folioSolicitud = servicio.solicitarPerito(usuario(req).idUsuario(), Texto.idNumerico(r[1]), r[3],
                    Texto.idNumerico(b.requerido("municipioId", "El municipio")),
                    b.requerido("descripcion", "La descripción del caso"),
                    Validador.fecha(b.texto("fechaLimite")));
            Json.escribir(res, 201, folioSolicitud);
            return;
        }
        exigirRuta(r, 1, "audiencias");
        var a = servicio.programar(usuario(req).idUsuario(), b.requerido("folio", "El expediente"),
                b.requerido("materia", "La materia"),
                Validador.fecha(b.texto("fecha")), Validador.hora(b.texto("hora")),
                Texto.idNumerico(b.requerido("mesaId", "La mesa")));
        Json.escribir(res, 201, a);
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] r = segmentos(req);
        if (r.length == 3 && r[0].equals("audiencias") && r[2].equals("finalizar")) {
            Json.escribir(res, 200, servicio.finalizar(usuario(req).idUsuario(), id(new String[] {r[1]})));
            return;
        }
        exigirRuta(r, 3, "cancelar");
        if (!r[0].equals("audiencias")) throw ApiException.noEncontrada("Ruta no encontrada.");
        Json.escribir(res, 200, servicio.cancelar(usuario(req).idUsuario(), id(new String[] {r[1]})));
    }
}

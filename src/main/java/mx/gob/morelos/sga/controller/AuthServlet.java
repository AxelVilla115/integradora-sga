package mx.gob.morelos.sga.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import mx.gob.morelos.sga.dao.UsuarioDAO;
import mx.gob.morelos.sga.model.Credencial;
import mx.gob.morelos.sga.model.SesionUsuario;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.ControlIntentos;
import mx.gob.morelos.sga.util.Cuerpo;
import mx.gob.morelos.sga.util.Json;
import mx.gob.morelos.sga.util.Seguridad;

/**
 * Control de acceso (DFR módulo 1).
 *   POST /api/auth/login   {correo, clave}
 *   POST /api/auth/logout
 *   GET  /api/auth/sesion
 */
public final class AuthServlet extends ApiServlet {
    private final UsuarioDAO usuarios = new UsuarioDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String[] ruta = segmentos(req);
        if (ruta.length == 1 && ruta[0].equals("login")) login(req, res);
        else if (ruta.length == 1 && ruta[0].equals("logout")) {
            HttpSession s = req.getSession(false);
            if (s != null) s.invalidate();
            Json.escribir(res, 200, Map.of("mensaje", "Sesión cerrada."));
        } else throw ApiException.noEncontrada("Ruta no encontrada.");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        exigirRuta(segmentos(req), 1, "sesion");
        SesionUsuario u = usuario(req);
        Json.escribir(res, 200, Map.of("correo", u.correo(), "rol", u.rol(), "cargo", u.cargo() == null ? "" : u.cargo()));
    }

    private void login(HttpServletRequest req, HttpServletResponse res) throws IOException {
        Cuerpo b = Json.cuerpo(req);
        String correo = b.requerido("correo", "El correo electrónico").toLowerCase(Locale.ROOT);
        String clave = b.crudo("clave");
        if (clave == null || clave.isEmpty()) throw ApiException.invalida("La contraseña es obligatoria.");

        long minutos = ControlIntentos.minutosBloqueado(correo);
        if (minutos > 0) throw ApiException.bloqueada("Cuenta bloqueada por intentos fallidos. Intenta de nuevo en " + minutos + " minuto(s).");

        Credencial cr = usuarios.buscarPorCorreo(correo);
        boolean claveOk = Seguridad.verificar(clave, cr == null ? Seguridad.HASH_FALSO : cr.hash());
        if (cr == null || !claveOk) {
            boolean bloqueada = ControlIntentos.fallo(correo);
            throw bloqueada
                ? ApiException.bloqueada("Superaste " + ControlIntentos.MAX_INTENTOS + " intentos. La cuenta se bloqueó por 30 minutos.")
                : ApiException.noAutenticado("Credenciales incorrectas.");
        }
        if (!cr.activo()) throw ApiException.prohibida("La cuenta está inactiva. Contacta al administrador.");

        ControlIntentos.exito(correo);
        usuarios.registrarAcceso(cr.idUsuario());
        HttpSession anterior = req.getSession(false);
        if (anterior != null) anterior.invalidate();           // evita la fijación de sesión
        HttpSession s = req.getSession(true);
        s.setMaxInactiveInterval(30 * 60);
        s.setAttribute(SesionUsuario.ATRIBUTO, new SesionUsuario(cr.idUsuario(), cr.correo(), cr.rol(), cr.cargo()));
        Json.escribir(res, 200, Map.of("correo", cr.correo(), "rol", cr.rol(), "cargo", cr.cargo() == null ? "" : cr.cargo()));
    }
}

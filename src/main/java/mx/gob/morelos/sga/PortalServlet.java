package mx.gob.morelos.sga;

import java.io.IOException;
import java.util.Map;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public final class PortalServlet extends HttpServlet {
    private static final Map<String, String> VIEWS = Map.ofEntries(
        Map.entry("/audiencias", "listado"), Map.entry("/demandas", "listado"), Map.entry("/agenda", "listado"),
        Map.entry("/perfil", "perfil"), Map.entry("/expediente", "expediente"), Map.entry("/audiencia", "audiencia"),
        Map.entry("/sesion", "sesion"), Map.entry("/registro", "registro"), Map.entry("/acceso", "acceso"),
        // Portal de administración
        Map.entry("/admin/abogados", "admin-abogados"), Map.entry("/admin/audiencias", "admin-audiencias"),
        Map.entry("/admin/mesas", "admin-mesas"), Map.entry("/admin/perfil", "admin-perfil"));
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        String route = req.getServletPath();
        if (route.isEmpty() || route.equals("/inicio")) {
            res.sendRedirect(req.getContextPath() + "/audiencias");
            return;
        }
        if (route.equals("/admin")) {
            res.sendRedirect(req.getContextPath() + "/admin/abogados");
            return;
        }
        String view = VIEWS.get(route);
        if (view == null) { res.sendError(404); return; }
        res.setContentType("text/html;charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        req.setAttribute("ruta", route.substring(1).replace('/', '-'));
        req.setAttribute("vista", view);
        String plantilla = view.startsWith("admin-") ? "admin" : "portal";
        req.getRequestDispatcher("/WEB-INF/views/" + plantilla + ".jsp").forward(req, res);
    }
}

package mx.gob.morelos.sga.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import mx.gob.morelos.sga.model.SesionUsuario;
import mx.gob.morelos.sga.util.Json;

/** Restringe el API del portal de abogado al rol correspondiente. */
public final class AbogadoFilter implements Filter {
    @Override
    public void doFilter(ServletRequest rq, ServletResponse rs, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) rq;
        HttpServletResponse res = (HttpServletResponse) rs;
        res.setCharacterEncoding("UTF-8");
        HttpSession s = req.getSession(false);
        Object u = s == null ? null : s.getAttribute(SesionUsuario.ATRIBUTO);
        if (!(u instanceof SesionUsuario su)) { Json.error(res, 401, "Inicia sesión para continuar."); return; }
        if (!SesionUsuario.ROL_ABOGADO.equals(su.rol())) { Json.error(res, 403, "Esta cuenta no tiene acceso al portal del abogado."); return; }
        chain.doFilter(rq, rs);
    }
}

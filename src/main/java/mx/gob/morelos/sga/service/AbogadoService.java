package mx.gob.morelos.sga.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import mx.gob.morelos.sga.dao.AbogadoDAO;
import mx.gob.morelos.sga.dao.AuditoriaDAO;
import mx.gob.morelos.sga.dao.Tx;
import mx.gob.morelos.sga.dao.UsuarioDAO;
import mx.gob.morelos.sga.model.Abogado;
import mx.gob.morelos.sga.model.AbogadoDatos;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Seguridad;

/** Casos de uso y transacciones del módulo de abogados de audiencia. */
public final class AbogadoService {
    private static final String ROL = "ABOGADO_AUDIENCIAS";
    private final AbogadoDAO abogados = new AbogadoDAO();
    private final UsuarioDAO usuarios = new UsuarioDAO();

    public List<Abogado> listar(String id, String nombre) {
        return abogados.listar(id, nombre);
    }

    public Abogado buscar(long id) {
        Abogado abogado = abogados.buscar(id);
        if (abogado == null) throw ApiException.noEncontrada("No se encontró el abogado de audiencia.");
        return abogado;
    }

    public Abogado crear(AbogadoDatos datos, long idAdminUsuario) {
        return Tx.escribir(c -> {
            long idUsuario = UsuarioDAO.crearUsuario(c, ROL, datos.correo(), Seguridad.hash(datos.clave()));
            Abogado creado = abogados.crear(c, datos, idUsuario);
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", creado.codigo(), "CREAR",
                    "Alta de " + creado.nombreCompleto() + " (" + creado.correo() + ")");
            return creado;
        });
    }

    public Abogado actualizar(long id, AbogadoDatos datos, long idAdminUsuario) {
        return Tx.escribir(c -> {
            AbogadoDAO.RegistroBloqueado registro = bloquear(c, id);
            usuarios.actualizarAbogado(c, registro.idUsuario(), datos.correo(),
                    datos.clave() == null ? null : Seguridad.hash(datos.clave()));
            Abogado actualizado = abogados.actualizar(c, id, datos);
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", actualizado.codigo(), "ACTUALIZAR",
                    "Datos editados" + (datos.clave() != null ? " (contraseña restablecida)" : ""));
            return actualizado;
        });
    }

    /** {@code activo == null} alterna el estado actual. */
    public Abogado cambiarEstado(long id, Boolean activo, long idAdminUsuario) {
        return Tx.escribir(c -> {
            AbogadoDAO.RegistroBloqueado registro = bloquear(c, id);
            boolean destino = activo == null ? !registro.activo() : activo;
            if (destino == registro.activo())
                throw ApiException.conflicto("El abogado ya está " + (registro.activo() ? "activo." : "inactivo."));

            Abogado actualizado = abogados.cambiarEstado(c, id, destino);
            usuarios.cambiarEstado(c, registro.idUsuario(), destino);
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", actualizado.codigo(),
                    destino ? "ACTIVAR" : "DESACTIVAR", null);
            return actualizado;
        });
    }

    public void eliminar(long id, long idAdminUsuario) {
        Tx.escribir(c -> {
            AbogadoDAO.RegistroBloqueado registro = bloquear(c, id);
            Abogado existente = abogados.buscar(c, id);
            if (existente == null) throw ApiException.noEncontrada("No se encontró el abogado de audiencia.");
            abogados.eliminar(c, id);
            usuarios.eliminar(c, registro.idUsuario());
            AuditoriaDAO.registrar(c, idAdminUsuario, "ABOGADO", existente.codigo(), "ELIMINAR",
                    "Baja definitiva de " + existente.nombreCompleto());
            return null;
        });
    }

    private AbogadoDAO.RegistroBloqueado bloquear(Connection c, long id) throws SQLException {
        AbogadoDAO.RegistroBloqueado registro = abogados.bloquear(c, id);
        if (registro == null) throw ApiException.noEncontrada("No se encontró el abogado de audiencia.");
        return registro;
    }
}

package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import mx.gob.morelos.sga.model.Mesa;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Texto;

/** CRUD de mesas (MESAS + catálogo MATERIAS). El estado es 'Activa' / 'Inactiva'. */
public final class MesaDAO {
    static final String ACTIVA = "Activa", INACTIVA = "Inactiva";
    private static final List<String> MATERIAS_PERMITIDAS = List.of("Familiar", "Mercantil", "Judicial", "Civil");
    private static final String SELECT =
        "SELECT m.ID_MESA, ma.NOMBRE, m.ESTADO, m.ID_ABOGADO_AUDIENCIA, "
        + "NVL(ab.NOMBRE || ' ' || ab.APELLIDOS, 'Sin asignar') "
        + "FROM MESAS m JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
        + "LEFT JOIN ABOGADOS_AUDIENCIA ab ON ab.ID_ABOGADO_AUDIENCIA = m.ID_ABOGADO_AUDIENCIA ";

    static String codigo(long id) { return String.format("MESA-%03d", id); }

    private static Mesa mapear(ResultSet rs) throws SQLException {
        return new Mesa(rs.getLong(1), codigo(rs.getLong(1)), rs.getString(2),
                ACTIVA.equalsIgnoreCase(rs.getString(3)), rs.getLong(4), rs.getString(5));
    }

    private static Mesa leer(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE m.ID_MESA = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapear(rs) : null; }
        }
    }

    private static long idMateria(Connection c, String nombre) throws SQLException {
        String permitida = MATERIAS_PERMITIDAS.stream().filter(m -> m.equalsIgnoreCase(nombre == null ? "" : nombre.trim()))
                .findFirst().orElseThrow(() -> ApiException.invalida("La materia debe ser Familiar, Mercantil, Judicial o Civil."));
        try (PreparedStatement ps = c.prepareStatement("SELECT ID_MATERIA FROM MATERIAS WHERE UPPER(NOMBRE) = UPPER(?)")) {
            ps.setString(1, permitida);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.regla("La materia " + permitida + " no existe en el catálogo de la base de datos.");
                return rs.getLong(1);
            }
        }
    }

    private static void validarAbogadoActivo(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT a.ACTIVO, u.ACTIVO FROM ABOGADOS_AUDIENCIA a "
                + "JOIN USUARIOS u ON u.ID_USUARIO = a.ID_USUARIO WHERE a.ID_ABOGADO_AUDIENCIA = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.invalida("Selecciona un abogado de audiencia válido.");
                if (rs.getInt(1) != 1 || rs.getInt(2) != 1)
                    throw ApiException.regla("El abogado seleccionado está inactivo.");
            }
        }
    }

    /** Devuelve ESTADO tras bloquear la fila. */
    private static String bloquear(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT ESTADO FROM MESAS WHERE ID_MESA = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.noEncontrada("No se encontró la mesa.");
                return rs.getString(1);
            }
        }
    }

    public List<String> materias() {
        return Tx.leer(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT UPPER(NOMBRE) FROM MATERIAS");
                 ResultSet rs = ps.executeQuery()) {
                Set<String> disponibles = new HashSet<>();
                while (rs.next()) disponibles.add(rs.getString(1).trim().toUpperCase(Locale.ROOT));
                return MATERIAS_PERMITIDAS.stream().filter(m -> disponibles.contains(m.toUpperCase(Locale.ROOT))).toList();
            }
        });
    }

    // ---------------------------------------------------------------- Read
    /** Filtra por materia exacta (SQL) y por código/ID "contiene" (en memoria: son pocas filas). */
    public List<Mesa> listar(String id, String materia) {
        List<Mesa> todas = Tx.leer(c -> {
            String sql = SELECT + (Texto.vacio(materia) ? "" : "WHERE UPPER(ma.NOMBRE) = UPPER(?) ") + "ORDER BY m.ID_MESA";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                if (!Texto.vacio(materia)) ps.setString(1, materia.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    List<Mesa> r = new ArrayList<>();
                    while (rs.next()) r.add(mapear(rs));
                    return r;
                }
            }
        });
        if (Texto.vacio(id)) return todas;
        String f = Texto.normalizar(id);
        return todas.stream().filter(m -> Texto.normalizar(m.codigo()).contains(f)).toList();
    }

    public Mesa buscar(long id) {
        Mesa m = Tx.leer(c -> leer(c, id));
        if (m == null) throw ApiException.noEncontrada("No se encontró la mesa.");
        return m;
    }

    // -------------------------------------------------------------- Create
    public Mesa crear(String materia, long abogadoId, long idAdminUsuario) {
        return Tx.escribir(c -> {
            validarAbogadoActivo(c, abogadoId);
            long id;
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO MESAS (ID_MATERIA, ID_ABOGADO_AUDIENCIA, ESTADO) VALUES (?, ?, ?)", new String[] {"ID_MESA"})) {
                ps.setLong(1, idMateria(c, materia));
                ps.setLong(2, abogadoId);
                ps.setString(3, ACTIVA);
                ps.executeUpdate();
                try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getLong(1); }
            }
            Mesa m = leer(c, id);
            AuditoriaDAO.registrar(c, idAdminUsuario, "MESA", m.codigo(), "CREAR",
                    "Materia: " + m.materia() + ", abogado: " + m.abogadoNombre());
            return m;
        });
    }

    // -------------------------------------------------------------- Update
    /** Cambia la materia sin alterar el estado de la mesa. */
    public Mesa actualizar(long id, String materia, long abogadoId, long idAdminUsuario) {
        return Tx.escribir(c -> {
            bloquear(c, id);
            validarAbogadoActivo(c, abogadoId);
            try (PreparedStatement ps = c.prepareStatement("UPDATE MESAS SET ID_MATERIA = ?, ID_ABOGADO_AUDIENCIA = ? WHERE ID_MESA = ?")) {
                ps.setLong(1, idMateria(c, materia));
                ps.setLong(2, abogadoId);
                ps.setLong(3, id);
                ps.executeUpdate();
            }
            Mesa m = leer(c, id);
            AuditoriaDAO.registrar(c, idAdminUsuario, "MESA", m.codigo(), "ACTUALIZAR",
                    "Materia: " + m.materia() + ", abogado: " + m.abogadoNombre());
            return m;
        });
    }

    /** Activa o desactiva. {@code activa == null} alterna. */
    public Mesa cambiarEstado(long id, Boolean activa, long idAdminUsuario) {
        return Tx.escribir(c -> {
            boolean actual = ACTIVA.equalsIgnoreCase(bloquear(c, id)), destino = activa == null ? !actual : activa;
            if (destino == actual) throw ApiException.conflicto("La mesa ya está " + (actual ? "activa." : "inactiva."));
            try (PreparedStatement ps = c.prepareStatement("UPDATE MESAS SET ESTADO = ? WHERE ID_MESA = ?")) {
                ps.setString(1, destino ? ACTIVA : INACTIVA);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
            Mesa m = leer(c, id);
            AuditoriaDAO.registrar(c, idAdminUsuario, "MESA", m.codigo(), destino ? "ACTIVAR" : "DESACTIVAR", null);
            return m;
        });
    }

    // -------------------------------------------------------------- Delete
    /** Eliminación física; 409 si la mesa ya tiene audiencias. */
    public void eliminar(long id, long idAdminUsuario) {
        Tx.escribir(c -> {
            bloquear(c, id);
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM MESAS WHERE ID_MESA = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
            AuditoriaDAO.registrar(c, idAdminUsuario, "MESA", codigo(id), "ELIMINAR", null);
            return null;
        });
    }
}

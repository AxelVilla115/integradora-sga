package mx.gob.morelos.sga.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import mx.gob.morelos.sga.model.Audiencia;
import mx.gob.morelos.sga.util.ApiException;
import mx.gob.morelos.sga.util.Texto;
import mx.gob.morelos.sga.util.Validador;

/**
 * Administración de audiencias (AUDIENCIAS). Reglas aplicadas aquí, dentro de la transacción y con bloqueo de filas:
 *  - Una audiencia Finalizada solo admite consulta.
 *  - Solo una audiencia "En curso" activa por expediente.
 *  - Misma mesa + fecha + hora solo para una audiencia activa (DFR 4.1 y regla de negocio 6).
 *  - Al asignar: el expediente debe existir (lo asigna Oficialía de Partes), mesa y abogado activos y fecha no pasada (DFR 4.5).
 * "Inactiva" no es un valor de ESTADO: es ACTIVA = 0, de modo que ESTADO conserva el estado previo.
 */
public final class AudienciaDAO {
    private static final String SELECT =
        "SELECT au.ID_AUDIENCIA, r.FOLIO, ma.NOMBRE, au.ID_MESA, au.ID_ABOGADO_AUDIENCIA, ab.CLAVE_EMPLEADO, "
        + "ab.NOMBRE, ab.APELLIDOS, au.FECHA, au.HORA, au.ESTADO, au.ACTIVA "
        + "FROM AUDIENCIAS au "
        + "JOIN OFICIALIA_EXPEDIENTES ex ON ex.ID_EXPEDIENTE = au.ID_EXPEDIENTE "
        + "JOIN OFICIALIA_REGISTROS r ON r.ID_REGISTRO = ex.ID_REGISTRO "
        + "JOIN MESAS m ON m.ID_MESA = au.ID_MESA "
        + "JOIN MATERIAS ma ON ma.ID_MATERIA = m.ID_MATERIA "
        + "JOIN ABOGADOS_AUDIENCIA ab ON ab.ID_ABOGADO_AUDIENCIA = au.ID_ABOGADO_AUDIENCIA ";
    private static final String PENDIENTE = "Pendiente", EN_CURSO = "En curso", FINALIZADA = "Finalizada",
            SIN_PROGRAMAR = "Sin programar", INACTIVA = "Inactiva";

    private static Audiencia mapear(ResultSet rs) throws SQLException {
        boolean activa = rs.getInt(12) == 1;
        String estado = rs.getString(11);
        return new Audiencia(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getLong(4), MesaDAO.codigo(rs.getLong(4)),
                rs.getLong(5), rs.getString(6), rs.getString(7) + " " + rs.getString(8),
                rs.getDate(9).toLocalDate().toString(), rs.getString(10), !activa && !FINALIZADA.equalsIgnoreCase(estado) ? INACTIVA : estado, activa);
    }

    private static Audiencia leer(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE au.ID_AUDIENCIA = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapear(rs) : null; }
        }
    }

    // ---------------------------------------------------------------- Read
    /** Filtros opcionales: materia, estado (incluye "Inactiva") y fecha (AAAA-MM-DD). */
    public List<Audiencia> listar(String materia, String estado, String fecha) {
        return Tx.escribir(c -> {
            sincronizarEstados(c);
            StringBuilder sql = new StringBuilder(SELECT).append("WHERE UPPER(au.ESTADO) <> 'SIN PROGRAMAR'");
            List<Object> p = new ArrayList<>();
            if (!Texto.vacio(materia)) { sql.append(" AND UPPER(ma.NOMBRE) = UPPER(?)"); p.add(materia.trim()); }
            if (!Texto.vacio(estado)) {
                if (INACTIVA.equalsIgnoreCase(estado.trim())) sql.append(" AND au.ACTIVA = 0");
                else { sql.append(" AND au.ACTIVA = 1 AND UPPER(au.ESTADO) = UPPER(?)"); p.add(estado.trim()); }
            }
            if (!Texto.vacio(fecha)) { sql.append(" AND TRUNC(au.FECHA) = ?"); p.add(Date.valueOf(Validador.fecha(fecha))); }
            sql.append(" ORDER BY au.FECHA, au.HORA, ex.NUMERO_EXPEDIENTE");
            try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
                Tx.asignar(ps, p);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Audiencia> r = new ArrayList<>();
                    while (rs.next()) r.add(mapear(rs));
                    return r;
                }
            }
        });
    }

    public Audiencia buscar(long id) {
        Audiencia a = Tx.escribir(c -> { sincronizarEstados(c); return leer(c, id); });
        if (a == null) throw ApiException.noEncontrada("No se encontró la audiencia.");
        return a;
    }

    // -------------------------------------------------------------- Create
    /** Programa una audiencia Pendiente para un expediente existente (DFR 4.5). */
    public Audiencia crear(String numeroExpediente, LocalDate fecha, String hora, long idMesa, long idAbogado, long idAdminUsuario) {
        return Tx.escribir(c -> crear(c, numeroExpediente, fecha, hora, idMesa, idAbogado, idAdminUsuario));
    }

    /** Variante para que otro caso de uso coordine esta escritura dentro de su transacción. */
    public Audiencia crear(Connection c, String numeroExpediente, LocalDate fecha, String hora,
                           long idMesa, long idAbogado, long idActorUsuario) throws SQLException {
        long idExpediente = bloquearExpediente(c, numeroExpediente);
        bloquearMesa(c, idMesa);
        validarFechaFutura(fecha);
        validarMesaActiva(c, idMesa);
        validarAbogadoActivo(c, idAbogado);
        validarChoque(c, idMesa, fecha, hora, -1);
        long id;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO AUDIENCIAS (ID_EXPEDIENTE, ID_MESA, ID_ABOGADO_AUDIENCIA, FECHA, HORA, ESTADO, ACTIVA) VALUES (?, ?, ?, ?, ?, ?, 1)",
                new String[] {"ID_AUDIENCIA"})) {
            ps.setLong(1, idExpediente);
            ps.setLong(2, idMesa);
            ps.setLong(3, idAbogado);
            ps.setDate(4, Date.valueOf(fecha));
            ps.setString(5, hora);
            ps.setString(6, PENDIENTE);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getLong(1); }
        }
        Audiencia a = leer(c, id);
        AuditoriaDAO.registrar(c, idActorUsuario, "AUDIENCIA", String.valueOf(id), "CREAR",
                "Expediente " + a.folio() + ", " + a.fecha() + " " + a.hora() + ", " + a.mesaCodigo() + ", " + a.abogadoCodigo());
        return a;
    }

    // -------------------------------------------------------------- Update
    /** Edita fecha, hora, abogado y mesa. Las validaciones de vigencia solo se exigen a lo que cambia. */
    public Audiencia actualizar(long id, LocalDate fecha, String hora, long idAbogado, long idMesa, long idAdminUsuario) {
        return Tx.escribir(c -> actualizar(c, id, fecha, hora, idAbogado, idMesa, idAdminUsuario));
    }

    /** Variante transaccional para reprogramar desde el portal del abogado. */
    public Audiencia actualizar(Connection c, long id, LocalDate fecha, String hora, long idAbogado, long idMesa,
                                long idActorUsuario) throws SQLException {
        sincronizarEstados(c);
        Fila f = bloquearAudiencia(c, id);
        if (FINALIZADA.equalsIgnoreCase(f.estado)) throw ApiException.regla("Una audiencia finalizada solo admite consulta.");
        bloquearExpedienteId(c, f.idExpediente);
        bloquearMesa(c, idMesa);
        if (!fecha.equals(f.fecha)) validarFechaFutura(fecha);
        if (idMesa != f.idMesa) validarMesaActiva(c, idMesa); else existeMesa(c, idMesa);
        if (idAbogado != f.idAbogado) validarAbogadoActivo(c, idAbogado); else existeAbogado(c, idAbogado);
        if (f.activa) validarChoque(c, idMesa, fecha, hora, id);
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE AUDIENCIAS SET FECHA = ?, HORA = ?, ID_ABOGADO_AUDIENCIA = ?, ID_MESA = ?, ESTADO = ? WHERE ID_AUDIENCIA = ?")) {
            ps.setDate(1, Date.valueOf(fecha));
            ps.setString(2, hora);
            ps.setLong(3, idAbogado);
            ps.setLong(4, idMesa);
            ps.setString(5, estadoParaHorario(fecha, hora));
            ps.setLong(6, id);
            ps.executeUpdate();
        }
        Audiencia a = leer(c, id);
        AuditoriaDAO.registrar(c, idActorUsuario, "AUDIENCIA", String.valueOf(id), "ACTUALIZAR",
                a.fecha() + " " + a.hora() + ", " + a.mesaCodigo() + ", " + a.abogadoCodigo());
        return a;
    }

    /** Reprogramación temporal de pruebas: actualiza fecha y hora incluso en audiencias inactivas o finalizadas. */
    public Audiencia reprogramar(Connection c, long id, LocalDate fecha, String hora, long idActorUsuario) throws SQLException {
        Fila f = bloquearAudiencia(c, id);
        if (FINALIZADA.equalsIgnoreCase(f.estado)) throw ApiException.regla("Una audiencia finalizada solo admite consulta.");
        bloquearExpedienteId(c, f.idExpediente);
        bloquearMesa(c, f.idMesa);
        if (!fecha.equals(f.fecha)) validarFechaFutura(fecha);
        existeMesa(c, f.idMesa);
        if (f.activa) validarChoque(c, f.idMesa, fecha, hora, id);
        try (PreparedStatement ps = c.prepareStatement("UPDATE AUDIENCIAS SET FECHA = ?, HORA = ?, ESTADO = ? WHERE ID_AUDIENCIA = ?")) {
            ps.setDate(1, Date.valueOf(fecha));
            ps.setString(2, hora);
            ps.setString(3, estadoParaHorario(fecha, hora));
            ps.setLong(4, id);
            ps.executeUpdate();
        }
        Audiencia a = leer(c, id);
        AuditoriaDAO.registrar(c, idActorUsuario, "AUDIENCIA", String.valueOf(id), "REPROGRAMAR",
                a.fecha() + " " + a.hora() + ", " + a.mesaCodigo());
        return a;
    }

    /**
     * Activa o desactiva (ACTIVA). {@code activa == null} alterna. Al reactivar se revalida la regla de "una sola
     * audiencia en proceso por expediente" y que el horario siga libre.
     */
    public Audiencia cambiarEstado(long id, Boolean activa, long idAdminUsuario) {
        return Tx.escribir(c -> cambiarEstado(c, id, activa, idAdminUsuario));
    }

    /** Variante para que un caso de uso con autorización propia conserve una sola transacción. */
    public Audiencia cambiarEstado(Connection c, long id, Boolean activa, long idActorUsuario) throws SQLException {
        sincronizarEstados(c);
        Fila f = bloquearAudiencia(c, id);
        if (FINALIZADA.equalsIgnoreCase(f.estado)) throw ApiException.regla("Una audiencia finalizada solo admite consulta.");
        boolean destino = activa == null ? !f.activa : activa;
        if (destino == f.activa) throw ApiException.conflicto("La audiencia ya está " + (f.activa ? "activa." : "inactiva."));
        if (destino) {
            bloquearExpedienteId(c, f.idExpediente);
            bloquearMesa(c, f.idMesa);
            if (EN_CURSO.equalsIgnoreCase(f.estado) || "En proceso".equalsIgnoreCase(f.estado)) validarUnaEnProceso(c, f.idExpediente, id);
            validarChoque(c, f.idMesa, f.fecha, f.hora, id);
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE AUDIENCIAS SET ACTIVA = ? WHERE ID_AUDIENCIA = ?")) {
            ps.setInt(1, destino ? 1 : 0);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
        AuditoriaDAO.registrar(c, idActorUsuario, "AUDIENCIA", String.valueOf(id), destino ? "ACTIVAR" : "DESACTIVAR", "Estado: " + f.estado);
        return leer(c, id);
    }

    /** Cancela la programación conservando la audiencia, el acta y el indicador ACTIVA. */
    public Audiencia desprogramar(Connection c, long id, long idActorUsuario) throws SQLException {
        Fila f = bloquearAudiencia(c, id);
        if (FINALIZADA.equalsIgnoreCase(f.estado)) throw ApiException.regla("Una audiencia finalizada no se puede cancelar.");
        if (SIN_PROGRAMAR.equalsIgnoreCase(f.estado)) throw ApiException.conflicto("La audiencia ya está sin programar.");
        try (PreparedStatement ps = c.prepareStatement("UPDATE AUDIENCIAS SET ESTADO = ? WHERE ID_AUDIENCIA = ?")) {
            ps.setString(1, SIN_PROGRAMAR);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
        AuditoriaDAO.registrar(c, idActorUsuario, "AUDIENCIA", String.valueOf(id), "CANCELAR",
                "La demanda regresó a la agenda; la audiencia se conservó en el historial.");
        return leer(c, id);
    }

    /** Promueve al estado En curso las audiencias cuya fecha y hora de inicio ya llegaron. */
    public void sincronizarEstados(Connection c) throws SQLException {
        LocalDate hoy = LocalDate.now(Validador.ZONA);
        String hora = LocalTime.now(Validador.ZONA).withSecond(0).withNano(0).toString();
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE AUDIENCIAS SET ESTADO = CASE WHEN FECHA < ? OR (FECHA = ? AND HORA <= ?) "
                + "THEN ? ELSE ? END WHERE ACTIVA = 1 AND UPPER(ESTADO) IN ('PENDIENTE', 'EN CURSO', 'EN PROCESO')")) {
            ps.setDate(1, Date.valueOf(hoy));
            ps.setDate(2, Date.valueOf(hoy));
            ps.setString(3, hora);
            ps.setString(4, EN_CURSO);
            ps.setString(5, PENDIENTE);
            ps.executeUpdate();
        }
    }

    /** Finaliza una audiencia solo después de su inicio y deja constancia en el historial. */
    public Audiencia finalizar(Connection c, long id, long idActorUsuario) throws SQLException {
        Fila f = bloquearAudiencia(c, id);
        if (!f.activa) throw ApiException.regla("No se puede finalizar una audiencia cancelada.");
        if (FINALIZADA.equalsIgnoreCase(f.estado)) throw ApiException.conflicto("La audiencia ya está finalizada.");
        if (!EN_CURSO.equalsIgnoreCase(f.estado) && !"En proceso".equalsIgnoreCase(f.estado))
            throw ApiException.regla("Solo puedes finalizar una audiencia que esté en curso.");
        try (PreparedStatement ps = c.prepareStatement("UPDATE AUDIENCIAS SET ESTADO = ? WHERE ID_AUDIENCIA = ?")) {
            ps.setString(1, FINALIZADA);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
        AuditoriaDAO.registrar(c, idActorUsuario, "AUDIENCIA", String.valueOf(id), "FINALIZAR", "Audiencia finalizada.");
        return leer(c, id);
    }

    // ------------------------------------------------------ Apoyo / reglas
    private record Fila(long idExpediente, long idMesa, long idAbogado, LocalDate fecha, String hora, String estado, boolean activa) {}

    private static Fila bloquearAudiencia(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ID_EXPEDIENTE, ID_MESA, ID_ABOGADO_AUDIENCIA, FECHA, HORA, ESTADO, ACTIVA FROM AUDIENCIAS WHERE ID_AUDIENCIA = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.noEncontrada("No se encontró la audiencia.");
                return new Fila(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getDate(4).toLocalDate(), rs.getString(5), rs.getString(6), rs.getInt(7) == 1);
            }
        }
    }

    // Orden de bloqueo constante (audiencia → expediente → mesa) para evitar interbloqueos.
    private static long bloquearExpediente(Connection c, String folio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT ex.ID_EXPEDIENTE FROM OFICIALIA_EXPEDIENTES ex "
                + "JOIN OFICIALIA_REGISTROS r ON r.ID_REGISTRO = ex.ID_REGISTRO "
                + "WHERE r.FOLIO = ? FOR UPDATE OF ex.ID_EXPEDIENTE")) {
            ps.setString(1, folio);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw ApiException.regla("La demanda " + folio + " no tiene un expediente asignado por Oficialía de Partes.");
                return rs.getLong(1);
            }
        }
    }

    private static void bloquearExpedienteId(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT ID_EXPEDIENTE FROM OFICIALIA_EXPEDIENTES WHERE ID_EXPEDIENTE = ? FOR UPDATE")) {
            ps.setLong(1, id);
            ps.executeQuery().close();
        }
    }

    private static void bloquearMesa(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT ID_MESA FROM MESAS WHERE ID_MESA = ? FOR UPDATE")) {
            ps.setLong(1, id);
            ps.executeQuery().close();
        }
    }

    private static void validarFechaFutura(LocalDate fecha) {
        if (fecha.isBefore(LocalDate.now(Validador.ZONA))) throw ApiException.regla("La fecha de la audiencia no puede ser una fecha pasada.");
    }

    private static String estadoParaHorario(LocalDate fecha, String hora) {
        return LocalDateTime.of(fecha, LocalTime.parse(hora)).isAfter(LocalDateTime.now(Validador.ZONA)) ? PENDIENTE : EN_CURSO;
    }

    private static String estadoDe(Connection c, String sql, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    private static void existeMesa(Connection c, long id) throws SQLException {
        if (estadoDe(c, "SELECT ESTADO FROM MESAS WHERE ID_MESA = ?", id) == null) throw ApiException.regla("La mesa seleccionada no existe.");
    }

    private static void existeAbogado(Connection c, long id) throws SQLException {
        if (estadoDe(c, "SELECT TO_CHAR(ACTIVO) FROM ABOGADOS_AUDIENCIA WHERE ID_ABOGADO_AUDIENCIA = ?", id) == null)
            throw ApiException.regla("El abogado de audiencia seleccionado no existe.");
    }

    private static void validarMesaActiva(Connection c, long id) throws SQLException {
        String e = estadoDe(c, "SELECT ESTADO FROM MESAS WHERE ID_MESA = ?", id);
        if (e == null) throw ApiException.regla("La mesa seleccionada no existe.");
        if (!MesaDAO.ACTIVA.equalsIgnoreCase(e)) throw ApiException.regla("La mesa seleccionada está inactiva.");
    }

    private static void validarAbogadoActivo(Connection c, long id) throws SQLException {
        String e = estadoDe(c, "SELECT TO_CHAR(ACTIVO) FROM ABOGADOS_AUDIENCIA WHERE ID_ABOGADO_AUDIENCIA = ?", id);
        if (e == null) throw ApiException.regla("El abogado de audiencia seleccionado no existe.");
        if (!"1".equals(e)) throw ApiException.regla("El abogado de audiencia seleccionado está inactivo.");
    }

    /** Misma mesa, fecha y hora que otra audiencia activa (excluye {@code excluirId}). */
    private static void validarChoque(Connection c, long idMesa, LocalDate fecha, String hora, long excluirId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM AUDIENCIAS WHERE ID_MESA = ? AND TRUNC(FECHA) = ? AND HORA = ? AND ACTIVA = 1 "
                + "AND UPPER(ESTADO) <> 'SIN PROGRAMAR' AND ID_AUDIENCIA <> ?")) {
            ps.setLong(1, idMesa);
            ps.setDate(2, Date.valueOf(fecha));
            ps.setString(3, hora);
            ps.setLong(4, excluirId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) throw ApiException.conflicto("Ya existe una audiencia en esa mesa, fecha y hora.");
            }
        }
    }

    private static void validarUnaEnProceso(Connection c, long idExpediente, long excluirId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM AUDIENCIAS WHERE ID_EXPEDIENTE = ? AND ACTIVA = 1 AND ESTADO IN (?, 'En proceso') AND ID_AUDIENCIA <> ?")) {
            ps.setLong(1, idExpediente);
            ps.setString(2, EN_CURSO);
            ps.setLong(3, excluirId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) throw ApiException.conflicto(
                        "La demanda ya tiene una audiencia en curso. Solo puede haber una audiencia en curso por demanda.");
            }
        }
    }
}

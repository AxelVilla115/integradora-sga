package mx.gob.morelos.sga.model;

public record Mesa(long id, String codigo, String materia, boolean activa,
                   long abogadoId, String abogadoNombre) {
    public Mesa(long id, String codigo, String materia, boolean activa) {
        this(id, codigo, materia, activa, 0, "Sin asignar");
    }
}

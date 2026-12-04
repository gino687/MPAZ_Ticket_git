package cl.mpaz.tickets;

public enum Categoria {
    INFRAESTRUCTURA("Infraestructura", "Electricidad"),
    TECNOLOGIA("Tecnología", "Computador / notebook"),
    MOBILIARIO("Mobiliario", "Sillas"),
    OTRA("Otra", "Otra");

    public final String etiqueta;
    /** Subcategoria que se usa al cambiar un ticket a esta categoria. */
    public final String primeraSubcategoria;

    Categoria(String etiqueta, String primeraSubcategoria) {
        this.etiqueta = etiqueta; this.primeraSubcategoria = primeraSubcategoria;
    }
}

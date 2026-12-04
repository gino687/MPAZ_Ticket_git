package cl.mpaz.tickets;

public enum Estado {
    PENDIENTE("Pendiente"), REVISADO("Revisado"), ASIGNADO("Asignado"), EN_PROCESO("En proceso"),
    SOLUCIONADO("Solucionado"), CERRADO("Cerrado"), CANCELADO("Cancelado");

    public final String etiqueta;

    Estado(String etiqueta) { this.etiqueta = etiqueta; }

    /** Un ticket abierto todavia se puede gestionar y comentar. */
    public boolean abierto() { return this != CERRADO && this != CANCELADO; }
}

package cl.mpaz.tickets;

public enum Prioridad {
    SIN_DEFINIR("Sin definir"), BAJA("Baja"), MEDIA("Media"), ALTA("Alta"), URGENTE("Urgente");

    public final String etiqueta;

    Prioridad(String etiqueta) { this.etiqueta = etiqueta; }
}

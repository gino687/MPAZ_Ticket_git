package cl.mpaz.tickets;

import jakarta.persistence.*;

/** Fotografia subida desde la app (se guarda en la base de datos). */
@Entity
@Table(name = "archivos", schema = "tickets")
public class Archivo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String tipo;
    public byte[] contenido;
    public Long creado;
}

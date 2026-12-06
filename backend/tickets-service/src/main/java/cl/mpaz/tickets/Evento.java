package cl.mpaz.tickets;

import jakarta.persistence.*;

/** Una linea del historial de cambios del ticket. */
@Entity
@Table(name = "eventos", schema = "tickets")
public class Evento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id")
    public Ticket ticket;
    public Long fecha;
    public String titulo;
    public String detalle;
    public String autor;
}

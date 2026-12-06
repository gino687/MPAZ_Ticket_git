package cl.mpaz.tickets;

import jakarta.persistence.*;

@Entity
@Table(name = "comentarios", schema = "tickets")
public class Comentario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id")
    public Ticket ticket;
    public String autor;
    @Enumerated(EnumType.STRING)
    public Rol rol;
    public String texto;
    public Long fecha;
}

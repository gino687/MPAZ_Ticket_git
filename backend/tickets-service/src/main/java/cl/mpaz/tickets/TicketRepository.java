package cl.mpaz.tickets;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findAllByOrderByIdAsc();
    List<Ticket> findBySolicitanteIdOrderByIdAsc(Long solicitanteId);
    List<Ticket> findByAsignadoAOrderByIdAsc(Long asignadoA);
    boolean existsByCodigo(String codigo);

    @Query(value = "SELECT nextval('tickets.tickets_id_seq')", nativeQuery = true)
    long siguienteId();

    @Query(value = "SELECT setval('tickets.tickets_id_seq', GREATEST((SELECT COALESCE(MAX(id), 1) FROM tickets.tickets), 1))", nativeQuery = true)
    long ajustarSecuencia();
}

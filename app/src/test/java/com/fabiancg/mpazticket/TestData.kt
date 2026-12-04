package com.fabiancg.mpazticket

import kotlinx.coroutines.runBlocking

/** DAO falso en memoria. Solo se usa en test/, nunca en la aplicación (igual que FakeProductoDao). */
class FakeTicketDao : TicketDao() {
    private val lock = Any()
    private val usuariosBd = mutableListOf<UsuarioEntity>()
    private val ticketsBd = mutableMapOf<Int, TicketEntity>()
    private val comentariosBd = mutableListOf<ComentarioEntity>()
    private val eventosBd = mutableListOf<EventoEntity>()
    private var siguienteId = 1L

    val usuariosGuardados get() = synchronized(lock) { usuariosBd.toList() }
    val ticketsGuardados get() = synchronized(lock) { ticketsBd.values.toList() }
    val comentariosGuardados get() = synchronized(lock) { comentariosBd.toList() }
    val eventosGuardados get() = synchronized(lock) { eventosBd.toList() }

    override suspend fun usuarios(): List<UsuarioEntity> = usuariosGuardados
    override suspend fun tickets(): List<TicketEntity> = ticketsGuardados
    override suspend fun comentarios(): List<ComentarioEntity> = comentariosGuardados.sortedWith(compareBy({ it.fecha }, { it.id }))
    override suspend fun eventos(): List<EventoEntity> = eventosGuardados.sortedWith(compareBy({ it.fecha }, { it.id }))

    override suspend fun guardarUsuarios(lista: List<UsuarioEntity>) {
        synchronized(lock) { lista.forEach { u -> usuariosBd.removeAll { it.id == u.id }; usuariosBd.add(u) } }
    }

    override suspend fun guardarTicket(ticket: TicketEntity) {
        synchronized(lock) { ticketsBd[ticket.id] = ticket }
    }

    override suspend fun guardarComentarios(lista: List<ComentarioEntity>) {
        synchronized(lock) { lista.forEach { comentariosBd.add(it.copy(id = siguienteId++)) } }
    }

    override suspend fun guardarEventos(lista: List<EventoEntity>) {
        synchronized(lock) { lista.forEach { eventosBd.add(it.copy(id = siguienteId++)) } }
    }

    override suspend fun borrarComentarios(ticketId: Int) {
        synchronized(lock) { comentariosBd.removeAll { it.ticketId == ticketId } }
    }

    override suspend fun borrarEventos(ticketId: Int) {
        synchronized(lock) { eventosBd.removeAll { it.ticketId == ticketId } }
    }
}

/** Deja el repositorio con la base falsa vacía: se cargan los 5 usuarios y los 3 tickets de ejemplo. */
fun repoLimpio(): FakeTicketDao {
    RepositorioTickets.reiniciarParaPruebas()
    val fake = FakeTicketDao()
    RepositorioTickets.iniciarCon(fake)
    return fake
}

fun ticketDe(id: Int): Ticket = RepositorioTickets.tickets.value.first { it.id == id }
fun usuarioDe(id: Int): Usuario = RepositorioTickets.usuario(id)!!

/** Espera (máx. 3 s) a que se cumpla una condición: el repositorio guarda en un hilo aparte. */
fun esperarHasta(maxMs: Long = 3000, condicion: () -> Boolean): Boolean {
    val fin = System.currentTimeMillis() + maxMs
    while (System.currentTimeMillis() < fin) {
        if (condicion()) return true
        Thread.sleep(20)
    }
    return condicion()
}

fun ticketEjemplo() = Ticket(
    id = 7, codigo = "MPAZ-0007", titulo = "Titulo", descripcion = "Desc",
    categoria = Categoria.TECNOLOGIA, subcategoria = "Proyector", ubicacion = "Laboratorio",
    fotos = listOf("/a.jpg", "/b.jpg"), solicitanteId = 1, creado = 1000L,
    comentarios = listOf(Comentario("Ana Rojas", Rol.SOLICITANTE, "Hola", 2000L)),
    historial = listOf(Evento(1500L, "Ticket creado", "detalle", "Ana Rojas"))
)

fun usuarioEjemplo() = Usuario(1, "Ana Rojas", "Profesora", Rol.SOLICITANTE, "ana", "1234")

/** Para pruebas que parten con una base que ya tiene datos. */
fun FakeTicketDao.precargar(t: Ticket = ticketEjemplo()) = runBlocking {
    guardarUsuarios(listOf(usuarioEjemplo().aEntidad()))
    guardarCompleto(t.aEntidad(), t.comentariosEntidad(), t.eventosEntidad())
}

-- Tablas equivalentes a TicketEntity, ComentarioEntity y EventoEntity de Room, mas la tabla de fotos.
-- solicitante_id y asignado_a guardan el id del usuario (vive en el microservicio de usuarios).
CREATE SEQUENCE tickets_id_seq START 1;

CREATE TABLE tickets (
    id               BIGINT       PRIMARY KEY,
    codigo           VARCHAR(20)  NOT NULL UNIQUE,
    titulo           VARCHAR(200) NOT NULL,
    descripcion      TEXT         NOT NULL,
    categoria        VARCHAR(20)  NOT NULL,
    subcategoria     VARCHAR(100) NOT NULL,
    ubicacion        VARCHAR(250) NOT NULL,
    fotos            TEXT         NOT NULL DEFAULT '',
    solicitante_id   BIGINT       NOT NULL,
    creado           BIGINT       NOT NULL,
    prioridad        VARCHAR(20)  NOT NULL,
    estado           VARCHAR(20)  NOT NULL,
    asignado_a       BIGINT,
    fecha_asignacion BIGINT,
    acciones         TEXT         NOT NULL DEFAULT '',
    materiales       TEXT         NOT NULL DEFAULT '',
    evidencia        TEXT         NOT NULL DEFAULT '',
    fecha_solucion   BIGINT,
    fecha_cierre     BIGINT
);
CREATE INDEX idx_tickets_solicitante ON tickets (solicitante_id);
CREATE INDEX idx_tickets_asignado ON tickets (asignado_a);

CREATE TABLE comentarios (
    id        BIGSERIAL    PRIMARY KEY,
    ticket_id BIGINT       NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    autor     VARCHAR(120) NOT NULL,
    rol       VARCHAR(20)  NOT NULL,
    texto     TEXT         NOT NULL,
    fecha     BIGINT       NOT NULL
);
CREATE INDEX idx_comentarios_ticket ON comentarios (ticket_id);

CREATE TABLE eventos (
    id        BIGSERIAL    PRIMARY KEY,
    ticket_id BIGINT       NOT NULL REFERENCES tickets (id) ON DELETE CASCADE,
    fecha     BIGINT       NOT NULL,
    titulo    VARCHAR(200) NOT NULL,
    detalle   TEXT         NOT NULL DEFAULT '',
    autor     VARCHAR(250) NOT NULL
);
CREATE INDEX idx_eventos_ticket ON eventos (ticket_id);

-- Fotografias (reemplazan a los archivos locales del telefono). En tickets.fotos / tickets.evidencia
-- se guarda la referencia "archivo:<id>".
CREATE TABLE archivos (
    id        BIGSERIAL    PRIMARY KEY,
    tipo      VARCHAR(60)  NOT NULL,
    contenido BYTEA        NOT NULL,
    creado    BIGINT       NOT NULL
);

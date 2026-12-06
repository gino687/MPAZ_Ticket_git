-- Tabla de usuarios (equivale a UsuarioEntity de Room). Las claves se guardan con hash BCrypt.
-- Todo con el esquema escrito explicito: no depende del search_path de la conexion.
CREATE SEQUENCE usuarios.usuarios_id_seq START 1;

CREATE TABLE usuarios.usuarios (
    id          BIGINT       PRIMARY KEY,
    nombre      VARCHAR(120) NOT NULL,
    cargo       VARCHAR(120) NOT NULL DEFAULT '',
    rol         VARCHAR(20)  NOT NULL,
    usuario     VARCHAR(60)  NOT NULL UNIQUE,
    clave_hash  VARCHAR(100) NOT NULL
);

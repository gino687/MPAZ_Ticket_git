-- Deja la base de Neon limpia para que Flyway vuelva a crear las tablas.
-- USELO SOLO SI TODAVIA NO HAY DATOS REALES (por ejemplo, si el despliegue nunca llego a funcionar).
-- Si ya migro tickets o ya hay usuarios con datos que quiere conservar, NO lo ejecute.
-- Se ejecuta en Neon > SQL Editor.
DROP SCHEMA IF EXISTS usuarios CASCADE;
DROP SCHEMA IF EXISTS tickets CASCADE;
DROP TABLE IF EXISTS public.comentarios, public.eventos, public.archivos, public.tickets, public.usuarios CASCADE;
DROP SEQUENCE IF EXISTS public.usuarios_id_seq, public.tickets_id_seq;
DROP TABLE IF EXISTS public.flyway_schema_history;

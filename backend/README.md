# Backend de MPAZ Gestión de Tickets (Spring Boot + Neon + Render)

```
App Android --Retrofit/HTTPS--> usuarios-service  (Render) --\
                           \--> tickets-service   (Render) ---+--> Neon (PostgreSQL)
                                  tickets-service --REST--> usuarios-service
```

| Servicio | Qué hace | Esquema en Neon |
|---|---|---|
| `usuarios-service` | Login (emite el token JWT) y CRUD de usuarios | `usuarios` |
| `tickets-service` | CRUD de tickets, reglas de negocio, permisos por rol, historial, comentarios y fotos | `tickets` |

Los dos usan la **misma base de datos de Neon**, cada uno con su propio esquema (Flyway crea las tablas solas al arrancar).
Los tickets guardan solo el **id** del usuario; `tickets-service` consulta a `usuarios-service` (`GET /api/usuarios/{id}`)
al asignar un responsable.

## 1. Crear la base de datos en Neon
1. En https://neon.com cree un proyecto (PostgreSQL).
2. En **Connection details** copie: **Host**, **Database**, **User** y **Password**.
   Use el host **directo** (sin `-pooler`): Flyway y el pooler de Neon no se llevan bien.
3. No cree tablas a mano: al arrancar, cada servicio crea su esquema y sus tablas.

## 2. Probar en su computador (opcional, requiere Java 17 y Maven)
```bash
export DB_HOST=ep-xxxx.us-east-2.aws.neon.tech DB_NAME=neondb DB_USER=... DB_PASSWORD=...
export JWT_SECRET="una-frase-secreta-de-mas-de-32-caracteres"
export USUARIOS_URL=http://localhost:8081

cd usuarios-service && mvn spring-boot:run          # puerto 8081 (otra terminal para el siguiente)
cd tickets-service  && mvn spring-boot:run          # puerto 8082
mvn test                                            # pruebas unitarias (en cada carpeta)

USUARIOS_URL=http://localhost:8081 TICKETS_URL=http://localhost:8082 ../probar_api.sh
```
La primera vez que arranca `usuarios-service` crea los 5 usuarios que ya existían en la app
(ana, luis, admin, pedro, tecnico) con la clave `CLAVE_INICIAL` (por defecto `1234`).

## 3. Publicar en Render
1. Suba el proyecto a GitHub (con la carpeta `backend/` y el archivo `render.yaml` en la raíz).
2. En Render: **New > Blueprint** y elija el repositorio. Se crean `mpaz-usuarios` y `mpaz-tickets`.
3. Complete las variables en **cada** servicio:
   `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (**el mismo valor en ambos**, mínimo 32 caracteres).
   En `mpaz-usuarios` agregue `CLAVE_INICIAL` (elija una clave distinta de 1234). En `mpaz-tickets` agregue
   `USUARIOS_URL` con la URL de `mpaz-usuarios` (ej. `https://mpaz-usuarios.onrender.com`, sin `/` final).
4. Cuando ambos digan **Live**, compruebe `https://<su-servicio>.onrender.com/salud` en el navegador.
5. Ejecute `probar_api.sh` con las URLs de Render.

> Plan gratuito: Render "duerme" el servicio tras ~15 min sin uso y la primera petición puede tardar cerca de un minuto.
> Neon también suspende el cómputo sin uso. La app tiene tiempos de espera largos por esto.

## 4. Conectar la app Android
1. En `app/src/main/java/com/fabiancg/mpazticket/red/ApiConfig.kt` reemplace `USUARIOS_RENDER` y `TICKETS_RENDER`
   por las URLs reales (terminan en `/`).
2. Para probar con servicios locales desde el emulador use `MODO_LOCAL = true` (usa `10.0.2.2:8081` y `:8082`).
3. Sincronice Gradle y ejecute la app. Inicie sesión con `admin` y la clave inicial.

## 5. Migración de los datos que ya existían
- **Usuarios:** los 5 usuarios originales los crea `usuarios-service` con los mismos ids, nombres, cargos y roles.
- **Tickets, comentarios, historial y fotos:** viven en la base local (Room) de cada teléfono, que el backend no puede
  leer. La app los sube sola: **la primera vez que un ADMINISTRADOR inicia sesión** en un teléfono que tenga datos locales,
  la app envía usuarios y tickets (con id, código, fechas, comentarios, historial y relaciones) y sube las fotos.
  Aparece el aviso "Datos locales migrados al servidor: ...".
- No se borra nada: la base local queda intacta y el servidor **omite lo que ya existe**, así que no se duplica.
- Si falla (sin internet, servidor dormido), no se marca como hecha y se reintenta en el siguiente login de administrador.
- Si hay datos en más de un teléfono, repita el inicio de sesión de administrador en cada uno.

## 6. Endpoints (todos, salvo login y /salud, exigen `Authorization: Bearer <token>`)

**usuarios-service**
| Método y ruta | Quién | Descripción |
|---|---|---|
| `POST /api/auth/login` | público | `{usuario, clave}` → `{token, usuario}` (401 si es incorrecto) |
| `GET /api/usuarios` · `GET /api/usuarios/{id}` | cualquier sesión | listar / obtener (sin clave) |
| `POST /api/usuarios` | ADMINISTRADOR | crear (clave con hash BCrypt) |
| `PUT /api/usuarios/{id}` | ADMINISTRADOR | modificar (la clave es opcional) |
| `DELETE /api/usuarios/{id}` | ADMINISTRADOR | eliminar (no su propia cuenta) |
| `POST /api/usuarios/importar` | ADMINISTRADOR | migrar usuarios conservando su id |
| `GET /salud` | público | estado del servicio |

**tickets-service**
| Método y ruta | Quién | Descripción |
|---|---|---|
| `GET /api/tickets` · `GET /api/tickets/{id}` | según rol | admin ve todos; solicitante los suyos; responsable los asignados |
| `POST /api/tickets` | solicitante o admin | crear (código `MPAZ-0001`, estado Pendiente) |
| `PATCH /api/tickets/{id}/prioridad` | ADMINISTRADOR | categoría y prioridad (Pendiente → Revisado) |
| `PATCH /api/tickets/{id}/asignacion` | ADMINISTRADOR | asignar / reasignar responsable |
| `PATCH /api/tickets/{id}/estado` | según rol | admin: cualquiera; responsable: Asignado→En proceso y En proceso→Solucionado (con acciones); solicitante: cancelar si está Pendiente |
| `POST /api/tickets/{id}/comentarios` | quien ve el ticket | solo mientras está abierto |
| `PUT /api/tickets/{id}/avance` | responsable asignado | acciones y materiales |
| `POST /api/tickets/{id}/evidencias` | responsable asignado | agrega la referencia de una foto |
| `DELETE /api/tickets/{id}` | ADMINISTRADOR | eliminar (con sus comentarios e historial) |
| `POST /api/tickets/importar` | ADMINISTRADOR | migrar tickets completos |
| `POST /api/archivos` · `GET /api/archivos/{id}` | cualquier sesión | subir / ver foto (máx. 8 MB) |

## 7. Si el servicio no arranca: `relation "usuarios" does not exist`
Neon descarta el parametro `search_path` de la conexion, asi que el esquema se escribe explicito en el codigo y en los
SQL. Si una version anterior ya dejo tablas en el lugar equivocado, Flyway cree que ya las creo. Si TODAVIA NO hay datos
reales, ejecute `reiniciar_base_neon.sql` en Neon > SQL Editor y vuelva a desplegar. Para ver donde quedaron las tablas:
`SELECT table_schema, table_name FROM information_schema.tables WHERE table_name IN ('usuarios','tickets','flyway_schema_history');`

## 8. Límites conocidos
- Las claves usan hash BCrypt, pero los cinco usuarios iniciales comparten `CLAVE_INICIAL`: cámbiela en Render.
- Cualquier usuario con sesión puede ver una foto si conoce su id (no se valida contra el ticket).
- Al eliminar un usuario, sus tickets conservan su id (no hay clave foránea entre los dos servicios).
- No hay refresco de token: la sesión dura 8 horas (`JWT_HORAS`) y luego hay que volver a ingresar.
- La app consulta el servidor cada 30 segundos para mostrar cambios de otros dispositivos.

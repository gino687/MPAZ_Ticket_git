# MPAZ Gestión de Tickets

**Integrante:** Gino Martinez

## Funcionalidades

App Android para reportar y dar seguimiento a los problemas de la Escuela Escritora Marcela Paz.

- **Solicitante:** crea tickets con descripción y fotos.
- **Administrador (encargada de TI):** revisa el ticket, define la prioridad, asigna un responsable y lo cierra.
- **Responsable:** atiende el ticket, registra lo que hizo y sube fotos de evidencia.
- Además: comentarios, historial de cambios, filtros y clima de Santiago.

## Cómo funciona

App Android → Servicios Spring Boot (Render) → Base de datos PostgreSQL (Neon)

El backend ya está publicado en internet. Solo necesitas Android Studio.

## Pasos para ejecutar

1. Descargar el proyecto: `git clone https://github.com/gino687/MPAZ_Ticket_git.git`
2. Abrirlo en Android Studio y esperar a que termine Sync Gradle.
3. Presionar el botón verde Run y elegir un emulador o teléfono con Android 7.0 o superior, con internet.
4. Iniciar sesión con el usuario `admin` y la clave `1234`.

La primera conexión puede tardar 1 o 2 minutos (el botón dice "Conectando..."). Es normal: los servicios gratuitos de Render se duermen tras 15 minutos sin uso.

## Usuarios de prueba (clave: 1234)

- `ana` y `luis`: solicitantes
- `admin`: administrador
- `pedro` y `tecnico`: responsables

## Endpoints utilizados

**API externa (clima):** `GET https://api.open-meteo.com/v1/forecast`

**Microservicio de usuarios:** `https://mpaz-usuarios-d3wx.onrender.com`
- `POST /api/auth/login`
- `GET /api/usuarios`

**Microservicio de tickets:** `https://mpaz-tickets.onrender.com`
- `GET /api/tickets` y `POST /api/tickets`
- `PATCH /api/tickets/{id}/prioridad`
- `PATCH /api/tickets/{id}/asignacion`
- `PATCH /api/tickets/{id}/estado`
- `POST /api/tickets/{id}/comentarios`
- `PUT /api/tickets/{id}/avance`
- `POST /api/tickets/{id}/evidencias`
- `POST /api/archivos` y `GET /api/archivos/{id}`

La lista completa está en `backend/README.md`.

## Captura del APK firmado y .jks
- `Nose agregar fotos, pero eso tambien esta hecho`

Pendiente.

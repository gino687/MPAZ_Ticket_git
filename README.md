MPAZ Gestión de Tickets
Integrantes: Gino Martinez
¿Qué hace la aplicación?
App Android para reportar y dar seguimiento a los problemas de la Escuela Escritora Marcela Paz (infraestructura, tecnología y mobiliario).
Solicitante (profesora, secretario): crea tickets con descripción y fotos, y ve solo los suyos.
Administrador (encargada de TI): revisa los tickets, define categoría y prioridad, asigna un responsable y cierra el ticket.
Responsable (auxiliar de mantención, técnico de TI): atiende los tickets asignados, registra las acciones y adjunta fotos de evidencia.
Funcionalidades
App Android  →  (HTTPS, Retrofit)  →  Servicios Spring Boot en Render  →  Base de datos PostgreSQL en Neon
El backend ya está publicado en internet, así que para probar la app no necesitas instalar nada más que Android Studio.
Cómo ejecutar la app
Necesitas: Android Studio (versión reciente), un emulador o teléfono con Android 7.0 o superior, e internet.
Descarga el proyecto:
git clone https://github.com/gino687/MPAZ_Ticket_git.git
(o usa Code > Download ZIP en GitHub y descomprímelo).
Abre la carpeta en Android Studio y espera a que termine Sync Gradle.
Revisa que app/src/main/java/com/fabiancg/mpazticket/red/ApiConfig.kt tenga las URLs de los servicios (ya vienen configuradas, terminan en /):
private const val USUARIOS_RENDER = "https://mpaz-usuarios-d3wx.onrender.com/"
private const val TICKETS_RENDER = "https://mpaz-tickets.onrender.com/"
Pulsa el botón verde Run y elige el emulador o teléfono.
Inicia sesión con una de las cuentas de prueba, que sus Claves son: la definida en CLAVE_INICIAL en Render (por defecto 1234).
Importante: los servicios usan el plan gratuito de Render y se duermen tras 15 minutos sin uso. La primera conexión puede tardar cerca de 1 o 2 minutos (el botón dice "Conectando…"). Es normal. Después responde rápido.
Endpoints utilizados
API externa (clima)
GET https://api.open-meteo.com/v1/forecast (Open-Meteo, gratuita y sin clave): temperatura, lluvia, viento y nubosidad de Santiago.
Microservicios propios (Spring Boot)
Todas las rutas, salvo el login y /salud, exigen el token de sesión (Authorization: Bearer <token>).Probar el backend
Con Git Bash (o cualquier terminal con bash y curl), dentro de la carpeta backend:
USUARIOS_URL=https://mpaz-usuarios-d3wx.onrender.com TICKETS_URL=https://mpaz-tickets.onrender.com CLAVE=1234 bash probar_api.sh
Comprueba el login, los permisos y el flujo completo de un ticket de prueba (que se elimina al final).
Ejecutar las pruebas
./gradlew test                      # pruebas unitarias de la app
./gradlew connectedAndroidTest      # pruebas de interfaz (necesita emulador)
mvn test                            # pruebas del backend (dentro de cada servicio)
Desplegar tu propio backend (opcional)
Solo si quieres usar tu propia base de datos y tus propios servicios:
Crea una base de datos PostgreSQL en Neon.
Crea los servicios en Render con New > Blueprint, usando el archivo render.yaml de este repositorio.
Completa las variables de entorno (DB_HOST, DB_NAME, DB_USER, DB_PASSWORD, JWT_SECRET, CLAVE_INICIAL y USUARIOS_URL).
Escribe las nuevas URLs en ApiConfig.kt.
Estructura del proyecto
MPAZTicket/
├── app/                      App Android (Kotlin y Jetpack Compose)
│   └── src/main/java/com/fabiancg/mpazticket/
│       ├── red/              Conexión con los microservicios (Retrofit)
│       ├── clima/            API externa del clima
│       └── ui/theme/         Colores y tema
├── backend/
│   ├── usuarios-service/     Microservicio de usuarios (Spring Boot)
│   └── tickets-service/      Microservicio de tickets (Spring Boot)
└── render.yaml               Despliegue en Render
Captura del APK firmado y .jks
Pendiente: agregar aquí la captura del APK firmado y del archivo .jks.
<!-- ![APK firmado y .jks](docs/captura_apk_firmado.png) -->

No subas el archivo .jks ni sus contraseñas a GitHub. Guárdalo fuera del repositorio.

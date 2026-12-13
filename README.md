# GestionEventos

API de eventos con Java 25, Spring Boot y Gradle. Usa JWT para autenticar a los usuarios y Spring Security para controlar el acceso a las rutas.

## Arranque

Desde la carpeta con `build.gradle`, en PowerShell 7:

```powershell
.\gradlew.bat test
$env:DEV_ORGANIZADOR_PASSWORD = Read-Host "Contraseña temporal del organizador" -MaskInput
.\gradlew.bat bootRun --args="--spring.profiles.active=dev --server.address=127.0.0.1"
```

En Linux y macOS, usa `bash gradlew`. El perfil `dev` usa H2 en memoria. Si defines `DEV_ORGANIZADOR_PASSWORD`, se crea la cuenta `organizador-local` para probar los permisos.

## Inicio de sesión y permisos

| Petición | Resultado |
| --- | --- |
| `POST /auth/register` | Crea una cuenta `PARTICIPANTE` y devuelve `201`. |
| `POST /auth/login` | Devuelve `200` y un JWT si las credenciales son correctas. |
| `GET /auth/me` | Devuelve los datos del usuario autenticado. |
| `POST /auth/logout` | Revoca el token actual y devuelve `204`. |

El registro y el login son públicos. Ambos reciben un JSON como `{"username":"alumno-demo","password":"clave-de-ejemplo"}`. El login devuelve `{"token":"<token>"}`. Para las rutas protegidas, envía `Authorization: Bearer <token>`.

Cualquier usuario autenticado puede consultar. Solo `ORGANIZADOR` puede crear, editar o borrar eventos y crear organizadores. Si falta un token válido, la API devuelve `401`. Si el usuario está autenticado pero su rol no permite la operación, devuelve `403`.

Las contraseñas se guardan con BCrypt. El JWT dura 15 minutos. El filtro comprueba la firma y la caducidad y usa el `jti` para verificar si el token quedó revocado al cerrar sesión.

## CORS, persistencia y pruebas

- `SeguridadConfig` permite peticiones desde `http://localhost:4200` con las cabeceras `Authorization` y `Content-Type`. En desarrollo puedes cambiar el origen con `APP_CORS_ORIGIN`.
- Flyway crea el esquema de eventos con V1 y añade la tabla de usuarios con V2. Hibernate valida el esquema. Las pruebas comprueban que un evento guardado con V1 se conserva al aplicar V2.
- Para arrancar con el perfil `prod`, configura `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ORIGIN` y `JWT_SECRET`. La URL debe ser la JDBC de PostgreSQL y la clave JWT debe tener al menos 32 bytes aleatorios codificados en Base64.
- MockMvc comprueba que las respuestas `201` y `403` al crear eventos coinciden con el contrato OpenAPI.

## Documentación

- [Contrato OpenAPI](src/main/resources/static/api-docs/gestioneventos-v1.yaml), disponible también en `/api-docs/gestioneventos-v1.yaml`
- [Evidencias de las pruebas](docs/evidencias.md)
- [Colección Postman](docs/seguridad.postman_collection.json)
- [Declaración de uso de IA](docs/declaracion-ia.md)
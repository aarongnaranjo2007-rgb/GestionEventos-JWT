# Evidencias

`gradlew.bat test` con Java 25 terminó con **28 pruebas, 0 fallos y 0 errores**. Las pruebas cubrieron el flujo JWT, el preflight de Angular y la actualización de Flyway de V1 a V2 sin perder un evento existente.

## Prueba HTTP en local

| Cuenta | Petición | Estado |
| --- | --- | --- |
| Pública | `POST /auth/register` | 201 |
| Participante | `POST /auth/login` y `GET /auth/me` | 200 en ambas |
| Participante | `POST /api/v1/eventos` | 403 |
| Organizador | `POST /auth/login` | 200 |
| Organizador | `POST /api/v1/organizadores` | 201 |
| Organizador | `POST /api/v1/eventos` | 201 |
| Organizador | `GET /api/v1/eventos/id/17` | 200 |
| Organizador | `PUT /api/v1/eventos/17` | 200 |
| Organizador | `DELETE /api/v1/eventos/17` | 204 |
| Organizador | `GET /api/v1/eventos/id/17` tras borrarlo | 404 |
| Participante | `POST /auth/logout` | 204 |
| Participante | `GET /auth/me` con el token revocado | 401 |

Para repetirlo, importa la [colección Postman](seguridad.postman_collection.json) y configura `passwordOrganizador` en el entorno local con la contraseña usada al arrancar.

## Perfil de producción

Se arrancó la API con el perfil `prod` contra una base temporal vacía de PostgreSQL 16. Flyway aplicó las dos migraciones y dejó el esquema en la versión V2. Con Hibernate configurado en `validate`, la API arrancó y respondió `201` al registro, `200` al login y `200` a `/auth/me` con el token del login.

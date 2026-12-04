# Plan de pruebas de la API — entrega 2

Sistema de gestión de pre-sustentaciones · Responsable de Calidad: Jilmar Cedeño · Issue #31

Este plan dice **qué se prueba, cómo y qué resultado lo aprueba**. Los resultados reales (código obtenido y
latencia) se llenan al correr las pruebas contra el sistema levantado con `docker compose up --build`, y van a la
sección 25 del documento.

## Alcance

La prueba de concepto de la entrega 2 levanta:

| Componente | Puerto dentro de la red | Se publica afuera |
|---|---|---|
| Nginx (API Gateway) | 8080 | sí, `localhost:8080` |
| `auth-service` (Usuarios) | 8001 | no |
| `resource-service` (Solicitudes y documentos) | 8002 | no |
| `notification-service` (Notificaciones) | 8003 | no |
| PostgreSQL de cada servicio (3 bases) | 5432 | no |
| RabbitMQ | 5672 | no |

Todas las llamadas de las pruebas pasan por el gateway (`http://localhost:8080/api/...`). La única excepción
es la medición con y sin gateway (caso P-14).

## Herramientas

- Postman 12 (colección `pruebas/postman/pfc-e2.postman_collection.json`, con la variable `{{token}}`).
- `curl` en PowerShell, para repetir un caso a mano.
- `docker compose ps` y `docker compose logs`, para ver el estado de los contenedores y los logs de Nginx.

## Casos de prueba

Cada respuesta tiene que venir con el formato `{status, data, message, timestamp}`.

### Flujo 1 — registro e inicio de sesión (guía, Anexo, flujo 1)

| Caso | Solicitud | Resultado esperado |
|---|---|---|
| P-01 | `POST /api/auth/register` con usuario nuevo | 201; `data` trae el id y el rol, nunca la contraseña |
| P-02 | `POST /api/auth/register` con el mismo correo | 409; `message` dice que el usuario ya existe |
| P-03 | `POST /api/auth/login` con datos correctos | 200; `data.token` es un JWT con `exp` = hora de emisión + 3600 s |
| P-04 | `POST /api/auth/login` con contraseña incorrecta | 401; no se entrega token |
| P-05 | `GET /api/auth/validate` con el token de P-03 | 200; `data` trae el id y el rol del usuario |

### Flujo 2 — solicitudes con y sin token (guía, Anexo, flujo 2)

| Caso | Solicitud | Resultado esperado |
|---|---|---|
| P-06 | `GET /api/resources` **sin** `Authorization` | 401; el gateway corta la solicitud y `resource-service` no la recibe (no aparece en su log) |
| P-07 | `GET /api/resources` con un token vencido o alterado | 401 |
| P-08 | `GET /api/resources` con token válido | 200; lista (puede estar vacía) |
| P-09 | `POST /api/resources` con una solicitud válida | 201; `data.id` nuevo, estado `REGISTRADA` |
| P-10 | `PUT /api/resources/{id}` cambiando el título | 200; el cambio se ve en un `GET` posterior |
| P-11 | `DELETE /api/resources/{id}` | 200 o 204; el `GET` posterior responde 404 |

### Flujo 3 — la creación genera un aviso (guía, Anexo, flujo 3)

| Caso | Solicitud | Resultado esperado |
|---|---|---|
| P-12 | `POST /api/resources` y luego `GET /api/notifications` | El aviso de la solicitud creada aparece en menos de 5 s (llega por el evento `EstadoCambiado` de RabbitMQ) |

### Gateway y resiliencia

| Caso | Qué se hace | Resultado esperado |
|---|---|---|
| P-13 | 120 solicitudes a `GET /api/resources` en menos de un minuto desde la misma IP | Las que pasan del límite responden 429 (con `rate=100r/m` y `burst=100 nodelay`, unas 19 de las 120 si se mandan seguidas); cada solicitud queda en el log de Nginx con fecha y hora, método, ruta, IP y código |
| P-14 | La misma carga de `GET /api/resources` con gateway y directo al servicio (puerto publicado solo para esta prueba) | Latencia mediana y p95 de las dos formas, con **5 corridas de 200 solicitudes** cada una; se informa la diferencia en ms |
| P-15 | `docker compose stop resource-service` y luego `GET /api/resources` | El gateway responde 502 o 503 en menos de 5 s (no se queda colgado); `auth` y `notifications` siguen respondiendo |
| P-16 | `docker compose stop notification-service`, crear una solicitud y volver a levantarlo | La creación responde 201 igual; al volver, el aviso aparece (el evento esperó en la cola) |
| P-17 | Reiniciar el contenedor de la BD de `resource-service` | `resource-service` vuelve a responder 200 sin reiniciarlo a mano; los datos siguen ahí (volumen) |
| P-22 | `docker compose stop auth-service` y luego `GET /api/resources` con un token que no ha vencido | El gateway responde 503 en menos de 5 s. Al volver el servicio hay que iniciar sesión otra vez |

### Contrato y contenedores

| Caso | Qué se hace | Resultado esperado |
|---|---|---|
| P-18 | Validar `api/openapi.yaml` y los YAML de `docs/api/` en Swagger Editor | 0 errores |
| P-19 | Comparar cada ruta del yaml con lo que responde el gateway | Mismas rutas, métodos y códigos |
| P-20 | `docker compose ps` después de `docker compose up --build` | Todos los contenedores en `healthy` (o `running` los que no tienen healthcheck) |
| P-21 | Buscar secretos en el repositorio (`git grep` de contraseñas y claves) | Solo aparecen en `.env.example` con valores de ejemplo; `.env` no está en el repositorio |

## Evidencias que toma Jilmar

Las capturas tienen que mostrar el usuario, la máquina y la fecha y hora del sistema (barra de tareas o `whoami`,
`hostname` y `Get-Date` en la misma ventana). No se editan.

| Evidencia | Caso | Archivo en el repositorio |
|---|---|---|
| Compose con todo `healthy` | P-20 | `evidencias/capturas/e2-01-compose-healthy.png` |
| Validación del yaml | P-18 | `evidencias/capturas/e2-02-openapi-validado.png` |
| Llamada con token (200) | P-08 | `evidencias/capturas/e2-03-con-token.png` |
| Llamada sin token (401) | P-06 | `evidencias/capturas/e2-04-sin-token.png` |
| Flujos 1, 2 y 3 en Postman | P-01 a P-12 | `evidencias/capturas/e2-05-flujo1.png`, `e2-06-flujo2.png`, `e2-07-flujo3.png` |

## Cómo se informan los resultados

- Una fila por caso en la tabla de la sección 25: endpoint, método, código esperado, código obtenido y latencia en
  ms.
- La latencia es la mediana de varias corridas, no una sola llamada. Se anota cuántas corridas fueron.
- Si un caso falla, se deja como falló, con la causa, y se abre un issue.

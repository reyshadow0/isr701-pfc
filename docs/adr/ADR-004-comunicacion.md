# ADR-004: Comunicación sincrónica y asincrónica entre servicios

- **Estado:** Aceptado
- **Fecha:** 3 de diciembre de 2026
- **Autores:** Dariem Benites (Arquitecto)
- **Relacionado con:** ADR-002 (gRPC para las consultas directas), ADR-003 (descomposición)

## Contexto

Cuando se registra una solicitud o el coordinador cambia su estado, el estudiante tiene que recibir un aviso (HU-11).
El cambio ocurre en Solicitudes y documentos (`resource-service`) y el aviso lo guarda Notificaciones
(`notification-service`). Cada uno tiene su base (ADR-003), así que no hay una transacción que cubra a los dos.

Lo que pesa en la decisión:

- **El aviso puede tardar.** Los avisos son PA/EL en la entrega 1: unos segundos de retraso no afectan a nadie.
- **El cambio de estado no puede depender del aviso** (RNF-02). Si Notificaciones está caído, el coordinador tiene que
  poder aprobar u observar la solicitud igual.
- **El aviso no se puede perder.** Un estudiante que no se entera de una observación pierde días de trámite.
- **La guía de práctica pide `POST /notifications`** y el enunciado pide eventos con productor, consumidor y esquema.
- **La carga es poca:** de 10 a 12 estudiantes por periodo (RNF-01).

## Opciones consideradas

1. **Llamada REST directa.** `resource-service` llama a `POST /notifications` al cambiar el estado.
   - A favor: no hace falta un broker y se prueba con Postman.
   - En contra:
     - si Notificaciones está caído, o falla el cambio de estado o se pierde el aviso;
     - el coordinador espera a los dos servicios;
     - cada consumidor nuevo (Cronograma también usa el estado) obliga a cambiar `resource-service`.
2. **RabbitMQ, publicando justo después de guardar.**
   - A favor: el coordinador no espera y los consumidores no se conocen entre sí.
   - En contra: son dos escrituras separadas. Si el servicio se cae entre guardar en la base y publicar, o si RabbitMQ
     no responde, el estado cambia y el evento no sale nunca.
3. **RabbitMQ con tabla *outbox*.** El evento se guarda en la base en la misma transacción que el cambio, y un proceso
   aparte lo publica.
   - A favor: si el cambio se guardó, el evento también, aunque RabbitMQ esté caído.
   - En contra: una tabla y un proceso más. Un evento puede salir dos veces.
4. **Apache Kafka en lugar de RabbitMQ.**
   - A favor: guarda el historial de eventos y permite volver a leerlos.
   - En contra: es más pesado de levantar y configurar, y con esta carga no aprovecharíamos lo que ofrece. El C4 nivel 2
     de la entrega 1 ya tenía RabbitMQ.

## Decisión

Opción 3: **RabbitMQ con tabla *outbox*** para los avisos y los cambios de estado.

- **Intercambio:** `presus.eventos`, de tipo *topic*. Lo declaran los dos servicios, el que publica y el que consume, así no importa cuál arranca primero.
- **Colas:** cada consumidor declara la suya. La de Notificaciones es `notificaciones.estado-cambiado`, durable, con la
  clave `solicitud.estado-cambiado`.
- **Publicación:** `resource-service` revisa la tabla *outbox* cada segundo. Marca un evento como enviado solo cuando
  RabbitMQ confirma que lo recibió y que había una cola para él.
- **Duplicados:** cada evento lleva un `eventoId`. Notificaciones lo guarda con una restricción de unicidad y descarta el
  que ya procesó.
- **Errores al consumir:** tres intentos. Si los tres fallan, el mensaje pasa a `notificaciones.estado-cambiado.fallidos`.
- **Contrato:** el esquema del evento está en `docs/api/eventos/estado-cambiado.schema.json` y lleva número de versión.

**Lo que sigue siendo síncrono:**

- del navegador al gateway y del gateway a los servicios, REST;
- Evaluación y actas le pregunta a Solicitudes por gRPC (ADR-002), porque la respuesta decide si se abre la rúbrica;
- `POST /notifications` se mantiene para los avisos que el coordinador escribe a mano. Los avisos de estado no pasan por
  ahí.

## Consecuencias

- **Lo que ganamos:**
  - el coordinador cambia el estado aunque Notificaciones o RabbitMQ estén caídos;
  - para agregar otro consumidor basta con crear su cola, sin tocar `resource-service`.
- **Lo que cuesta:** RabbitMQ es un contenedor más que levantar y vigilar, y el aviso llega con un retraso de un segundo
  o más.
- **Lo que hay que vigilar:**
  - la cantidad de filas sin enviar en la tabla *outbox*: si crece, RabbitMQ no está recibiendo;
  - la cola de fallidos: nadie la procesa sola, alguien tiene que revisarla y devolver los mensajes;
  - el esquema: se pueden agregar campos opcionales, pero quitar o renombrar uno exige subir la versión y avisar a los
    consumidores.
- **Si hay varias réplicas de `resource-service`** (E3), dos pueden leer la misma fila y publicar el evento dos veces. El
  aviso no se repite, porque Notificaciones descarta el duplicado.

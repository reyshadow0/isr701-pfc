# ADR-003: Descomposición en microservicios

- **Estado:** Aceptado
- **Fecha:** 1 de diciembre de 2026 (actualizado el 2 de diciembre: HU-07 y caída de Usuarios)
- **Autores:** Dariem Benites (Arquitecto)
- **Relacionado con:** ADR-001 (estilo de arquitectura), ADR-004 (comunicación), issue #29

## Contexto

En el ADR-001 elegimos microservicios por dominio. Para la entrega 2 hace falta decir con qué criterio se cortó cada
servicio, qué datos son de cada uno y cómo un servicio usa los datos de otro sin leer su base.

Lo que pesa en la decisión:

- **Cada parte del proceso la mueve un actor distinto.** El estudiante registra la solicitud y sube los PDF; el
  director registra el porcentaje de URKUND; el coordinador arma el cronograma; el tribunal califica; los avisos los
  recibe todo el mundo. Cuando cambia una regla, cambia para uno de ellos, no para todos.
- **Los datos piden consistencia distinta** (sección de CAP y PACELC de la E1): notas, acta, porcentaje de URKUND y
  asignación de sala y tribunal tienen que ser exactos (PC/EC); el estado visible, los reportes y los avisos pueden
  tardar unos segundos (PA/EL).
- **Las partes no pueden caer juntas** (RNF-02): si fallan los avisos o el cronograma, el tribunal tiene que seguir
  calificando.
- **La prueba de concepto de E2** sigue la guía de práctica experimental: tres servicios, `auth-service`,
  `resource-service` y `notification-service`, cada uno con su base.
- **La carga es poca** (RNF-01 y RNF-05): 10 a 12 estudiantes por periodo y unas decenas de usuarios a la vez. Más
  servicios no hacen falta por rendimiento.

## Opciones consideradas

1. **Una base compartida con un esquema por servicio.**
   - A favor: consultas con `JOIN` entre solicitudes, notas y cronograma, y una sola base que vigilar.
   - En contra:
     - un cambio en una tabla puede romper a otro servicio;
     - si la base cae, cae todo;
     - no se puede tener una política de consistencia distinta por dato;
     - la guía y el enunciado piden una base por servicio.
2. **Tres servicios grandes:** Usuarios, Trámite (solicitudes, cronograma y evaluación juntos) y Notificaciones.
   - A favor: menos piezas y casi sin llamadas entre servicios.
   - En contra:
     - una falla en el cronograma bloquea la calificación (va contra RNF-02);
     - las notas comparten proceso con datos que pueden tardar;
     - el coordinador y el tribunal cambian cosas distintas en el mismo código.
3. **Servicios más finos:** separar Documentos de Solicitudes, Actas de Evaluación y crear un servicio de Reportes.
   - A favor: cada servicio sería todavía más pequeño.
   - En contra:
     - la entrega de un PDF y el cambio de estado de la solicitud tienen que confirmarse juntos (riesgo R01), y
       separarlos obliga a coordinar dos servicios en cada entrega;
     - el acta tiene que salir de las notas confirmadas (riesgo R02), y separarlas trae el mismo problema;
     - son más piezas para una carga muy baja.
4. **Cinco servicios por área de negocio** (los del C4 nivel 2), cada uno con su base.

## Decisión

Opción 4. Cinco servicios, cada uno dueño de un área del proceso y de sus datos:

| Servicio | Área de negocio | Actor principal | Datos que le pertenecen | Historias de usuario |
|---|---|---|---|---|
| Usuarios (`auth-service`) | Identidad y roles | Todos | Cuentas, roles, contraseñas cifradas | Todas (RNF-06) |
| Solicitudes y documentos (`resource-service`) | Trámite de la solicitud | Estudiante, director | Solicitud, estado, PDF (en MinIO), porcentaje de URKUND | HU-01, HU-02, HU-03, HU-04, HU-05, HU-10, HU-12; apoyo en HU-07 (descarga del PDF) |
| Cronograma | Programación de la predefensa | Coordinador | Fecha, sala y tribunal | HU-06 |
| Evaluación y actas | Calificación | Tribunal, coordinador | Notas por criterio, nota final, acta y firmas | HU-07, HU-08, HU-09 |
| Notificaciones (`notification-service`) | Avisos | Todos | Avisos y su estado de envío | HU-11 |

- **La prueba de concepto de E2 implementa tres:** Usuarios como `auth-service`, Solicitudes y documentos como
  `resource-service` (la solicitud de pre-sustentación es el recurso principal) y Notificaciones como
  `notification-service`. Cronograma y Evaluación y actas siguen en el diseño y se implementan después.
- **Una base PostgreSQL por servicio.** Ningún servicio se conecta a la base de otro; cada base tiene su propio
  usuario y contraseña.
- **Cómo se usan los datos de otro servicio:**
  1. *Lo que va en el token.* El JWT que emite Usuarios lleva el id y el rol. Solicitudes no consulta a Usuarios en
     cada solicitud: lee el rol del token.
  2. *Consulta al dueño cuando el dato tiene que ser exacto.* Evaluación le pregunta a Solicitudes el porcentaje de
     URKUND por gRPC antes de abrir la rúbrica (ADR-002). No guarda copia.
  3. *Copia local por eventos cuando se acepta un retraso.* Solicitudes publica `EstadoCambiado` y Notificaciones
     guarda lo que necesita para el aviso (id de la solicitud, estado nuevo y destinatario). El detalle está en el
     ADR-004.

## Consecuencias

- No hay `JOIN` entre servicios. El reporte del periodo (HU-12) sale de Solicitudes, con la fecha de cada
  predefensa que recibe por `FechaAsignada`. Puede ir unos segundos atrasado (PA/EL).
- Hay más bases que levantar y respaldar: cinco en el diseño y tres en la prueba de concepto.
- Si se cae Usuarios, nadie puede iniciar sesión. El gateway también le pregunta por cada token
  (`auth_request` a `GET /auth/validate`), así que tampoco pasan las peticiones con un token que todavía no vence.
  Es un punto único de falla de la prueba de concepto; cómo se mitiga va en la sección de resiliencia.
- HU-07 (el tribunal consulta sus expedientes) queda en Evaluación y actas, que sabe qué tribunal califica cada
  expediente porque consume `FechaAsignada` (`GET /expedientes-asignados` en el C4 nivel 3). La descarga del PDF la
  atiende Solicitudes y documentos, dueño de los archivos.
- Si se cae Solicitudes, Evaluación no abre la rúbrica, y el tribunal califica en papel y registra después (ADR-001).
- Si se cae Notificaciones, los eventos esperan en la cola y ningún otro servicio se detiene.

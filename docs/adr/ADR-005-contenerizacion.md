# ADR-005: Contenerización y tecnología de la prueba de concepto

- **Estado:** Aceptado
- **Fecha:** 4 de diciembre de 2026
- **Autores:** Mario Castro (Líder de Desarrollo)
- **Relacionado con:** ADR-002 (gRPC), ADR-003 (una base por servicio), ADR-006 (API Gateway), issue #30

## Contexto

La entrega 2 pide una prueba de concepto que se levante con `docker compose up`: el gateway, los servicios con su base y
el broker de mensajes.

Lo que pesa en la decisión:

- **El diseño y el código no coincidían.** El C4 nivel 2 de la entrega 1 dice Spring Boot, y el esqueleto estaba en Python.
- **Somos cuatro, con máquinas distintas.** Cada uno tiene que poder levantar el sistema sin instalar Java, PostgreSQL y
  RabbitMQ.
- **Un servicio no debe poder abrir la base de otro** (ADR-003).
- **Ninguna contraseña puede quedar en el repositorio.**
- **La carga es poca** (RNF-01 y RNF-05): una máquina alcanza.

## Opciones consideradas

1. **Seguir en Python**, con el esqueleto de la entrega 1.
   - A favor: ya teníamos una parte hecha.
   - En contra: el esqueleto no tenía base, ni inicio de sesión, ni API REST, así que había que escribir casi todo igual. Y
     habría que cambiar el diseño de los cinco servicios.
2. **Spring Boot, instalando cada pieza a mano.**
   - A favor: no hace falta Docker.
   - En contra: son ocho piezas con su versión y su configuración. Lo que funciona en una máquina puede fallar en otra.
3. **Spring Boot con Docker Compose.**
   - A favor: un comando levanta todo, con las mismas versiones para los cuatro.
   - En contra: hace falta Docker Desktop, y la primera compilación tarda varios minutos.
4. **Spring Boot con Kubernetes.**
   - A favor: reparte los contenedores en varias máquinas y reemplaza los que fallan.
   - En contra: más archivos y más conceptos para una sola máquina. No resuelve un problema que tengamos hoy.

## Decisión

Opción 3. En detalle:

- **Spring Boot 3 con Java 21 y Maven** para los tres servicios.
- **Un Dockerfile por servicio, en dos etapas:** una compila y la otra lleva solo el JRE y el `.jar`, con un usuario sin
  privilegios.
- **Una red por base de datos.** Solo entra el servicio dueño.
- **Solo el gateway publica un puerto** (8080).
- **Contraseñas en `.env`**, fuera del repositorio. `.env.example` tiene los nombres con valores de ejemplo.
- **Healthcheck en cada contenedor** y arranque por orden: bases y RabbitMQ, `auth-service`, los otros dos servicios y el
  gateway.

## Consecuencias

- **Lo que ganamos:** cualquiera clona el repositorio, copia `.env.example` como `.env` y levanta el sistema.
- **Lo que cuesta:** hace falta Docker, y la primera vez descarga imágenes y dependencias.
- **Lo que no resuelve:** todo corre en una máquina. Si se apaga, se cae el sistema completo. Compose tampoco mueve los
  contenedores a otra.
- **Para más carga:** `docker compose up -d --scale resource-service=3` levanta tres réplicas detrás del gateway.
- **El esqueleto de gRPC en Python** (`src/solicitudes`, `src/evaluacion`) queda como antecedente. Se reemplaza cuando se
  implemente Evaluación y actas. El contrato `solicitudes.proto` sigue sirviendo, porque no depende del lenguaje.

# Sistema de gestión de documentos de pre-sustentaciones de trabajos de titulación

Proyecto Fin de Curso (PFC) de Aplicaciones Distribuidas (ISR-701) · Universidad Técnica Estatal de Quevedo ·
Séptimo nivel, paralelo B · SPA 2026–2027 · Docente: Gleiston Cicerón Guerrero Ulloa, PhD

Este repositorio se usa en las cuatro entregas del PFC: E1 (definición, requisitos y arquitectura base),
E2 (microservicios, API y contenedores), E3 (base de datos distribuida y procesamiento) y E4 (sistema final
y defensa).

## Integrantes y roles (equipo BCCP)

| Integrante | Rol | GitHub |
|---|---|---|
| Benites Pérez Dariem Alberto | Arquitecto | [@DALBEZ-ROG](https://github.com/DALBEZ-ROG) |
| Castro Coello Mario Sebastián | Líder de Desarrollo | [@reyshadow0](https://github.com/reyshadow0) |
| Cedeño Intriago Jilmar Jesús | Responsable de Calidad | [@jcedenoi4](https://github.com/jcedenoi4) |
| Pozo Castillo Steven Fernando | Responsable de Documentación | [@Redsito1215](https://github.com/Redsito1215) |

## Estructura del repositorio

| Ruta | Contenido |
|---|---|
| `docker-compose.yml`, `.env.example` | Levantan el sistema completo (entrega 2) |
| `gateway/nginx.conf` | API Gateway: rutas, token, límite de solicitudes |
| `src/auth-service/` | Usuarios: registro, inicio de sesión y tokens |
| `src/resource-service/` | Solicitudes de pre-sustentación |
| `src/notification-service/` | Avisos |
| `api/openapi.yaml` | Contrato de la API, como la ve el cliente |
| `docs/api/` | Contrato de cada servicio y esquema de los eventos |
| `pruebas/` | Plan de pruebas, colección de Postman y mediciones |
| `docs/main.tex` | Archivo principal del documento |
| `docs/secciones/` | Una sección del documento por archivo |
| `docs/referencias.bib` | Referencias (BibLaTeX, estilo IEEE) |
| `docs/diagramas/` | Diagramas editables y sus exportaciones |
| `docs/adr/` | Registros de decisiones de arquitectura (ADR) |
| `docs/main.pdf` | Documento compilado |
| `evidencias/` | Levantamiento de información, fotografías de las sesiones y capturas |
| `BITACORA.md` | Bitácora de las sesiones de trabajo del equipo |
| `src/proto/`, `src/solicitudes/`, `src/evaluacion/` | Esqueleto gRPC de la entrega 1, en Python |

## Cómo levantar el sistema

Son ocho contenedores: el API Gateway (Nginx), tres servicios en Spring Boot, una base PostgreSQL para cada uno y RabbitMQ.

### Requisitos

- Docker Desktop abierto (o Docker Engine con Compose). No hace falta instalar Java ni Maven.
- Git.
- El puerto 8080 libre.
- Internet la primera vez, para descargar las imágenes.

### 1. Clonar y levantar

En PowerShell:

```powershell
git clone https://github.com/reyshadow0/isr701-pfc.git
cd isr701-pfc
copy .env.example .env
docker compose up --build -d
```

En Linux o macOS, usa `cp` en lugar de `copy`. La primera vez tarda varios minutos. El archivo `.env` tiene las contraseñas:
puedes dejar las de ejemplo para probar en tu máquina, pero no lo subas al repositorio.

### 2. Comprobar que está listo

```powershell
docker compose ps
```

Los ocho contenedores tienen que salir como `healthy`.

### 3. Probar un endpoint con token

Sin token, el gateway responde 401. Con token, 200:

```powershell
$api = "http://localhost:8080/api"
$cuenta = @{ nombre = "Ana Torres"; correo = "ana@ejemplo.com"; contrasena = "clave-de-prueba" } | ConvertTo-Json
Invoke-RestMethod "$api/auth/register" -Method Post -ContentType "application/json" -Body $cuenta
$token = (Invoke-RestMethod "$api/auth/login" -Method Post -ContentType "application/json" -Body $cuenta).data.token
Invoke-RestMethod "$api/resources" -Headers @{ Authorization = "Bearer $token" }
```

Para probar todos los endpoints, importa `pruebas/postman/pfc-e2.postman_collection.json` en Postman y ejecuta la colección.

### 4. Detener

```powershell
docker compose down
```

Los datos quedan guardados. Para borrarlos también: `docker compose down -v`.

### Si algo falla

| Qué pasa | Qué hacer |
|---|---|
| `port is already allocated` | Otro programa usa el puerto 8080. Ciérralo y vuelve a levantar |
| `falta en el .env` | Copia `.env.example` como `.env` |
| Un contenedor queda `unhealthy` | Revisa su registro: `docker compose logs auth-service` (o el que falle) |
| Cambiaste las contraseñas y la base no acepta la conexión | La base guarda la primera contraseña. Bórrala con `docker compose down -v` y vuelve a levantar |

## Esqueleto de la entrega 1 (gRPC en Python)

El esqueleto de E1 tiene dos servicios que se hablan por gRPC, como decide el ADR-002.
Evaluación y actas le pregunta a Solicitudes y documentos por una solicitud, y Solicitudes responde con
datos fijos. No forma parte de `docker compose`: queda como antecedente hasta que se implemente Evaluación y actas.

### Requisitos

- Python 3.13 (se probó con 3.13.15). Revisa tu versión con `py --version` en Windows o
  `python3 --version` en Linux y macOS.
- Git, para clonar el repositorio.
- El puerto 50051 libre en tu máquina.

No hace falta generar el código de gRPC: los archivos `src/proto/solicitudes_pb2.py` y
`src/proto/solicitudes_pb2_grpc.py` ya vienen en el repositorio.

### 1. Clonar e instalar (una sola vez)

En PowerShell (Windows):

```powershell
git clone https://github.com/reyshadow0/isr701-pfc.git
cd isr701-pfc
py -3.13 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

Si PowerShell no deja ejecutar `Activate.ps1`, corre primero
`Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` (solo afecta a esa ventana) y vuelve a
activar el entorno.

En Linux o macOS cambian dos líneas:

```bash
python3.13 -m venv .venv
source .venv/bin/activate
```

### 2. Arrancar Solicitudes (terminal 1)

Todos los comandos se ejecutan desde la raíz del repositorio, con el entorno activado.

```powershell
python -m src.solicitudes.servidor
```

Si funcionó, se ve esto y la terminal se queda esperando:

```text
[Solicitudes] Servidor gRPC escuchando en 127.0.0.1:50051
[Solicitudes] Ctrl+C para detenerlo
```

### 3. Arrancar Evaluación (terminal 2)

Abre otra terminal, entra a la carpeta del repositorio, activa el entorno (`.\.venv\Scripts\Activate.ps1`) y
ejecuta:

```powershell
python -m src.evaluacion.servicio
```

Evaluación hace la consulta, muestra la respuesta y termina:

```text
[Evaluación] Consultando la solicitud SOL-2026-001 en 127.0.0.1:50051
[Evaluación] Respuesta de Solicitudes:
  Solicitud:          SOL-2026-001
  Estado:             ENVIADA
  Informe cargado:    sí
  Reporte de URKUND:  sí
  Coincidencia:       4.5 %
```

Al mismo tiempo, en la terminal 1 aparece la consulta recibida, con la hora:

```text
[Solicitudes 20:35:40] Consulta recibida: SOL-2026-001
```

Para consultar otra solicitud: `python -m src.evaluacion.servicio --solicitud SOL-2026-002`.

### 4. Qué pasa si Solicitudes está apagado

Detén Solicitudes con Ctrl+C y vuelve a ejecutar Evaluación. Como no hay un dato confirmado, Evaluación no
sigue y termina con código 1:

```text
[Evaluación] Solicitudes no respondió: UNAVAILABLE
```

### Si cambias el contrato

Después de editar `src/proto/solicitudes.proto`, vuelve a generar el código desde la raíz del repositorio y
sube los archivos generados junto con el `.proto`:

```powershell
python -m grpc_tools.protoc -I . --python_out=. --grpc_python_out=. src/proto/solicitudes.proto
```

[Video de la entrega 1](https://youtu.be/9z9n4sfSKrc)

## Compilación del documento

- **Compilador:** `pdflatex`
- **Bibliografía:** `biber` (paquete `biblatex` con estilo `ieee`)
- **Archivo principal:** `docs/main.tex`
- **Distribución usada:** MiKTeX 26.5 en Windows

Orden de comandos, ejecutados dentro de la carpeta `docs/`:

```bash
cd docs
pdflatex main.tex
biber main
pdflatex main.tex
pdflatex main.tex
```

El resultado es `docs/main.pdf`.

### Documento de GA-TL-04

El taller individual GA-TL-04 (contrato OpenAPI de Cronograma) tiene su propio documento,
`docs/GA-TL-04.tex`. Se compila igual, dentro de `docs/`:

```bash
pdflatex GA-TL-04.tex
biber GA-TL-04
pdflatex GA-TL-04.tex
pdflatex GA-TL-04.tex
```

Usa también los paquetes `xltabular`, `caption` y `titlesec`. El contrato está en `docs/api/openapi.yaml`, y la
colección de Postman con su entorno, en `docs/api/cronograma.postman_*.json`.

### Dependencias

Paquetes de LaTeX: `fontenc`, `inputenc`, `babel` (idioma `spanish`), `lmodern`, `microtype`,
`geometry`, `graphicx`, `booktabs`, `tabularx`, `longtable`, `xltabular`, `float`, `xcolor`, `listings`, `csquotes`,
`biblatex` con `biblatex-ieee`, y `hyperref`. Además se necesita el programa `biber`.
MiKTeX instala automáticamente los paquetes que falten; en TeX Live vienen incluidos en el
esquema completo (`scheme-full`).

# ADR-006: Nginx como API Gateway

- **Estado:** Aceptado
- **Fecha:** 4 de diciembre de 2026
- **Autores:** Dariem Benites (Arquitecto)
- **Reemplaza:** Spring Cloud Gateway, del C4 nivel 2 de la entrega 1
- **Relacionado con:** ADR-001 (una sola entrada), ADR-003 (caída de Usuarios)

## Contexto

En la entrega 1 el gateway era Spring Cloud Gateway. Verificaba el JWT con la clave pública y limitaba las solicitudes con
contadores en Redis. La guía de práctica de esta entrega pide Nginx en el puerto 8080, con 100 solicitudes por minuto por IP
y un registro de cada petición.

Lo que pesa en la decisión:

- **El gateway no tiene reglas del negocio.** Solo encamina, limita, revisa el token y registra.
- **La carga es poca** (RNF-05: 30 usuarios a la vez).
- **Cada pieza extra hay que levantarla y vigilarla.** El sistema ya tiene ocho contenedores.

## Opciones consideradas

1. **Spring Cloud Gateway**, como en la entrega 1.
   - A favor: verifica el JWT por sí mismo, sin llamar a otro servicio.
   - En contra: es otro servicio en Java que hay que programar, y su límite de solicitudes necesita Redis.
2. **Nginx.**
   - A favor: un archivo de configuración y un contenedor liviano. El límite va en memoria.
   - En contra: la versión libre no verifica JWT. Hay que preguntarle a `auth-service` (`auth_request`).
3. **Sin gateway.** El cliente llama a cada servicio.
   - A favor: una pieza menos y no hay punto único de entrada.
   - En contra: el cliente conoce tres direcciones, y cada servicio publica un puerto y pone su propio límite.

## Decisión

Opción 2. Nginx hace, en este orden:

1. cuenta la petición y responde 429 si la IP pasó del límite;
2. pregunta por el token a `GET /auth/validate` y responde 401 si no vale;
3. reenvía la petición al servicio.

Los servicios vuelven a revisar el token por su cuenta, porque no confían solo en el gateway.

## Consecuencias

- **Lo que ganamos:** Redis deja de hacer falta y la configuración se lee en un archivo.
- **Lo que cuesta:** una llamada más por cada petición con token. La sección 25 del documento muestra cuánto tarda.
- **Lo que hay que vigilar:** si `auth-service` cae, no pasa ninguna petición con token. Se puede reducir con dos réplicas y
  guardando la respuesta unos segundos.
- **El límite es por IP.** Varios estudiantes detrás de la misma red lo comparten.

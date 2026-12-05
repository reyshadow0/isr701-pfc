# Bitácora del equipo BCCP

## Miércoles 18 de noviembre de 2026

Este día trabajamos cada uno desde su casa y nos coordinamos por WhatsApp y GitHub. Estuvimos Dariem Benites, Jilmar Cedeño, Mario Castro y yo, Steven Pozo.

Lo primero fue ponernos de acuerdo en qué íbamos a construir: un sistema para gestionar los documentos de las pre-sustentaciones de los trabajos de titulación de la UTEQ. Luego repartimos los roles. Dariem se encargará de la arquitectura, Mario del desarrollo, Jilmar de la calidad y yo de la documentación.

Después pusimos orden en el repositorio y el tablero del proyecto. Cada uno trabajará en su propia rama y los cambios llegarán a `main` solo mediante pull requests. Además, protegimos la rama principal para que nadie pueda subir algo directo por error. También revisamos las fechas: la entrega E1 vence en el SGA el domingo 22 de noviembre a las 23:59, así que decidimos seguir adelante sin esperar las actividades formativas FORM-TL-02 y FORM-IC-01.

Dejamos lista la entrevista con la Ing. Nancy Rodríguez, programada para el jueves 19 a las 15:00, y quedamos en llevar impresos el acta y el consentimiento. Además, cada uno identificó un riesgo a partir de su caso de FORM-AC-01, y Jilmar reunió los cinco en la sección correspondiente.

Mientras trabajábamos nos dimos cuenta de que Dariem y Mario podían terminar editando el mismo archivo de los ADR, y eso nos iba a dar conflictos. Para evitarlo, dividieron el contenido en dos archivos. Jilmar, por su parte, dejó por ahora los enlaces de las fuentes de riesgos mientras se añadían las claves bibliográficas. Antes de hacer el merge también corregimos algunos títulos, el nombre de un autor en la bibliografía y el apellido de Dariem en R03.

## Jueves 19 de noviembre de 2026

Hoy hicimos la entrevista con la Ing. Nancy Rodríguez para entender mejor cómo funciona el proceso de pre-sustentación y obtener la información que necesitamos para definir los requisitos del sistema. Estuvimos los cuatro: Dariem, Jilmar, Mario y yo.

Tuvimos un descuido: durante la conversación nadie tomó notas y tampoco llenamos el acta en el momento. Para arreglarlo, cada uno puso en común lo que recordaba y armamos un resumen, que Mario revisará primero. Después se lo enviaremos a la ingeniera para que corrija cualquier dato, complete su cargo y el lugar de la entrevista, y confirme el contenido con su firma y su autorización de publicación.

### Viernes 20 de noviembre de 2026

A las 21:12 nos reunimos por Zoom. Participamos Dariem Benites, Jilmar Cedeño, Mario Castro y yo, Steven Pozo.

En esta sesión trabajamos en Miro, donde dibujamos un bosquejo de nuestro sistema distribuido. Fue solo un primer borrador para ordenar las ideas, así que todavía no es el diagrama definitivo y lo iremos afinando en las próximas sesiones.

También tomamos una foto en la que se ve el bosquejo, para dejar constancia de cómo quedó en esta primera versión.

### Sábado 21 de noviembre de 2026

Hoy no tuvimos reunión del equipo porque fue feriado, así que cada uno siguió trabajando por su cuenta en sus tareas.

Por mi parte, corregí el formato de la HU-01 y dejé claro que la Ing. Nancy Rodríguez confirmó el resumen de la entrevista en persona. Con esos cambios se fusionó el PR #42. También avancé con el resumen ejecutivo para la entrega final.

### Domingo 22 de noviembre de 2026

A las 11:00 nos reunimos por Zoom los cuatro integrantes: Dariem Benites, Jilmar Cedeño, Mario Castro y yo, Steven Pozo. En esta reunión grabamos el video final del proyecto y logramos terminarlo.

### Viernes 4 de diciembre de 2026

A las 21:00 nos reunimos para ver qué nos faltaba de la entrega E2 y revisar si habíamos hecho los commits diarios que pide la actividad.

### Sábado 5 de diciembre de 2026

Nos reunimos por Zoom Dariem, Jilmar, Mario y yo. En la reunión compartimos en pantalla el bosquejo de las rutas del API Gateway y vimos cómo se conectan los servicios de usuarios, solicitudes y notificaciones.

# PRISMA-ERGO Construcción — resumen de la versión simplificada

## Resultado

Se ha creado una copia de trabajo independiente en `prisma-ergo-construction/`, sin modificar el repositorio original.

La aplicación queda orientada exclusivamente a construcción y conserva el flujo técnico esencial:

1. Colectivos por oficio o fase.
2. Tareas y condiciones de exposición.
3. Encuesta participativa por QR.
4. Evaluación REBA, OWAS, NIOSH, RULA o EPR.
5. Plan de mejora y seguimiento.
6. Informes con sello de integridad.

## Simplificaciones

- Eliminadas la landing comercial, el simulador de negocio y el CRM.
- Eliminados ROSA, PVD y antropometría de escritorio.
- Sustituidos los documentos Office antiguos por manuales Markdown.
- Eliminada la base de datos versionada.
- Interfaz reconstruida con siete vistas y aviso permanente de alcance.

## Corrección ICPE y migración

- Cada evaluación técnica se guarda contra una tarea registrada y contra el colectivo correcto.
- Cada tarea declara sus exposiciones específicas.
- La CBT de una evaluación sólo influye en las exposiciones de su tarea; ya no se propaga por el método a factores no relacionados.
- La interfaz permite seleccionar y editar las exposiciones al crear o actualizar tareas.
- Migración automática al esquema 2 para bases anteriores, con backfill seguro por nombre y colectivo.
- Pruebas de migración, validación de exposiciones, actualización de tareas y aislamiento entre tareas.

## Protección técnica

- Login administrativo con token HMAC caducante.
- Licencia activa obligatoria para la API administrativa.
- Secretos obligatorios sin valores de respaldo.
- Reset de demo deshabilitado por defecto.
- Validación de encuestas y parámetros técnicos.
- Límite de tamaño de petición y rate limiting.
- Cabeceras de seguridad y CSP compatible con el motor.
- Claves de licencia enmascaradas.
- Sello de informes con referencia de licencia no secreta.
- Pruebas automáticas de backend y algoritmos.
- Despliegue con Docker, contenedor no root, healthcheck y workflow de CI.

## Aviso de no sustitución

El aviso está visible en:

- Pantalla de acceso.
- Panel técnico.
- Encuesta pública.
- Informes.
- Manual, condiciones, privacidad y documento de alcance.

Indica que la app no sustituye formación en prevención, evaluación de riesgos, vigilancia de la salud, supervisión técnica, EPI, permisos de trabajo ni obligaciones legales, y que no es un diagnóstico médico.

## Acceso a la demostración

- Contraseña local de demostración: `construccion-demo-2026`.
- Debe cambiarse antes de cualquier uso real.
- Los datos incluyen tres colectivos: estructuras y hormigonado, albañilería y revestimientos, instalaciones y montaje.

## Verificación

`bash tests/run.sh` ejecuta:

- Compilación sintáctica de Python y JavaScript.
- 12 pruebas de backend, autenticación, validación, persistencia, migración, sellado, integridad de puntuaciones y aislamiento ICPE.
- Pruebas de los errores algorítmicos corregidos.

Verificación adicional en el servidor local: esquema 2 migrado, 9 tareas de demostración con exposiciones, 5 evaluaciones vinculadas y correspondencia CBT–exposición validada mediante la API.

## Revisión pendiente recomendada

Los textos legales son una base operativa. Antes de distribuir o comercializar, revisar `docs/REVISION_LEGAL.md` y completar identidad del titular, contacto, ley aplicable, contratos de tratamiento de datos y procedimientos de conservación.

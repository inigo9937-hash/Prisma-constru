# Registro de cambios

## 2.2.1 — ICPE ligado a tareas

- Evaluaciones técnicas vinculadas obligatoriamente a una tarea registrada del mismo colectivo.
- Exposiciones específicas por tarea y edición desde la interfaz.
- CBT aplicada sólo a las exposiciones de la tarea evaluada.
- Migración automática de bases anteriores con backfill seguro y preservación de datos.
- Validación de exposiciones y nueva API `PUT /api/tasks/:id`.
- Vinculación manual de evaluaciones heredadas mediante `PUT /api/technical-evals/:id`.
- Ampliación de pruebas a migración, validación y aislamiento entre tareas.

## 2.2.0 — Edición Construcción

- Producto orientado exclusivamente a construcción.
- Interfaz simplificada y eliminación de CRM, negocio y módulos de oficina.
- Datos de demostración de estructuras, albañilería e instalaciones.
- Autenticación administrativa y licencia activa obligatoria.
- Validación de encuestas y límites de petición.
- Recálculo autoritario de REBA, OWAS, NIOSH, RULA y EPR en Python.
- Corrección del indicador de actividad REBA y del tratamiento de cero en NIOSH.
- Sellado de informes con referencia de licencia no secreta.
- Documentación legal, privacidad, seguridad y manuales de construcción.
- Pruebas automáticas y despliegue con Docker.

# Guía de implantación segura

## 1. Revisión previa

Antes de usar datos reales:

- Revisa `LICENSE`, `TERMS.md`, `PRIVACY.md`, `NOTICE.md` y `DISCLAIMER.md` con asesoría jurídica y de protección de datos.
- Sustituye los datos de demostración.
- Define responsables, canales de comunicación y períodos de conservación.
- Forma al personal técnico en los límites de la herramienta.

## 2. Infraestructura recomendada

- Servidor Linux actualizado.
- Python 3.11+.
- Proxy inverso con HTTPS.
- Base de datos SQLite en volumen persistente con copias de seguridad.
- Secretos gestionados fuera del repositorio.
- Acceso administrativo restringido por red y autenticación.
- Registros y monitorización de disponibilidad.

No expongas directamente el servidor `http.server` de Python a Internet.

## 3. Variables de entorno

| Variable | Uso |
|---|---|
| `PRISMA_MASTER_SECRET` | Firma de tokens, licencias y sellos. Mínimo 32 caracteres. |
| `PRISMA_ADMIN_PASSWORD` | Contraseña administrativa. Mínimo 12 caracteres. |
| `PRISMA_HOST` | `127.0.0.1` por defecto. Usar `0.0.0.0` sólo detrás de proxy. |
| `PORT` | Puerto HTTP, por defecto `8000`. |
| `PRISMA_ALLOWED_ORIGIN` | Origen CORS explícito si se despliega en un dominio separado. |
| `PRISMA_TRUST_PROXY` | `1` sólo si el proxy controla y sobrescribe `X-Forwarded-For`. |
| `PRISMA_ENABLE_DEMO_RESET` | Mantener en `0` en producción. |

## 4. Copias de seguridad

- Copia la base de datos cuando no haya escrituras o usando un procedimiento consistente.
- Cifra las copias.
- Almacénalas fuera del servidor.
- Prueba la restauración periódicamente.
- No incluyas secretos en el repositorio ni en las copias documentales.

## 5. Actualizaciones

- Ejecuta las pruebas antes de actualizar.
- Revisa el registro de cambios.
- Mantén una copia de la base de datos previa.
- La versión 2.2.1 migra automáticamente bases anteriores al esquema 2. Verifica después del arranque que las tareas heredadas tienen exposiciones asignadas y que las evaluaciones ambiguas se han revisado.
- Reconstruye el motor sólo desde `src_private/algorithms.master.js`.
- No distribuyas `src_private/`, `.env`, `data/` ni archivos de backup.

## 6. Checklist de salida a producción

- [ ] Secretos propios y rotación definida.
- [ ] HTTPS activo.
- [ ] Proxy inverso configurado.
- [ ] Contraseña administrativa cambiada.
- [ ] Datos de demostración retirados.
- [ ] Copias de seguridad probadas.
- [ ] Textos legales revisados.
- [ ] Responsable de protección de datos identificado.
- [ ] Formación técnica impartida.
- [ ] Avisos de no sustitución visibles.
- [ ] Pruebas automáticas en verde.
- [ ] Procedimiento de incidentes documentado.

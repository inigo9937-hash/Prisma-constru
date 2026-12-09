# Política de seguridad

## Secretos obligatorios

El servidor no arranca sin:

- `PRISMA_MASTER_SECRET`: al menos 32 caracteres, usado para tokens, licencias y sellos.
- `PRISMA_ADMIN_PASSWORD`: al menos 12 caracteres, usado para el acceso administrativo.

No deben versionarse ni compartirse. Deben rotarse si se sospecha exposición.

## Controles incluidos

- Token administrativo HMAC con caducidad de 8 horas.
- API administrativa protegida y requisito de licencia activa.
- Validación de encuestas, exposiciones y parámetros técnicos.
- Relación validada entre evaluación, tarea y colectivo en el servidor.
- Recálculo autoritario de las evaluaciones en el servidor.
- Migración versionada que preserva datos y evita backfills ambiguos.
- Límite de 1 MB por petición.
- Rate limiting por ruta con limpieza acotada.
- Cabeceras CSP, `nosniff`, `Referrer-Policy`, `Permissions-Policy` y protección de framing.
- Reset de demostración deshabilitado por defecto.
- Claves de licencia enmascaradas en la interfaz.
- Sello de informes basado en una referencia de licencia no secreta.

## Responsabilidades de despliegue

- Usar HTTPS y un proxy inverso.
- No exponer directamente el servidor de desarrollo de Python.
- Configurar `PRISMA_HOST=127.0.0.1` salvo necesidad justificada.
- Activar `PRISMA_TRUST_PROXY=1` sólo detrás de un proxy controlado.
- Mantener copias de seguridad cifradas y probar su restauración.
- Revisar registros, dependencias y permisos del sistema.
- Sustituir los datos de demostración antes de un uso real.

## Comunicación de incidentes

La entidad titular debe publicar un canal de contacto antes de distribuir el producto. Cualquier incidente debe documentarse, contenerse, corregirse y notificarse cuando proceda.

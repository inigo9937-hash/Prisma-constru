# PRISMA-ERGO Construcción

Versión simplificada y orientada exclusivamente al sector de la construcción. Conserva el núcleo de ergonomía participativa de PRISMA-ERGO y añade autenticación, validación de datos, licencias y avisos de alcance.

> **Aviso de uso:** esta aplicación es una herramienta de apoyo a la prevención de riesgos laborales. **No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, los permisos de trabajo ni las obligaciones legales aplicables.** No es un diagnóstico médico ni certifica el cumplimiento normativo.

## Qué incluye

- Colectivos homogéneos por oficio, fase o tarea.
- Registro de tareas, duración, posturas, rotación y exposiciones específicas.
- Encuesta participativa anónima mediante enlace o QR.
- Evaluación técnica con **REBA, OWAS, NIOSH, RULA y EPR**.
- Analítica ICPE por colectivo, región y exposición, con carga técnica limitada a las exposiciones de la tarea evaluada.
- Plan de mejora con responsable, fecha, estado y reevaluación.
- Informes imprimibles/PDF y exportación JSON con sello de integridad.
- Sesión administrativa, licencia activa, rate limiting y validación de entradas.
- Recálculo autoritario de REBA, OWAS, NIOSH, RULA y EPR en el servidor.
- Documentación de uso, metodología, privacidad, condiciones y seguridad.

## Qué se ha retirado

- Landing comercial, simulador de negocio y CRM.
- Evaluaciones específicas de oficina: ROSA, PVD y antropometría de escritorio.
- Documentos Office antiguos y generadores con rutas absolutas.
- Base de datos SQLite versionada.

## Requisitos

- Python 3.11 o superior.
- Node.js 18 o superior **solo** para reconstruir `public/algorithms.js` después de editar `src_private/algorithms.master.js`.
- Navegador moderno. No se necesitan paquetes de terceros para ejecutar el backend.

## Puesta en marcha local

1. Copia `.env.example` a `.env` y genera secretos propios:

   ```bash
   cp .env.example .env
   python3 -c "import secrets; print('PRISMA_MASTER_SECRET=' + secrets.token_urlsafe(48))"
   python3 -c "import secrets; print('PRISMA_ADMIN_PASSWORD=' + secrets.token_urlsafe(24))"
   ```

2. Exporta las variables del `.env` en tu shell o usa tu gestor de servicios preferido.

3. Arranca el servidor:

   ```bash
   python3 server.py
   ```

4. Abre `http://127.0.0.1:8000`.

La primera ejecución crea `data/prisma_ergo.db` con datos de demostración de estructura, albañilería e instalaciones.

## Reconstruir el motor de algoritmos

```bash
node scripts/obfuscate_algorithms.js
```

El empaquetador no usa `eval` ni `new Function`, por lo que funciona con la CSP estricta del servidor.

## Pruebas

```bash
bash tests/run.sh
```

Las 12 pruebas de backend cubren configuración, token de sesión, datos de construcción, validación de encuestas y exposiciones, persistencia, recálculo autoritario, migración de bases anteriores, actualización de tareas y aislamiento de la carga técnica entre tareas. También se comprueban los errores algorítmicos reproducidos durante la revisión.

## Actualización desde versiones anteriores

Antes de actualizar, haz una copia de seguridad de `data/prisma_ergo.db`. Al arrancar la versión 2.2.1, la migración automática añade las relaciones tarea–exposición y tarea–evaluación sin borrar datos.

- Las tareas heredadas quedan sin exposiciones asignadas; revísalas en **Colectivos y tareas**.
- Las evaluaciones antiguas se vinculan por nombre de tarea y colectivo sólo cuando la coincidencia es única.
- Si un nombre de tarea es ambiguo, la evaluación permanece sin vínculo para revisión manual y no altera el ICPE hasta que se revise.
- Las evaluaciones nuevas deben seleccionar una tarea registrada del mismo colectivo.

## Estructura

```text
server.py                         Backend HTTP, SQLite, analítica y API
security_shield.py                Secretos, tokens, licencias, sellado y rate limiting
ergonomics.py                     Motor autoritario de evaluación en Python
qr_svg.py                         Generación local de QR SVG
public/                           PWA e interfaz de construcción
src_private/algorithms.master.js  Fuente del motor de evaluación
scripts/obfuscate_algorithms.js   Empaquetador del motor público
docs/                             Manuales, metodología y guía de implantación
tests/                            Pruebas automáticas
```

## Ejecución con Docker

```bash
cp .env.example .env
# Completa PRISMA_MASTER_SECRET y PRISMA_ADMIN_PASSWORD con valores propios
docker compose up --build
```

La aplicación queda publicada en `127.0.0.1:8000` y los datos se guardan en un volumen persistente. El contenedor no ejecuta como root y tiene habilitado un healthcheck.

## Despliegue

Consulta `docs/GUIA_IMPLANTACION.md`. En producción deben usarse HTTPS, proxy inverso, secretos externos, copias de seguridad y una revisión legal de los textos de `LICENSE`, `TERMS.md`, `PRIVACY.md` y `NOTICE.md`.

La app no debe exponerse directamente a Internet con el servidor de desarrollo de Python. El valor por defecto de `PRISMA_HOST` es `127.0.0.1` para reducir la exposición accidental.

# PRISMA-ERGO Construcción (Android)

Aplicación Android nativa en Kotlin y Jetpack Compose para ergonomía participativa y evaluación postural en obras de construcción (v2.2.1).

> **Aviso de uso:** esta aplicación es una herramienta de apoyo a la prevención de riesgos laborales. **No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, los permisos de trabajo ni las obligaciones legales aplicables.** No es un diagnóstico médico ni certifica el cumplimiento normativo.

## Funcionalidades incluidas

- **Panel de obra:** indicadores ejecutivos globales (colectivos, plantilla, participación, ICPE medio y semáforo) y guía metodológica en 3 pasos.
- **Colectivos y tareas:** creación de grupos homogéneos de exposición, registro de tareas con duración, frecuencia, postura, rotación y asignación de factores de exposición (`E1`–`E10`).
- **Encuestas QR participativas:** generación nativa de códigos QR (ISO/IEC 18004), modo de encuesta anónima para trabajadores (9 regiones anatómicas y 10 factores de exposición) y analítica PPS/IDEC/ICPE con escudo de anonimato configurable.
- **Evaluación técnica:** motores normativos **REBA, OWAS, NIOSH, RULA y EPR** con asistente de selección de método, vinculación a tareas e historial persistente.
- **Plan de mejora y causas raíz:** gestión de medidas con jerarquía STOP, cálculo de reducción ΔRR%, seguimiento post-implantación y análisis 6M / 5 Porqués.
- **Informes y exportación:** vista previa de informe ergonómico de obra con sello de integridad HMAC-SHA256, generación de PDF nativo y exportación en formato JSON.
- **Administración y seguridad:** edición de datos del estudio, gestión de licencias firmadas, registro de eventos de seguridad y configuración de contraseña técnica.

## Stack técnico

- **Lenguaje y UI:** Kotlin + Jetpack Compose + Material Design 3 adaptativo (`NavigationBar` / `NavigationRail`).
- **Persistencia local:** Room (SQLite) con KSP + DataStore Preferences.
- **Compilación:** Gradle Kotlin DSL (Android SDK 36, minSdk 26).

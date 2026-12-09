# Manual de uso — PRISMA-ERGO Construcción

## 1. Antes de empezar

Esta aplicación es una herramienta de apoyo. No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, los permisos de trabajo ni las obligaciones legales de la obra.

Prepara previamente:

- Colectivos homogéneos por oficio, fase o exposición.
- Tareas concretas, duración aproximada y condiciones de trabajo.
- Persona responsable de prevención y canal para comunicar molestias.
- Criterio profesional para validar los resultados.

## 2. Acceso

1. Abre la aplicación.
2. Introduce la contraseña administrativa.
3. Selecciona el colectivo activo en la cabecera.

La sesión caduca a las 8 horas. Si se pierde la licencia activa, las funciones administrativas se bloquean.

## 3. Colectivos y tareas

En **Colectivos y tareas**:

1. Crea un colectivo con nombre, código, oficio, plantilla, turno y descripción.
2. Añade tareas con duración diaria, frecuencia, postura principal y rotación.
3. Marca las exposiciones específicas de cada tarea. Puedes corregirlas después con **Editar exposiciones**.
4. Comprueba que la duración total es coherente con la jornada real.

Ejemplos para construcción:

- Estructuras: hormigonado, encofrado, desencofrado, ferralla.
- Albañilería: muros, tabiques, solado, alicatado, transporte de sacos.
- Instalaciones: montaje de conductos, cableado, atornillado, trabajo en altura.

## 4. Encuesta QR

En **Encuestas QR**:

1. Selecciona el colectivo.
2. Descarga o comparte el QR/enlace.
3. Explica a los participantes que la encuesta es voluntaria y que no deben incluir datos identificativos.
4. Recoge respuestas durante un periodo representativo.
5. Revisa participación, regiones con mayor puntuación y comentarios.

No utilices los comentarios libres para identificar a trabajadores. Si aparece información identificativa, elimínala según el procedimiento de la entidad.

## 5. Evaluación técnica

En **Evaluación técnica**:

1. Selecciona REBA, OWAS, NIOSH, RULA o EPR.
2. Selecciona una tarea registrada del colectivo.
3. Introduce los valores observados.
4. Pulsa **Calcular resultado**.
5. Revisa el resultado y guárdalo.

La carga técnica sólo se aplicará a las exposiciones marcadas en esa tarea. Si una tarea heredada aparece sin exposiciones, asígnalas antes de interpretar la priorización por factor. Si una evaluación antigua aparece como **Sin tarea vinculada**, selecciona la tarea correcta en el historial y pulsa **Vincular**.

Selección orientativa:

| Situación | Método |
|---|---|
| Postura de cuerpo entero, cambios bruscos o trabajo dinámico | REBA |
| Muestreo de posturas durante un ciclo o turno | OWAS |
| Manipulación manual de cargas | NIOSH |
| Miembro superior, cuello o tareas repetitivas | RULA |
| Cribado rápido de carga postural estática | EPR |

Un resultado no sustituye la observación ni el criterio técnico.

## 6. Plan de mejora

En **Plan de mejora**:

1. Crea una medida concreta.
2. Asigna responsable y fecha.
3. Prioriza eliminación o sustitución del riesgo antes de medidas organizativas o EPI.
4. Actualiza el estado.
5. Registra el ICPE posterior y la validación de los trabajadores.
6. Comprueba que no aparecen nuevos riesgos.

## 7. Informes

En **Informes**:

- Revisa los datos antes de emitir.
- Pulsa **Imprimir / PDF** para guardar como PDF.
- Usa **Exportar JSON** para conservar el conjunto de datos y el sello.

El informe debe conservar el aviso de alcance. El sello acredita integridad criptográfica de los datos incluidos, no la calidad de la evaluación ni el cumplimiento normativo.

## 8. Administración

En **Administración** puedes:

- Actualizar los datos del estudio.
- Consultar la licencia activa.
- Emitir o revocar licencias.
- Revisar eventos de seguridad.

Las claves se muestran enmascaradas. No compartas capturas con claves completas.

## 9. Errores frecuentes

- **“No autenticado”**: vuelve a iniciar sesión.
- **“No hay licencia activa”**: revisa vigencia y estado en Administración.
- **“Código de encuesta no válido”**: utiliza el enlace o token del colectivo correcto.
- **“Texto del QR supera 134 bytes”**: usa un enlace más corto.
- **Datos de demostración**: elimina la base de datos local y vuelve a arrancar para regenerarla, o crea un estudio real.

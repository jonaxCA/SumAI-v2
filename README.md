<p align="center">
  <img src="docs/img/logo.png" width="112" alt="Logo de SumAI: una letra sigma con un destello">
</p>

<h1 align="center">SumAI</h1>

<p align="center">
  Escanea tus apuntes, resúmelos, estúdialos y hazles preguntas.<br>
  App de Android con Kotlin, Jetpack Compose y Google Gemini.
</p>

<p align="center">
  <a href="https://github.com/jonaxCA/SumAI-v2/actions/workflows/android.yml"><img src="https://github.com/jonaxCA/SumAI-v2/actions/workflows/android.yml/badge.svg" alt="Android CI"></a>
</p>

<p align="center">
  <img src="docs/img/demo.gif" width="300" alt="Se escribe una pregunta, la app responde con dos citas y, al tocar una, abre el apunte con la frase resaltada">
</p>

<p align="center">
  <sub>Una pregunta con respuesta citada. Los apuntes son de ejemplo; el tecleo y la espera están acelerados.</sub>
</p>

SumAI es para estudiantes. Escribes o **escaneas** tus apuntes, impresos o a mano; generas un resumen con
IA; **estudias** con tarjetas de repaso espaciado y quizzes creados a partir de cada apunte, y les
**haces preguntas**: la respuesta cita la frase original.

Todo vive en el teléfono. El texto solo sale a Gemini cuando pides un resumen, tarjetas, un quiz o una
respuesta, y las imágenes solo cuando hace falta leer letra a mano. La primera pregunta envía el texto de
todos tus apuntes, y la app te pide permiso antes.

## Capturas

<table>
<tr>
<td align="center"><img src="docs/img/lista.png" width="200" alt="Lista de apuntes con el repaso de hoy, tema claro"></td>
<td align="center"><img src="docs/img/escaneo.png" width="200" alt="Apunte escaneado a mano, con su texto y la foto de la hoja"></td>
<td align="center"><img src="docs/img/quiz.png" width="200" alt="Pregunta de opción múltiple contestada, con su explicación"></td>
<td align="center"><img src="docs/img/cita.png" width="200" alt="Apunte abierto en la frase que cita la respuesta"></td>
</tr>
<tr>
<td align="center">Lista y repaso de hoy</td>
<td align="center">Hoja escaneada a mano</td>
<td align="center">Quiz con explicación</td>
<td align="center">Cita resaltada en el apunte</td>
</tr>
<tr>
<td align="center"><img src="docs/img/lista-oscuro.png" width="200" alt="Lista de apuntes, tema oscuro"></td>
<td align="center"><img src="docs/img/estudiar-oscuro.png" width="200" alt="Resumen con IA y sección Estudiar, tema oscuro"></td>
<td align="center"><img src="docs/img/repaso-oscuro.png" width="200" alt="Tarjeta de repaso volteada con los cuatro botones de SM-2, tema oscuro"></td>
<td align="center"><img src="docs/img/pregunta-oscuro.png" width="200" alt="Respuesta con dos citas de los apuntes, tema oscuro"></td>
</tr>
<tr>
<td align="center">Tema oscuro</td>
<td align="center">Resumen y estudio</td>
<td align="center">Repaso espaciado (SM-2)</td>
<td align="center">Respuesta con citas</td>
</tr>
</table>

## Lo más interesante por dentro

- **Citas que se comprueban.** Gemini debe copiar la frase en la que se apoya, y la app verifica que esa
  frase exista en el apunte. Las citas inventadas se descartan.
- **Búsqueda híbrida en el teléfono.** Combina significado (embeddings) y palabras exactas (BM25) con
  Reciprocal Rank Fusion, sin una base vectorial externa.
- **OCR que cuida la privacidad.** En modo automático, ML Kit lee en el teléfono y solo las páginas que no
  entiende pasan a Gemini.
- **Datos que no se pierden.** Cinco versiones de la base con migraciones probadas, y escaneos que siguen en
  segundo plano aunque cierres la app.

En violeta, lo que hace Gemini; todo lo demás pasa en el teléfono.

**Cómo entra un apunte**

```mermaid
flowchart TB
    hoja["Hoja escaneada"] --> mlkit["ML Kit lee el texto"]
    mlkit -- "no se lee bien" --> vision["Gemini lee la letra a mano"]
    mlkit -- "se lee bien" --> nota[("Apuntes")]
    vision --> nota
    escrito["Apunte escrito"] --> nota
    nota --> genera["Gemini crea resumen, tarjetas y quiz"]
    classDef gemini fill:#6B4EE6,stroke:#6B4EE6,color:#FFFFFF
    class vision,genera gemini
```

**Cómo se responde una pregunta**

```mermaid
flowchart TB
    pregunta["Pregunta"] --> vectores["Gemini calcula los vectores"]
    apuntes[("Apuntes")] --> vectores
    vectores --> busqueda["Búsqueda híbrida: coseno + BM25"]
    busqueda -- "6 mejores fragmentos" --> responde["Gemini responde y copia frases"]
    responde --> verifica["Comprueba cada frase en el apunte"]
    verifica --> respuesta["Respuesta con citas"]
    classDef gemini fill:#6B4EE6,stroke:#6B4EE6,color:#FFFFFF
    class vectores,responde gemini
```

## Funciones

- Crear, editar, buscar y eliminar apuntes. La búsqueda no distingue acentos ni mayúsculas y
  resalta las coincidencias en el título y en el fragmento del contenido donde aparecen.
- **Escanear apuntes (OCR):** una o varias páginas por escaneo con el escáner de documentos de ML Kit
  (recorte, perspectiva e importación desde la galería). Cada escaneo crea una nota y se puede
  encolar varios: el texto se reconoce en segundo plano con WorkManager, aunque cierres la app.
- **OCR híbrido**, elegido al escanear:

  | Modo | Motor | ¿Sale la imagen del teléfono? |
  |---|---|---|
  | Automático (por omisión) | ML Kit; Gemini solo en las páginas que ML Kit no lee bien | Solo esas páginas |
  | Impreso | ML Kit Text Recognition (en el teléfono, vía Google Play services) | No |
  | A mano | Gemini 2.5 Flash multimodal | Sí |

  En automático, una página pasa a Gemini si ML Kit reconoce menos de 15 letras o dígitos o si su
  confianza media es menor a 0.6 (`OcrDecision`). Si Gemini no responde, se conserva el texto de ML
  Kit y la nota lo avisa.
- Las páginas escaneadas se guardan con la nota: el detalle muestra las miniaturas, con qué motor se
  leyó cada una, y la imagen en grande (con zoom) para comparar y corregir. También permite volver a
  leer el escaneo con otro modo.
- Resumen con **Gemini 2.5 Flash** en tres largos: corto (2 viñetas), medio (3 viñetas) o largo
  (un párrafo).
- El resumen se guarda con la nota: no se vuelve a pedir al abrirla y la lista marca las notas que
  ya tienen uno. Si editas el contenido, el resumen viejo se descarta.
- **Flashcards con repaso espaciado (SM-2):** Gemini propone tarjetas (pregunta/respuesta) a partir del
  apunte con **salida JSON estructurada** (`responseSchema`); se pueden editar, borrar, agregar a mano o
  pedir más sin repetir. Al repasar, la tarjeta se voltea y cuatro botones (Otra vez, Difícil, Bien,
  Fácil) muestran el intervalo que daría cada uno. La lista avisa cuántas tarjetas tocan hoy en todos
  los apuntes («Repaso de hoy»).
- **Quiz de opción múltiple:** 5 preguntas nuevas cada vez, con 4 opciones, retroalimentación inmediata
  y explicación. Se guarda el puntaje para ver el progreso por apunte.
- **Preguntas sobre tus apuntes (RAG con citas comprobadas):** la búsqueda corre en el teléfono y
  combina significado (embeddings) y palabras (BM25). Gemini responde solo con los fragmentos
  encontrados y tiene que copiar la frase en la que se apoya; la app comprueba que esa frase exista en el
  apunte y descarta las citas que no. Al tocar una cita se abre el apunte con la frase resaltada. Si la
  respuesta no está en tus apuntes, lo dice.
- Ajustes de tamaño de letra para leer (con vista previa) y de longitud del resumen.
- **Tema claro y oscuro** con paleta propia: Ajustes ofrece Sistema, Claro u Oscuro, y el cambio se
  aplica al momento con una transición de colores.
- Interfaz en Jetpack Compose con animaciones discretas: transiciones entre pantallas, tarjetas que
  entran y se reordenan, botones flotantes que se compactan al desplazar, estados del resumen
  (vacío, generando, listo) y onboarding con paginador.

## Stack

| Capa | Tecnología |
|---|---|
| Lenguaje | Kotlin |
| UI | Jetpack Compose 1.11 + Material 3, Navigation Compose, tema claro/oscuro propio |
| Arquitectura | MVVM: `NoteViewModel` → `NoteRepository` → DAOs; `StudyViewModel` para tarjetas y quiz; `AskViewModel` para preguntas |
| Persistencia | Room 2.7 (SQLite) con esquema exportado y migraciones probadas |
| Red | Retrofit 3 + Gson → API REST de Gemini (texto, imágenes y salida JSON con esquema) |
| Búsqueda semántica | `gemini-embedding-2` (768 dimensiones) guardado en Room; coseno + BM25 combinados con Reciprocal Rank Fusion |
| OCR | ML Kit Document Scanner 16.0 + Text Recognition 19.0 (latino), ambos vía Google Play services: el modelo no va en el APK |
| Segundo plano | WorkManager 2.12 con reintentos y espera creciente |
| Pruebas | JUnit 4 + Robolectric (Room en la JVM, sin emulador) |
| CI | GitHub Actions: compila, corre pruebas y lint en cada PR y push a `master` |

```
app/src/main/java/com/stan/sumai/
├── data/        NoteEntity, NotePageEntity, DAOs, AppDatabase (migraciones), NoteRepository,
│                ScanStorage y AppSettings (preferencias: tema, letra, longitud del resumen)
├── network/     GeminiApiService, RetrofitClient, SummaryPrompt (arma el prompt)
├── ocr/         OcrDecision (reglas del modo automático), MlKitRecognizer, GeminiRecognizer,
│                OcrProcessor (lee las páginas de una nota) y OcrWorker (WorkManager)
├── study/       Sm2 (repaso espaciado), StudyContent (prompts, esquemas JSON y validación),
│                StudyGenerator (pide tarjetas y quiz a Gemini)
├── ask/         Chunker (divide apuntes), NoteIndexer (índice), HybridSearch, AskContent (prompt y
│                validación), QuoteLocator (comprueba citas) y AskEngine (une todo)
├── viewmodel/   NoteViewModel (notas, resumen y escaneos), StudyViewModel (tarjetas, repaso y quiz)
│                y AskViewModel (preguntas)
└── ui/          MainActivity y SumAINavHost (navegación y transiciones)
    ├── theme/       Paleta clara/oscura, tipografía y formas
    ├── components/  Ilustración de marca, etiquetas, diálogo del modo de OCR, carga de imágenes
    ├── onboarding/  notes/ (lista, tarjeta, búsqueda con resaltado)  search/
    ├── detail/      editor/  settings/
    ├── ask/         Preguntas, respuestas y fuentes citadas
    └── study/       Sección Estudiar, tarjetas, repaso (tarjeta que se voltea) y quiz
app/schemas/     Esquema JSON de cada versión de la base (va en git)
```

Flujo de un escaneo: `NotesListScreen` abre el escáner → `NoteViewModel.startScan` copia las
imágenes a `files/scans/<id>/` y crea la nota en estado `PENDING` → `OcrWorker` ejecuta
`OcrProcessor`, que guarda el texto por página y al final arma el contenido → el detalle observa la
nota en Room y se actualiza solo.

Flujo de una pregunta: `NoteIndexer` calcula los vectores de las notas nuevas o editadas (compara un
hash del texto) → `HybridSearch` elige en el teléfono los 6 fragmentos más cercanos → Gemini responde en
JSON con esquema, con una cita literal por afirmación → `AskContent.parse` descarta las citas que no
aparecen en el fragmento. La primera pregunta envía a Gemini el texto de todos los apuntes, por eso la
pantalla pide permiso antes.

## Cómo correrla

Requisitos: Android Studio reciente (AGP 9.1, Gradle 9.3) y JDK 21.

1. Clona el repositorio y ábrelo en Android Studio.
2. Consigue una API key de Gemini en [Google AI Studio](https://aistudio.google.com/apikey).
3. Agrégala a `local.properties`, en la raíz del proyecto. Ese archivo está en `.gitignore`:

   ```properties
   GEMINI_API_KEY=tu_key_aquí
   ```

   También se puede pasar como variable de entorno `GEMINI_API_KEY`. Sin key, la app compila y
   funciona igual: avisa al pedir un resumen o hacer una pregunta, el escaneo automático usa solo ML Kit y el modo «a
   mano» no está disponible.
4. Ejecuta la configuración `app` en un emulador o un teléfono (Android 7.0, API 24, o superior).
   El escáner y el OCR necesitan Google Play services: en el emulador, usa una imagen con Play
   Store. Play services descarga el modelo de OCR al instalar la app; si el primer escaneo llega
   antes, la nota espera y se reintenta sola.

> **Sobre la key:** queda dentro del APK compilado, así que sirve para desarrollo y demos, no para
> publicar la app. Para producción, la llamada a Gemini debería pasar por un backend propio (por
> ejemplo, una Cloud Function con Firebase App Check). Está en el roadmap.

## Pruebas

```bash
./gradlew testDebugUnitTest   # pruebas unitarias (incluye Room con Robolectric)
./gradlew lintDebug           # lint de Android
```

| Prueba | Qué cubre |
|---|---|
| `SummaryPromptTest` | El prompt para cada longitud y que el contenido del apunte llegue intacto. |
| `GeminiRequestTest` | El JSON de texto e imágenes (`inlineData`) que se manda a Gemini y la limpieza de su respuesta. |
| `NoteDaoTest` | Insertar, actualizar, guardar el resumen y borrar notas. |
| `NoteRepositoryTest` | Crear un escaneo con sus páginas, borrarlo con sus imágenes y no dejar notas a medias si falla la copia. |
| `OcrDecisionTest` | Cuándo el modo automático pasa a Gemini y cómo se une el texto de varias páginas. |
| `OcrProcessorTest` | Qué motor usa cada modo, qué pasa si Gemini falla o no hay key, y que un reintento no repita páginas. |
| `MigrationTest` | Bases de las versiones 1, 2, 3 y 4 suben a la actual sin perder notas ni páginas. Room valida el esquema contra `app/schemas/`. |
| `Sm2Test` | Intervalos 1 → 6 → ×facilidad, ajuste y mínimo de la facilidad, "Otra vez", fechas, etiquetas y corte de "hoy". |
| `StudyContentTest` | Validación del JSON de Gemini: tarjetas vacías o repetidas, preguntas mal formadas, mezcla de opciones sin perder la correcta y petición con esquema. |
| `StudyDaoTest` | Tarjetas pendientes por fecha, repaso con SM-2 y borrado en cascada con la nota. |
| `ChunkerTest` | División de apuntes: párrafos, cortes por oración, texto sin espacios y que no se pierda nada. |
| `HybridSearchTest` | Búsqueda por significado y por palabras, BM25 y formato de los vectores en la base. |
| `AskContentTest` | Citas comprobadas contra el apunte, citas inventadas descartadas y JSON ilegible. |
| `AskEngineTest` | Pregunta de principio a fin con Gemini simulado: indexado incremental, reintento a la mitad y notas borradas. |
| `GeminiEmbeddingsTest` | El JSON de la petición de embeddings por lote y la lectura de los vectores. |
| `TextMatchTest` | Búsqueda sin acentos, rangos de coincidencia, fragmento y resaltado. |
| `NoteValidationTest` | Reglas del editor: mínimos, qué se conserva al editar y cuándo hay cambios sin guardar. |
| `AppSettingsTest` | Modo de tema (Sistema/Claro/Oscuro) y factor del tamaño de letra. |

## Base de datos y migraciones

| Versión | Cambio |
|---|---|
| 1 | Notas con título, contenido y fecha. |
| 2 | Columna `summary` para guardar el último resumen. |
| 3 | Escaneo: `ocrStatus` y `ocrError` en notas y tabla `note_pages` (imagen, texto y motor por página, borrado en cascada). |
| 4 | Estudio: tablas `flashcards` (frente, reverso y estado SM-2) y `quiz_results` (puntaje por apunte), ambas en cascada. |
| 5 | Preguntas: tabla `note_chunks` (posición, vector y hash de cada fragmento), en cascada. |

Para cambiar el esquema: sube `version` en `AppDatabase`, agrega la `Migration` a `ALL_MIGRATIONS`,
compila para que Room genere el nuevo JSON en `app/schemas/` y agrega el caso a `MigrationTest`. La
app no usa `fallbackToDestructiveMigration`, que borraría los apuntes del usuario.

## Roadmap

- **Ajustar el modo automático** con apuntes reales: los umbrales de `OcrDecision` son un punto de
  partida.
- **Recordatorio diario** opcional cuando haya tarjetas para repasar.
- **Backend propio** para la API key y respuestas en streaming.

## Licencia

[MIT](LICENSE) © 2026 Jonathan Correa

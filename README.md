# SumAI

[![Android CI](https://github.com/jonaxCA/SumAI-v2/actions/workflows/android.yml/badge.svg)](https://github.com/jonaxCA/SumAI-v2/actions/workflows/android.yml)

App de Android para estudiantes: guardas tus apuntes y generas un resumen con IA (Google Gemini) en el
largo que prefieras. Los apuntes viven en el teléfono; el texto solo sale a Gemini cuando pides un
resumen.

## Funciones

- Crear, editar, buscar y eliminar apuntes.
- Resumen con **Gemini 2.5 Flash** en tres largos: corto (2 viñetas), medio (3 viñetas) o largo
  (un párrafo).
- El resumen se guarda con la nota: no se vuelve a pedir al abrirla y la lista marca las notas que
  ya tienen uno. Si editas el contenido, el resumen viejo se descarta.
- Ajustes de tamaño de letra para leer y de longitud del resumen.
- Onboarding, modo oscuro y copiar el resumen al portapapeles.

## Stack

| Capa | Tecnología |
|---|---|
| Lenguaje | Kotlin |
| UI | Fragments + ViewBinding, Material Components, Navigation (Safe Args) |
| Arquitectura | MVVM: `NoteViewModel` → `NoteRepository` → `NoteDao` |
| Persistencia | Room 2.7 (SQLite) con esquema exportado y migraciones probadas |
| Red | Retrofit 3 + Gson → API REST de Gemini |
| Pruebas | JUnit 4 + Robolectric (Room en la JVM, sin emulador) |
| CI | GitHub Actions: compila, corre pruebas y lint en cada push y PR |

```
app/src/main/java/com/stan/sumai/
├── data/        NoteEntity, NoteDao, AppDatabase (migraciones), NoteRepository
├── network/     GeminiApiService, RetrofitClient, SummaryPrompt (arma el prompt)
├── viewmodel/   NoteViewModel (estado de notas y del resumen)
└── ui/          Fragments de lista, detalle, crear, editar, búsqueda, ajustes y onboarding
app/schemas/     Esquema JSON de cada versión de la base (va en git)
```

## Cómo correrla

Requisitos: Android Studio reciente (AGP 9.1, Gradle 9.3) y JDK 21.

1. Clona el repositorio y ábrelo en Android Studio.
2. Consigue una API key de Gemini en [Google AI Studio](https://aistudio.google.com/apikey).
3. Agrégala a `local.properties`, en la raíz del proyecto. Ese archivo está en `.gitignore`:

   ```properties
   GEMINI_API_KEY=tu_key_aquí
   ```

   También se puede pasar como variable de entorno `GEMINI_API_KEY`. Sin key, la app compila y
   funciona igual; solo muestra un aviso al pedir un resumen.
4. Ejecuta la configuración `app` en un emulador o un teléfono (Android 7.0, API 24, o superior).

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
| `NoteDaoTest` | Insertar, actualizar, guardar el resumen y borrar notas. |
| `MigrationTest` | Una base de la versión 1 sube a la 2 sin perder notas. Room valida el esquema contra `app/schemas/`. |

## Base de datos y migraciones

| Versión | Cambio |
|---|---|
| 1 | Notas con título, contenido y fecha. |
| 2 | Columna `summary` para guardar el último resumen. |

Para cambiar el esquema: sube `version` en `AppDatabase`, agrega la `Migration` a `ALL_MIGRATIONS`,
compila para que Room genere el nuevo JSON en `app/schemas/` y agrega el caso a `MigrationTest`. La
app no usa `fallbackToDestructiveMigration`, que borraría los apuntes del usuario.

## Roadmap

- **Captura por cámara (OCR):** escaneo de una o varias páginas con ML Kit Document Scanner. El texto
  impreso se reconoce en el teléfono y la letra a mano con Gemini multimodal. Los lotes se procesan en
  segundo plano con WorkManager.
- **Estudio:** flashcards con repaso espaciado y quiz generados a partir de los apuntes.
- **Preguntas sobre tus apuntes:** búsqueda semántica con embeddings y respuestas que citan la nota de
  origen.
- **Backend propio** para la API key y respuestas en streaming.

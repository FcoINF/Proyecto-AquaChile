# AquaFlow

AquaFlow permite registrar y revisar faenas de buceo de AquaChile desde Android o la web. Digitaliza el prechequeo, las evidencias y la bitácora de inmersión. El supervisor prepara y ejecuta la faena. Jefatura revisa el expediente y registra la autorización o el rechazo.

## AquaFlow web en Vercel

La página principal usa las cuentas de Spring Boot. Supervisor y Jefatura comparten el mismo repositorio de expedientes. El servidor valida el acceso, la versión del expediente y las transiciones de autorización, inicio y cierre. Las credenciales del navegador se mantienen en memoria durante la sesión.

1. Aloja el backend de `backend/` en un servicio Java con HTTPS y un volumen persistente. Configura `AQUAFLOW_SUPERVISOR_PIN`, `AQUAFLOW_JEFE_PIN` y `SPRING_DATASOURCE_URL` hacia el archivo H2 del volumen. Si el servicio enruta al contenedor por red, configura `SERVER_ADDRESS=0.0.0.0` y su puerto.
2. Importa el repositorio en Vercel desde su raíz. `vercel.json` sirve la interfaz de `web/` y Vercel ejecuta el intermediario en `api/aquaflow.mjs`.
3. Configura `AQUAFLOW_API_URL` con el origen HTTPS del backend, sin el sufijo `/api`. Despliega la web y abre la URL en Chrome para Android o Safari para iPhone. La conexión HTTPS permite solicitar cámara y ubicación.
4. Si una instalación Android debe ver los mismos expedientes, usa la variante Android configurada con `aquaflowApiUrl` hacia el mismo backend Spring Boot. La variante Android que usa Cloudflare para el ingreso guarda sus expedientes en el teléfono.

`/demo.html` abre las mismas pantallas con datos ficticios, sin configurar la API. Usa `supervisor` o `jefe` con la contraseña de demostración mostrada en esa pantalla. Los datos de práctica se guardan en IndexedDB y se mantienen fuera del backend.

La interfaz web comparte con Android la tipografía Inter, la paleta, la navegación inferior y el flujo de cinco pantallas de preparación. El acceso conectado incluye evidencias, decisión, inicio, cierre, historial y fichas de buzos. Imprimir o guardar como PDF usa el diálogo del navegador.

La web conectada requiere acceso al servidor. El almacenamiento sin conexión de Room, la comparación de fotos del APK y su generador PDF nativo son funciones específicas de Android que todavía requieren un equivalente web para lograr paridad completa.

## Flujo operativo

1. **Apertura.** El supervisor elige el centro de cultivo, confirma las condiciones iniciales y asigna al buzo técnico. Puede asignar a un buzo de reserva distinto. Cada asignación tiene su propia tarjeta colapsable con ficha de salud. La confirmación de que hay un buzo de emergencia disponible y apto forma parte de las condiciones iniciales.
2. **Inspección de equipos (DPR-24).** Se registra el estado de cada equipo y se toma una foto por buzo asignado. Cada tarjeta muestra un botón de captura con contador. Si hay reserva asignada, se requieren dos fotos por equipo, una por cada buzo. La galería agrupa las capturas por equipo y permite abrirlas juntas y ampliar cada una.
3. **Encuesta de salud inicial.** Cada buzo asignado tiene una tarjeta colapsable con presión sistólica, presión diastólica, saturación de oxígeno y preguntas preventivas. Se deben completar ambas encuestas cuando hay reserva asignada. La temperatura superficial del agua, cuando está disponible, se registra en la meteorología marítima de la apertura.
4. **Análisis Seguro de Trabajo (AST).** Se verifican las condiciones críticas y se registran las tareas, sus peligros y las medidas de control.
5. **Checklist de tareas.** Cada tarea requiere registrar sus riesgos asociados y confirmar su revisión.
6. **Resumen y decisión.** El supervisor revisa el expediente y puede editar sus secciones antes de la decisión. Jefatura registra su decisión con un motivo. En el modo Spring Boot, el expediente debe estar publicado para decidir y el semáforo impide autorizar cuando hay bloqueos críticos.
7. **Inicio y cierre.** El supervisor propietario puede iniciar una faena autorizada. Desde el detalle puede consultar la tabla oficial de DIRECTEMAR, elegir la familia Americana o Española y consultar el último cierre disponible del buzo técnico. Al finalizar registra profundidad máxima, tiempo de fondo, tiempo total de inmersión (TTI), velocidades máximas, origen de las mediciones, observaciones y la encuesta de salud de salida. Las diferencias con las referencias o con el tiempo registrado en la app generan avisos informativos.
8. **Historial.** El detalle reúne las decisiones, las evidencias y el cierre. **Descargar informe PDF** guarda el informe en Descargas a partir de Android 10 (API 29).

## Guardado y modos de acceso

Room usa el esquema **13** y conserva los borradores, las encuestas y las referencias a los archivos de evidencia del dispositivo. Las migraciones cubren las versiones 1 a 13. Las secciones distinguen entre borrador, completa y sin registrar. Desde el listado de borradores se puede continuar o eliminar una faena.

| Modo | Autenticación | Datos de la faena |
| --- | --- | --- |
| Predeterminado de debug, release y equipo | Cloudflare Worker y D1, con internet para iniciar sesión | Se guardan en el teléfono. |
| Conectado a Spring Boot, mediante `aquaflowApiUrl` | Spring Security valida la cuenta y el rol | **Guardar para sincronizar** pone en cola el expediente completo. WorkManager lo publica cuando hay conexión y reintenta los fallos transitorios. |
| Demo local, mediante `-PaquaflowApiUrl=` | Usuarios de demostración `supervisor` y `jefe`, con PIN `1234` | Se guardan en el teléfono. |

En modo conectado, el supervisor puede consultar sus expedientes en el servidor. Para editar un expediente ya publicado, primero usa **Retirar expediente enviado** antes de que Jefatura registre una decisión. Jefatura puede revisar las aperturas publicadas y consultar las bitácoras y alertas de velocidad desde el historial. Android cifra la autorización de sincronización con Keystore y la elimina al cerrar sesión.

Las fotos se guardan en almacenamiento privado. Cada captura conserva su equipo, el rol del buzo, la fecha y el responsable. Quitar una foto del formulario actualiza el registro al guardar. La limpieza de archivos huérfanos queda pendiente. Los catálogos, las cuentas demo y los umbrales de salud corresponden al alcance académico del proyecto.

## Interfaz y tecnologías

La app usa Kotlin, Jetpack Compose, Material Design 3, ViewModel, StateFlow, Room y WorkManager. El backend usa Java, Spring Boot, Spring Security, H2 y OpenAPI.

| Elemento | Valor |
| --- | --- |
| Color de acción (claro / oscuro) | Azul `#355982` / `#466B92` |
| Fondo (claro / oscuro) | `#F3F8FD` / `#15181D` |
| Tarjetas (claro / oscuro) | `#FFFFFF` / `#21242D` |
| Tipografía | Inter Regular e Inter Bold |

## Compilar e instalar

Abre el proyecto en Android Studio con un JDK compatible con Gradle, como JDK 17, y configura Android SDK 35. `local.properties` debe apuntar al SDK de tu equipo. La app admite Android 7.0 (API 24) o superior. La versión configurada en el código es `1.0.0-rc.3`, código `4`.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleEquipo
```

Los APK quedan en `app/build/outputs/apk/debug/app-debug.apk` y `app/build/outputs/apk/equipo/app-equipo.apk`. La variante `equipo` se instala como **AquaFlow Remoto** (paquete `com.duoc.aquaflow.remoto`) y mantiene su propio almacenamiento. Si el proyecto está bajo OneDrive, Gradle redirige los archivos generados a `%USERPROFILE%/.gradle/aquachile-build/<clave>/app`.

La APK de **AquaFlow Remoto 1.0.0-rc.3** publicada en GitHub se compiló desde `4495bf2` y corresponde a una revisión anterior del proyecto. Para instalar los cambios descritos aquí, compila desde el código de la rama actual. [Release publicada de AquaFlow Remoto](https://github.com/FcoINF/Proyecto-AquaChile/releases/tag/apk-remota-1.0.0-rc.3)

El archivo `app.zip` es un artefacto histórico. Para generar un APK de release actual, usa el almacén de claves de la instalación que vas a actualizar y sigue las instrucciones de firma. La carpeta `app/release/` puede contener una exportación local del APK firmado y sus metadatos. [Instrucciones de firma e instalación](docs/ENTREGA_EA4.md#apk-release)

### Cuentas de demostración de AquaFlow Remoto

| Perfil | Usuario | Contraseña de demostración |
| --- | --- | --- |
| Supervisor de buceo | `supervisor` | `aquaflow123` |
| Jefatura / Prevención | `jefe` | `aquaflow123` |

En **Inicio**, **Ver pronóstico de mi ubicación** consulta Open-Meteo con el permiso de ubicación. La configuración del Worker y la migración de D1 están en `cloudflare/`.

### Ejecutar con Spring Boot

Desde la raíz, configura las credenciales de demostración e inicia el backend con JDK 17 o 21. Para usar las credenciales de la demo local escribe `1234` en las dos solicitudes.

```powershell
$env:AQUAFLOW_SUPERVISOR_PIN = Read-Host 'PIN de demostración de supervisor'
$env:AQUAFLOW_JEFE_PIN = Read-Host 'PIN de demostración de jefatura'
.\gradlew.bat -p backend bootRun
```

El servidor escucha en `127.0.0.1:8080` y usa H2 en `backend/data/`. En otra consola, instala la variante debug en el emulador.

```powershell
.\gradlew.bat :app:installDebug "-PaquaflowApiUrl=http://10.0.2.2:8080/"
adb shell am start -n com.duoc.aquaflow/.MainActivity
```

1. Ingresa como supervisor, completa el flujo y pulsa **Guardar para sincronizar** en el resumen. La app muestra **Pendiente de sincronizar**, **Sincronizado** o **Error de sincronización**.
2. Ingresa como jefatura, abre **Aperturas recibidas → Ver expediente** y registra una decisión. El supervisor accede a la faena autorizada desde **Mis expedientes en el servidor**.
3. Jefatura puede consultar la bitácora en **Cierres recibidos y alertas**. En Swagger UI, pulsa **Authorize** para autenticarte con las credenciales del perfil y consultar `GET /api/faenas/{id}/expediente`. [Swagger UI local](http://127.0.0.1:8080/swagger-ui/index.html)

En un teléfono conectado por USB, `adb reverse tcp:8080 tcp:8080` permite usar `-PaquaflowApiUrl=http://127.0.0.1:8080/` con debug. Configura una URL HTTPS para conectar una compilación release con Spring Boot.

## Pruebas y cobertura

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat -p backend test
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat :app:verificarCoberturaDebug
```

`connectedDebugAndroidTest` requiere un dispositivo o emulador autorizado por ADB. La tarea de cobertura verifica un umbral superior al 90 % de líneas en ViewModel y Repository y genera informes HTML y XML en `app/build/reports/jacoco/`. Los informes y guiones de entregas anteriores están en la [validación del MVP](docs/VALIDACION_MVP.md).

## Estructura del proyecto

```text
app/          Aplicación Android, esquemas Room y pruebas
backend/      API Spring Boot y pruebas del servidor
cloudflare/   Worker de autenticación y migraciones D1
docs/         Documentación, diseño y evidencias de entregas
gradle/       Wrapper y catálogo de dependencias
```

## Documentación

- [Flujo operativo](docs/FLUJO_OPERATIVO.md) y [estados de las secciones](docs/ESTADOS_SECCIONES.md).
- [Planificación del MVP](docs/PLANIFICACION_MVP.md) y [roadmap académico](docs/ROADMAP_MVP.md).
- [Evidencia de la clase 1](docs/evidencias/clase-01/Evidencia_Clase_01_MVP_Equipo_Codigines.docx) y [modelamiento UML de la clase 2](docs/evidencias/clase-01/Actividad_Clase_2_Flujo_UML_Diseno_Interfaces.docx).

## Equipo de desarrollo

| Nombre | Rol |
| --- | --- |
| Alan Vidal | Líder Scrum |
| Álvaro Morales | Backend |
| Isidora Diaz | Backend |
| Francisco Molina | Frontend |

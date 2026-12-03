# HANDOFF · SGA, portal de administración y abogado de audiencia

Estado al 2026-11-29. Lee esto en lugar de reexplorar el proyecto.

## Qué es
Proyecto Maven (WAR, Tomcat embebido 10.1.48, Java 17+, JSP + ES modules). Los portales de **administración** y **abogado de audiencia** usan un API REST propio sobre **Oracle Autonomous Database** (JDBC + UCP, Wallet). El acceso a vistas y API del abogado requiere sesión autenticada con rol `ABOGADO_AUDIENCIAS`.

## Hecho
- Backend MVC: `model` (records) · `dao` (JDBC, `Tx` con commit/rollback, `SELECT … FOR UPDATE`, bitácora en `AUDITORIA`) · `controller` (servlets JSON, base `ApiServlet`) · `filter/AdminFilter` · `config` (`Conexion` UCP, `Configuracion`, `Inicializador`) · `util` (validaciones del DFR, PBKDF2, bloqueo 3 intentos/30 min, errores ORA→HTTP).
- API: `/api/auth/{login,logout,sesion}`, `/api/admin/{abogados,mesas,audiencias,perfil,materias}` (CRUD, `PATCH …/estado`). Detalle de rutas en `README.md` → «Backend».
- Front de administración sin datos estáticos: `admin-datos.js` es el cliente del API; `admin-abogados/mesas/audiencias/perfil.js` y `admin.js` son asíncronos; `admin-ui.js` tiene diálogos que esperan al servidor y filtros con debounce de 250 ms.
- Login real del administrador en `/acceso` (formulario en `acceso.jsp`, lógica en `portal.js`).
- Portal del abogado conectado al API y a Oracle: sus páginas/API requieren sesión y rol `ABOGADO_AUDIENCIAS`; el listado y detalle solo exponen audiencias asignadas a la cuenta autenticada.
- Perfil, lateral y filtros de materia se llenan desde la sesión y la base.
- `SgaApplication`: cookie de sesión SameSite=Strict, `Inicializador.ejecutar()` al arrancar y escaneo del classpath desactivado (silencia el aviso por `oraclepki.jar` que mostraba el log; era inofensivo).
- `pruebas/datos.mjs` es anterior a la integración del portal del abogado: sus aserciones de datos locales de demo requieren revisión antes de considerarla prueba de ese portal. No demuestra operaciones SQL contra Oracle.

## Decisiones acordadas (no replantear)
- Identificadores del API: numéricos en `id`; `codigo` visible (`ABG-001`, `MESA-001`). Las rutas aceptan ambos.
- Abogado = `ABOGADOS_AUDIENCIA` + `USUARIOS` (rol `ABOGADO_AUDIENCIAS`, según el DDL oficial); `CLAVE_EMPLEADO` se genera como `ABG-###`. Activar/desactivar sincroniza ambas tablas.
- «Inactiva» en audiencias = `ACTIVA = 0`; `ESTADO` conserva el previo. Finalizada es solo consulta. Una «En proceso» activa por expediente. Una mesa no admite dos audiencias activas con misma fecha y hora. Al programar: expediente existente, mesa y abogado activos, fecha no pasada (al editar solo si cambia).
- Contraseñas: PBKDF2-HMAC-SHA256 (`pbkdf2_sha256$iter$sal$hash`), política 8+ con número y carácter especial; nunca se devuelven. Perfil exige contraseña actual.
- Solo rol `ADMIN_AUDIENCIAS` entra a `/api/admin/*`.
- Se agregó `OFICIALIA_ANEXOS` al DDL local con los campos y claves compartidos por el usuario. Las materias (Judicial, Familiar, Mercantil, Social) y el primer administrador los siembra `Inicializador` (idempotente; admin solo con `admin.correo` y `admin.clave`).
- Los datos de actor/demandado y representantes están dentro del JSON CLOB de `OFICIALIA_REGISTROS`; las fichas deben leerlos desde el registro autorizado. El listado de audiencias conserva al abogado asignado como columna de responsable.
- Configuración: `sga.properties` < variable `SGA_*` < `-Dsga.*`. La Wallet usa `cwallet.sso` (la contraseña `IntegradoraNat4B` no abre los .jks/.p12: es la del usuario de BD). Alias `integradoranat_tp`.

## Pendiente / riesgos
1. **Verificación de extremo a extremo en el entorno del usuario.** Nada del SQL se ha ejecutado contra Oracle desde las sesiones de Claude (sin red). Recorrer: login → abogados (crear/editar/estado/eliminar) → mesas → audiencias → perfil. Revisar la consola del servidor ante cualquier 500.
2. **No hay expedientes de ejemplo**: `OFICIALIA_EXPEDIENTES` lo llena Oficialía. Sin filas, el listado de audiencias estará vacío y no se podrá programar. Crear alguna fila de prueba para validar (el API de audiencias aún no tiene pantalla de «crear»; existe `POST /api/admin/audiencias`).
3. `sga.properties` del usuario contiene contraseña y admin inicial en texto plano; conviene pasarlos a variables de entorno antes de compartir/subir el proyecto (ya está `wallet/` en `.gitignore`, pero su carpeta se llama `Wallet_integradoranat`).
4. Sin implementar (DFR): correo de confirmación al cambiar correo o activar cuenta, módulo de recuperación de contraseña, bloqueo de intentos persistente (hoy en memoria).
5. El portal del abogado ya usa API/Oracle, pero requiere recorrido manual con una cuenta real. El JSON CLOB de Oficialía contiene los datos de demanda y partes; los anexos se leen desde `OFICIALIA_ANEXOS` por registro y URL. `SOLICITUD_PERITO` sigue sin relación con expedientes.
6. Valores de `ESTADO` de audiencia asumidos por las validaciones existentes: `Pendiente`, `En proceso`, `Finalizada`. Confirmar los valores usados por el equipo al probar la instancia.

## Cómo probar sin BD
`node pruebas/datos.mjs`. Los servlets/validaciones se comprobaron con stubs de Servlet/UCP fuera del repo (no incluidos).

## Avance de integración (2026-11-29)

- Fase 1, autenticación y sesión: corregida la normalización del correo de acceso para usar `Locale.ROOT`, evitando que dependa del idioma del sistema servidor. Al actualizar el correo desde Perfil, también se refrescan el correo y el avatar del lateral sin recargar.
- Revisión de abogados y mesas: pantallas conectadas a `admin-datos.js`; altas/cambios/estado pasan por sus DAO y transacciones con bitácora. Los errores ORA-00001 y ORA-02291/02292 tienen traducción HTTP. Es una revisión estática, no ejecución contra Oracle.
- Revisión de lectura: login, logout y sesión usan `USUARIOS`/`ROLES`; `/api/admin/*` exige sesión y rol `ADMIN_AUDIENCIAS`; los módulos administrativos usan el cliente `admin-datos.js` y no `localStorage`. El `localStorage` restante pertenece al portal de abogado demo, fuera del alcance de administración.
- `README.md` corregido: ya no presenta la administración como datos locales o autenticación simulada.
- El DDL oficial está en `database/ddl/DDL_Sistema_Gestion_Judicial_Oracle.sql`. La compatibilidad SQL de abogados ya se contrastó con ese archivo; la persistencia real sigue pendiente de ejecutar contra la instancia Oracle.
- Verificado en esta fase: `node pruebas/datos.mjs` (cliente API y casos existentes), `node --check` de `admin-perfil.js`, `./mvnw -q -DskipTests compile` y `git diff --check`.
- Siguiente orden: (1) autenticación y sesión en Oracle/Tomcat, (2) CRUD de abogados, (3) CRUD de mesas, (4) audiencias y sus restricciones transaccionales, (5) perfil y recorrido integrado. Las fases restantes dependen de recorrer operaciones con una cuenta y datos de prueba en Oracle.

### Validación de abogados administrativos contra DDL (2026-11-29)

- Los nombres y tipos usados para `ABOGADOS_AUDIENCIA` y `USUARIOS` por el DAO coinciden con el DDL, así como las restricciones de CURP, cédula, clave y correo. Las FK relevantes para baja son las de `AUDIENCIAS` y `SOLICITUD_PERITO`; `AUDITORIA` referencia al usuario que ejecuta la acción.
- Corregido el nombre del rol en `AbogadoDAO`: `ABOGADO_AUDIENCIAS`, tal como lo siembra el bloque de `ROLES`. Antes el alta fallaba al buscar el rol singular inexistente.
- Corregida la búsqueda de nombres: reemplazada la conversión `CONVERT(..., 'US7ASCII')`, que sustituía caracteres acentuados, por `TRANSLATE` Oracle que elimina acentos españoles antes del `LIKE`. El valor del filtro continúa parametrizado y escapado.
- El recorrido frontend → `admin-datos.js` → `AbogadoServlet` → `AbogadoDAO` usa API y Oracle; no se encontró persistencia estática en el módulo. El servidor valida nombre, correo, CURP, cédula y contraseña; unicidad/FK se delega a restricciones y se traduce a HTTP (409/400). Esto no prueba la ejecución contra la instancia Oracle.
- Verificaciones: `./mvnw -q -DskipTests compile` y `node pruebas/datos.mjs` pasaron. El script usa `fetch` simulado y no ejerce SQL ni confirma persistencia real.
- Pendiente manual en Oracle: listar/buscar con y sin acentos; crear abogado y confirmar ambas filas relacionadas y hash; editar campos y contraseña opcional; activar/desactivar comprobando ambos `ACTIVO`; provocar correo/CURP/cédula duplicados (409); intentar baja con y sin referencias (409/204); verificar la bitácora. El módulo de mesas aún no se revisó.

### Migración AbogadoService (2026-11-29)

- Añadido `service/AbogadoService` como coordinador de altas, ediciones, cambios de estado y bajas. `AbogadoServlet` conserva lectura HTTP, validación de entrada y delega consultas/escrituras al Service.
- En cada mutación, el Service inicia exactamente un `Tx.escribir`. La misma conexión se pasa a `AbogadoDAO`, `UsuarioDAO` y `AuditoriaDAO`; sus métodos de escritura JDBC no abren ni confirman transacciones. Fallos SQL o de negocio provocan rollback; `Tx` mantiene la traducción de errores Oracle.
- `AbogadoDAO` conserva búsquedas y mapeo, y sus operaciones de escritura ahora reciben `Connection`. `UsuarioDAO` expone operaciones JDBC con conexión para correo/clave, estado y baja. `AuditoriaDAO` quedó accesible desde el Service para registrar en la transacción coordinada.
- Las operaciones del DAO devuelven ausencia de fila; `AbogadoService` la convierte en 404 y aplica el conflicto de estado duplicado. El Servlet conserva validaciones de forma y el manejo HTTP común permanece en `ApiServlet`.
- Verificado: `./mvnw -q -DskipTests compile`, `node pruebas/datos.mjs` y `git diff --check` pasaron. La prueba JavaScript simula `fetch`; no ejecuta la transacción ni accede a Oracle.
- Pendiente manual contra Oracle: alta y rollback ante fallo de perfil/bitácora; edición conservando/cambiando contraseña; activar/desactivar y revisar sincronía de `ACTIVO`; baja sin referencias y rechazo por FK; comprobar que cada operación deje una sola bitácora y ninguna escritura parcial tras error. No se inició la migración de autenticación, mesas ni audiencias.

### Integración del portal del abogado (2026-11-29)

- El acceso de ambas vistas y `/api/abogado/*` exige una sesión de servidor con rol `ABOGADO_AUDIENCIAS`. El perfil activo se vuelve a comprobar desde `ABOGADOS_AUDIENCIA` y `USUARIOS` al atender las operaciones.
- Añadidos `AbogadoPortalServlet`, `AbogadoPortalService`, `AbogadoPortalDAO`, `AbogadoFilter` y modelos para perfil, expediente, audiencia, acta y solicitud de perito. Las consultas y escrituras usan el esquema del DDL suministrado, sin agregar objetos ni columnas.
- Los listados/detalles se limitan a audiencias asignadas al abogado de la sesión. Agenda permite elegir expedientes ya relacionados con esas audiencias y mesas activas de la materia. Programación y baja lógica de audiencia usan las operaciones transaccionales de `AudienciaDAO`; el guardado del acta y su bitácora comparten transacción. Perfil actualiza correo/contraseña en `USUARIOS` con contraseña actual.
- `datos.js`, `portal.js`, `listados.js`, `fichas.js` y `editor.js` llaman al API; se retiró el uso de `localStorage` y las semillas estáticas del portal. Las partes se cargan del CLOB JSON de Oficialía. Los peritajes se consultan por expediente/audiencia en `SOLICITUDES`, `ASIGNACIONES`, `PERITOS` y `DICTAMENES`; los archivos se resuelven bajo `archivos.root` y, si no se encuentran, la vista muestra un placeholder. Las filas de `SOLICITUD_PERITO` permanecen ligadas a la cuenta del abogado.
- Demandas y Agenda consultan el mismo endpoint dinámico de expedientes asignados. Agenda filtra el conteo `pendientes` (audiencias activas con estado `Pendiente`) que calcula Oracle; por eso puede tener menos filas que Demandas. Los enlaces conservan también la materia al programar.
- Verificado estáticamente y por compilación: `./mvnw -q -DskipTests compile` y `git diff --check`. No se ejecutaron pruebas de JavaScript en esta fase ni operaciones contra la instancia Oracle; la compilación no valida conectividad, SQL ni persistencia real.
- Pendiente manual contra Oracle/Tomcat: acceso correcto de abogado y rechazo de cuenta inactiva/rol incorrecto; rutas/API sin sesión; listado y acceso a una audiencia propia frente a una ajena; lectura de expedientes, mesas y solicitudes; programar con mesa válida e inválida y comprobar fila en `AUDIENCIAS`; marcar como inactiva y comprobar `ACTIVA=0`; guardar/editar acta y comprobar `ACTAS` más `AUDITORIA`, así como rechazo si no está activa/en proceso; cambiar correo/contraseña y comprobar `USUARIOS`, nueva sesión y clave anterior; verificar errores de validación y conflictos SQL.

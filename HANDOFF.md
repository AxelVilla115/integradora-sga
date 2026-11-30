# HANDOFF · SGA, portal de administración (backend + front)

Estado al 2026-11-29. Lee esto en lugar de reexplorar el proyecto.

## Qué es
Proyecto Maven (WAR, Tomcat embebido 10.1.48, Java 17+, JSP + ES modules). El módulo de **administración** usa un API REST propio sobre **Oracle Autonomous Database** (JDBC + UCP, Wallet). El portal del **abogado** sigue con datos locales de demostración (`datos.js`, `portal.js`); no se ha tocado.

## Hecho
- Backend MVC: `model` (records) · `dao` (JDBC, `Tx` con commit/rollback, `SELECT … FOR UPDATE`, bitácora en `AUDITORIA`) · `controller` (servlets JSON, base `ApiServlet`) · `filter/AdminFilter` · `config` (`Conexion` UCP, `Configuracion`, `Inicializador`) · `util` (validaciones del DFR, PBKDF2, bloqueo 3 intentos/30 min, errores ORA→HTTP).
- API: `/api/auth/{login,logout,sesion}`, `/api/admin/{abogados,mesas,audiencias,perfil,materias}` (CRUD, `PATCH …/estado`). Detalle de rutas en `README.md` → «Backend».
- Front de administración sin datos estáticos: `admin-datos.js` es el cliente del API; `admin-abogados/mesas/audiencias/perfil.js` y `admin.js` son asíncronos; `admin-ui.js` tiene diálogos que esperan al servidor y filtros con debounce de 250 ms.
- Login real del administrador en `/acceso` (formulario en `acceso.jsp`, lógica en `portal.js`).
- Perfil, lateral y filtros de materia se llenan desde la sesión y la base.
- `SgaApplication`: cookie de sesión SameSite=Strict, `Inicializador.ejecutar()` al arrancar y escaneo del classpath desactivado (silencia el aviso por `oraclepki.jar` que mostraba el log; era inofensivo).
- `pruebas/datos.mjs` (Node 22) pasa: cliente del API con `fetch` simulado + portal del abogado + acciones de tabla.

## Decisiones acordadas (no replantear)
- Identificadores del API: numéricos en `id`; `codigo` visible (`ABG-001`, `MESA-001`). Las rutas aceptan ambos.
- Abogado = `ABOGADOS_AUDIENCIA` + `USUARIOS` (rol `ABOGADO_AUDIENCIA`); `CLAVE_EMPLEADO` se genera como `ABG-###`. Activar/desactivar sincroniza ambas tablas.
- «Inactiva» en audiencias = `ACTIVA = 0`; `ESTADO` conserva el previo. Finalizada es solo consulta. Una «En proceso» activa por expediente. Una mesa no admite dos audiencias activas con misma fecha y hora. Al programar: expediente existente, mesa y abogado activos, fecha no pasada (al editar solo si cambia).
- Contraseñas: PBKDF2-HMAC-SHA256 (`pbkdf2_sha256$iter$sal$hash`), política 8+ con número y carácter especial; nunca se devuelven. Perfil exige contraseña actual.
- Solo rol `ADMIN_AUDIENCIAS` entra a `/api/admin/*`.
- No se modificó el DDL. Las materias (Judicial, Familiar, Mercantil, Social) y el primer administrador los siembra `Inicializador` (idempotente; admin solo con `admin.correo` y `admin.clave`).
- Esquema sin actor/demandado: la tabla de audiencias muestra abogado asignado en vez de «Partes».
- Configuración: `sga.properties` < variable `SGA_*` < `-Dsga.*`. La Wallet usa `cwallet.sso` (la contraseña `IntegradoraNat4B` no abre los .jks/.p12: es la del usuario de BD). Alias `integradoranat_tp`.

## Pendiente / riesgos
1. **Verificación de extremo a extremo en el entorno del usuario.** Nada del SQL se ha ejecutado contra Oracle desde las sesiones de Claude (sin red). Recorrer: login → abogados (crear/editar/estado/eliminar) → mesas → audiencias → perfil. Revisar la consola del servidor ante cualquier 500.
2. **No hay expedientes de ejemplo**: `OFICIALIA_EXPEDIENTES` lo llena Oficialía. Sin filas, el listado de audiencias estará vacío y no se podrá programar. Crear alguna fila de prueba para validar (el API de audiencias aún no tiene pantalla de «crear»; existe `POST /api/admin/audiencias`).
3. `sga.properties` del usuario contiene contraseña y admin inicial en texto plano; conviene pasarlos a variables de entorno antes de compartir/subir el proyecto (ya está `wallet/` en `.gitignore`, pero su carpeta se llama `Wallet_integradoranat`).
4. Sin implementar (DFR): correo de confirmación al cambiar correo o activar cuenta, módulo de recuperación de contraseña, bloqueo de intentos persistente (hoy en memoria).
5. Portal del abogado y sus `datos.js` siguen siendo demo.
6. Valores de `ESTADO` de audiencia asumidos: `Pendiente`, `En proceso`, `Finalizada`. Si el equipo de Audiencias usa otros (p. ej. `Cancelada`, `Reagendado`), ajustar `AudienciaDAO` y los filtros del JSP.

## Cómo probar sin BD
`node pruebas/datos.mjs`. Los servlets/validaciones se comprobaron con stubs de Servlet/UCP fuera del repo (no incluidos).

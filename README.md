# SGA · Abogado de audiencia y Administración

Aplicación web para abogados de audiencia y administración. El portal del abogado requiere una cuenta y obtiene expedientes, audiencias, actas, solicitudes de perito y perfil de Oracle Autonomous Database.

## Portales integrados

Los dos portales comparten el mismo proyecto Maven, servidor Tomcat, Bootstrap y recursos institucionales. Las páginas del abogado y sus endpoints requieren una sesión de una cuenta con rol `ABOGADO_AUDIENCIAS`.

- En el menú lateral selecciona **Cambiar portal** para volver al selector. Ambos portales solicitan correo y contraseña de una cuenta registrada.
- Abogado: `http://127.0.0.1:8080/sga/audiencias`.
- Administración: `http://127.0.0.1:8080/sga/admin` (redirige a `/admin/abogados`).
- Selector de roles: `http://127.0.0.1:8080/sga/acceso`.

### Flujo de administración

| Módulo | Ruta | Operaciones |
| --- | --- | --- |
| Abogados de audiencia | `/admin/abogados` | Filtrar por ID o nombre, crear, consultar, editar, activar y desactivar. |
| Audiencias | `/admin/audiencias` | Filtrar por materia, estado y fecha; consultar, editar fecha/hora, asignar abogado y mesa, activar/desactivar. Las finalizadas son de solo consulta. Solo una audiencia por demanda puede estar en proceso: se impide reactivar otra en ese estado hasta liberar la primera. Las pendientes pueden coexistir. |
| Mesas | `/admin/mesas` | Filtrar por ID y materia, crear, consultar, editar, activar/desactivar. Las mesas activas e inactivas pueden editarse; editar no cambia su estado. |
| Perfil | `/admin/perfil` | Consultar cuenta, editar correo y contraseña de ejemplo, mostrar/ocultar contraseña, cancelar y guardar. |

### Flujo del abogado

| Módulo | Ruta | Operaciones |
| --- | --- | --- |
| Audiencias | `/audiencias` | Consultar las audiencias programadas en expedientes y mesas asignados al abogado; filtrar por materia, estado y fecha, consultar detalles, abrir el acta o cancelarlas. |
| Demandas | `/demandas` | Consultar demandas de la materia de las mesas asignadas al abogado, capturadas en `OFICIALIA_REGISTROS`, con el conteo de audiencias. |
| Agenda | `/agenda` | Ver demandas registradas con expediente y sin audiencia programada; programar en una mesa activa asignada al abogado para esa materia. |
| Perfil | `/perfil` | Consultar nombre, apellidos, código, correo y estado; cambiar correo y/o contraseña con confirmación de la contraseña actual. |

El portal también permite consultar las solicitudes de perito asociadas a la cuenta. El acta guarda asistencia y contenido en `ACTAS`; solo se edita mientras la audiencia está activa y en proceso.

Las JSP administrativas están en `src/main/webapp/WEB-INF/views/admin*.jsp`, el lateral en `WEB-INF/fragments/lateral-admin.jspf`, los controladores y datos en `assets/js/admin*.js` y los estilos adicionales en `assets/css/admin.css`. `PortalServlet.java` y `WEB-INF/web.xml` incluyen las rutas de ambos portales.

### Alcance de la integración

Ambos portales usan autenticación de servidor y APIs REST con persistencia JDBC en Oracle. El abogado solo consulta expedientes que aparecen en audiencias asignadas a su cuenta. Los datos de la demanda y sus partes se leen del registro de Oficialía; el JSON de partes se obtiene del CLOB disponible en `OFICIALIA_REGISTROS`. Los peritajes se buscan en `SOLICITUDES`, `ASIGNACIONES`, `PERITOS` y `DICTAMENES`, vinculados por expediente o audiencia. Los anexos de Oficialía se consultan desde `OFICIALIA_ANEXOS` y sus URL guardadas. Los documentos de peritaje se sirven desde la raíz local configurada en `archivos.root` (`SGA_ARCHIVOS_ROOT`); si el archivo no está disponible se muestra un placeholder. Las filas de `SOLICITUD_PERITO` siguen ligadas solo a la cuenta del abogado. El DDL local incluye la tabla `OFICIALIA_ANEXOS`. La configuración y rutas están en «Backend» al final de este archivo.

Las solicitudes de perito del portal se vinculan con una audiencia. En una base existente que aún no tiene esa relación, ejecutar `src/main/resources/db/migration/solicitudes_perito_por_audiencia.sql` en Oracle. Para dejar de requerir especialidad en el modal, ejecutar también `src/main/resources/db/migration/solicitud_perito_especialidad_opcional.sql`.

Para cargar los dos anexos PDF de prueba, conserva los archivos de `uploads/anexos-prueba/` bajo la raíz configurada en `SGA_ARCHIVOS_ROOT` y ejecuta `database/pruebas/anexos_audiencias.sql` contra Oracle. El script es idempotente y asigna ambos documentos al expediente `DEMO-M22-1796175424958-3`.

## Abrir en IntelliJ IDEA

1. Extrae el ZIP. En IntelliJ IDEA elige **File → Open** y abre la carpeta **SGA** que contiene `pom.xml`.
2. Si IntelliJ solicita un SDK, selecciona **JDK 17**. Espera la importación de Maven. La primera sincronización necesita internet para obtener las dependencias.
3. Selecciona **SGA** en el selector de ejecución y pulsa **Run ▶**. Abre **http://127.0.0.1:8080/sga/**. La consola imprime la dirección al terminar el arranque.

La configuración compartida está en `.run/SGA.run.xml`. Ejecuta `mx.gob.morelos.sga.SgaApplication` desde el directorio del proyecto. Si el selector aparece vacío después de importar Maven, abre `SgaApplication.java` y usa el triángulo junto a `main`. El botón Stop de IntelliJ detiene el servidor. El puerto 8080 debe estar disponible.

## Arranque desde una terminal

Sitúate en la carpeta que contiene el POM y usa un JDK 17. En Windows configura `JAVA_HOME` con la carpeta del JDK. El Wrapper trae el lanzador y descarga Maven 3.9.9 en la primera ejecución.

**Windows, PowerShell o CMD**

```powershell
.\mvnw.cmd compile exec:exec
```

**Linux o macOS**

```sh
./mvnw compile exec:exec
```

Pulsa Ctrl+C para detenerlo. Para generar el WAR, ejecuta `./mvnw package` o `.\mvnw.cmd package`. El resultado queda en `target/SGA.war`.

## Recorrer el portal del abogado

- Inicia sesión con una cuenta `ABOGADO_AUDIENCIAS` creada desde administración. Las páginas y los endpoints comprueban el rol y la sesión del servidor.
- **Audiencias y expedientes.** Los listados se filtran sobre filas asignadas al abogado autenticado. Detalles e historiales se vuelven a autorizar en el servidor; no se confía en el identificador enviado por el navegador.
- **Agenda.** Programa audiencias solo para expedientes ya relacionados con la cuenta. Materia y mesas activas provienen de Oracle; las validaciones de fecha, mesa y disponibilidad se ejecutan en el servidor.
- **Acta.** Para una audiencia activa en proceso, registra asistencia y contenido. La operación inserta o actualiza la fila única de `ACTAS`; el contenido no se guarda en `localStorage`.
- **Solicitudes de perito.** Se muestran las filas de `SOLICITUD_PERITO` enlazadas al abogado. El DDL no las enlaza con expedientes; son distintas de las solicitudes de evaluación de `SOLICITUDES`, que sí tienen perito y dictamen.
- **Perfil.** Correo y contraseña se actualizan en `USUARIOS` con verificación de contraseña actual. Cerrar sesión invalida la sesión HTTP.

## Código y persistencia

| Ubicación | Responsabilidad |
| --- | --- |
| `src/main/java/mx/gob/morelos/sga/SgaApplication.java` | Arranque local en Tomcat embebido 10.1.48, contexto /sga y Jasper para JSP. |
| `src/main/java/mx/gob/morelos/sga/PortalServlet.java` | Mapea rutas públicas a vistas internas; la raíz redirige a Audiencias. |
| `src/main/webapp/WEB-INF/views/` | Plantilla general, listados, fichas, registro, perfil y acceso. |
| `src/main/webapp/WEB-INF/fragments/` | Navegación institucional y controles del editor. |
| `src/main/webapp/assets/js/datos.js` | Cliente API del abogado; usa `fetch` y cookie de sesión, sin persistencia local. |
| `src/main/webapp/assets/js/` | Controladores asíncronos de listados, fichas, actas, perfil y sesión. |
| `src/main/webapp/assets/css/sga.css` | Paleta, tipografía, composición, adaptación a móvil y estilos de impresión. |
| `src/main/webapp/assets/vendor/`, `fonts/` e `img/` | Bootstrap 5.3.3, Inter, iconos SVG y PNG institucional servidos localmente. |

Las audiencias se enlazan al expediente por `ID_EXPEDIENTE`; el navegador usa el folio únicamente como identificador visible. Sesión, actas y cambios de perfil se manejan en servidor y Oracle, no en `localStorage`.

## Referencias históricas de la interfaz anterior

Los siguientes detalles describen la versión local de demostración y no representan datos ni funcionalidades de la integración actual.

- El único recurso del logo es `assets/img/morelos.png`, el PNG adjunto de 285 × 106 píxeles. Se conserva el archivo original y la composición institucional. El lateral dibuja su separador con CSS.
- Judicial y Mercantil reproducen los representantes, teléfonos y correos visibles. En la demanda judicial aparecen Adriana Salazar Cortés y Fernando Robles Ortega. La ficha de la audiencia muestra «Fiscalía del Estado», Verónica Salazar Gómez y Alejandro Cortés Méndez. Los datos de contacto y los nombres corresponden al material de demostración.
- En las otras cuatro demandas, los campos secundarios que no se muestran en el recorrido dicen «Sin registrar». Las fichas sin un dictamen visible indican que no hay dictamen registrado. La descripción superior del perfil y los nombres genéricos de las sesiones sin título visible completan la demo.
- La audiencia de control del historial lleva el identificador visible `AUD-0001`. Para las seis sesiones del listado se asignaron identificadores estables `AUD-0002` a `AUD-0007`. Las nuevas sesiones reciben un identificador único.
- El historial de la demanda judicial conserva **04 nov a las 10:00** y **28 nov a las 10:00**. En la actuación se conserva **07 nov a las 22:07** para el control y **28 nov a las 22:07** para la sesión actual. «Audiencia inicial» figura con fecha sin registrar. La interfaz distingue el historial de la demanda del resumen de la actuación.
- Los tres anexos tienen los nombres y fechas del video. Su acción presenta el aviso con el nombre exacto. El PDF de la ficha de sesión se obtiene mediante la impresión real del navegador.
- El lateral y la barra superior siguen el video. Los encabezados, los filtros en una fila y las proporciones de sus campos siguen las tres capturas. Los selectores y calendarios son controles nativos y su ventana desplegable depende del navegador y del sistema.

## Ajustes de los filtros

Los tres listados comparten `.filtros` en `assets/css/sga.css`. La flecha de cada selector es un SVG de 12 × 8 px, centrado verticalmente a 16 px del extremo derecho. Fecha conserva su selector nativo y utiliza el mismo margen. La lupa mide 16 px y tiene 10 px de separación respecto al inicio del texto. El foco verde de Audiencias y el contorno dorado de Pendientes se aplican al interactuar con el campo. En pantallas estrechas los controles pasan a dos columnas y después a una.

## Ajustes históricos de la demo

- Administrador: las mesas inactivas se editan sin reactivarlas. Las audiencias usan identificadores de sesión independientes del folio; los registros antiguos se migran en el navegador sin perder sus datos. Al reactivar una sesión se valida que no exista otra en proceso para la misma demanda. Si existe, el modal muestra el error y no modifica los datos.
- El perfil de abogado integrado carga nombre y apellidos de Oracle y conserva la composición en dos columnas.

## Pruebas documentadas en el README del portal original (históricas)

- **Arranque y empaquetado.** Copia limpia del ZIP, JDK 17 en Linux, Maven Wrapper con `./mvnw compile exec:exec` y `./mvnw package`. El navegador recibe HTML generado por las JSP bajo `/sga/`.
- **Filtros y navegación.** Comparación de las tres cabeceras con las capturas a 1376 px, Familiar en Audiencias, búsqueda parcial de JUD, combinación Judicial + Finalizada, estado vacío, restablecimiento y menú móvil a 390 px.
- **Audiencias y demandas.** Registro directo desde JUD-2026-0148, cinco pestañas en orden, formato sobre selección, tres avisos de anexos y borrador tras recarga. Cancelación de FAM-2026-0094 de seis a cinco con la demanda conservada, programación mercantil en Mesa 3, dos fichas de Agenda y regreso al historial de la demanda.
- **Perfil.** Edición y validación del correo, descarte, persistencia al volver y al recargar, cierre y reingreso a la sesión local.
- **Impresión.** Se accionó «Generar PDF» en Chrome sin interfaz gráfica. Se comprobó el aviso y se generó un PDF con el motor de impresión del navegador. Se verificó el texto de la audiencia de control en el documento. La prueba automatizada no cubre la interacción con el diálogo gráfico de impresión.
- **Plataformas.** Se comprobaron los recursos locales, las respuestas HTTP y la consola del navegador durante los recorridos. Las pruebas se ejecutaron en Linux. El botón Run de IntelliJ y el script de Windows se incluyen para ejecución en el equipo de destino.


## Verificaciones históricas de la demo

- Ejecutado `node pruebas/datos.mjs` (Node.js 22): operaciones de los dos módulos de datos, filtros, validaciones, persistencia simulada, programación y cancelación del abogado y sesión independiente.
- Comprobada la sintaxis de todos los JavaScript propios con `node --check`, las rutas del servlet frente a `web.xml`, la existencia de las vistas, los fragmentos, los recursos y símbolos SVG referenciados.
- No se completó la compilación con Maven: el entorno no pudo resolver `repo.maven.apache.org`. El navegador de pruebas también bloqueó las navegaciones de prueba, por lo que no se verificó la interfaz de extremo a extremo en esta integración. Ejecuta el proyecto en IntelliJ siguiendo los pasos de arriba para comprobarlo en Tomcat real. Las verificaciones históricas anteriores corresponden al README de origen, no a una nueva ejecución.

### Verificación de los ajustes más recientes

- Pruebas automatizadas de Node.js superadas: edición de mesas inactivas, persistencia de su estado, rechazo de dos audiencias en proceso para el mismo folio, reactivación al liberar la primera, coexistencia de pendientes y generación de acciones solo icono con etiquetas accesibles.
- Sintaxis JavaScript comprobada. La navegación local en Chromium volvió a ser bloqueada por la política del entorno (`ERR_BLOCKED_BY_ADMINISTRATOR`); la comprobación visual y el arranque real en Tomcat siguen pendientes.

## Backend (JDBC + MVC)

APIs REST en JSON sobre Oracle Autonomous Database. Administración y portal del abogado usan persistencia JDBC; el abogado accede solo a datos asociados a su cuenta.

### Arquitectura

| Capa | Paquete `mx.gob.morelos.sga` | Contenido |
| --- | --- | --- |
| Modelo | `model` | Records para cuentas, abogados, mesas, audiencias, actas y solicitudes. |
| Casos de uso | `service` | `AbogadoService` coordina CRUD administrativo de abogados; `AbogadoPortalService` autoriza y coordina lecturas/escrituras del portal del abogado. |
| Acceso a datos (JDBC) | `dao` | DAO por entidad; `Tx` gestiona conexión, commit y rollback. Las mutaciones coordinadas comparten una sola conexión. SQL parametrizado. |
| Controlador | `controller`, `filter` | Servlets REST sobre `ApiServlet`; `AdminFilter` y `AbogadoFilter` restringen sus APIs por rol. `PortalServlet` exige rol de abogado para sus páginas. |
| Vista | JSP/JS existentes | Sin cambios. |
| Apoyo | `config`, `util` | Pool UCP + Wallet (`Conexion`), configuración, validaciones del DFR, hash PBKDF2, JSON, errores. |

### Configuración

1. Descomprime la Wallet en una carpeta (por ejemplo `wallet/` junto al `pom.xml`; ya está en `.gitignore`).
2. Define estas variables de entorno antes de arrancar (en IntelliJ: *Run → Edit Configurations → Environment variables*):

| Variable | Descripción |
| --- | --- |
| `SGA_DB_PASSWORD` | Contraseña del usuario de base de datos (obligatoria). |
| `SGA_DB_USER` | Usuario propietario del esquema donde se ejecutó el DDL. Por defecto `ADMIN`. |
| `SGA_DB_WALLET` | Ruta de la carpeta de la Wallet. Por defecto `wallet`. |
| `SGA_DB_ALIAS` | Alias de `tnsnames.ora`. Por defecto `integradoranat_tp`. |
| `SGA_ADMIN_CORREO`, `SGA_ADMIN_CLAVE` | Opcionales: crean el primer administrador de audiencias si ese correo no existe. La contraseña debe cumplir la política (8+, número y carácter especial). |

Al arrancar, `Inicializador` inserta (si faltan) las materias Familiar, Mercantil, Judicial y Civil, porque el DDL no siembra ese catálogo y las mesas dependen de él. El formulario y la API de mesas solo permiten esas cuatro materias. También crea el administrador inicial si se definieron las dos variables anteriores. Si la base no responde, el servidor arranca igualmente y avisa en consola.

### Endpoints

Todos devuelven JSON; los errores tienen la forma `{"error":"mensaje"}`. Las escrituras exigen `Content-Type: application/json`. Los identificadores aceptan `3` o el código visible (`ABG-003`, `MESA-003`).

| Método y ruta | Acción |
| --- | --- |
| `POST /api/auth/login` `{correo, clave}` · `POST /api/auth/logout` · `GET /api/auth/sesion` | Acceso. Tres fallos bloquean la cuenta 30 min (en memoria del servidor). |
| `GET /api/admin/abogados?id=&nombre=` · `GET …/{id}` | Listar y consultar. |
| `POST /api/admin/abogados` | Crear (`nombre, apellidos, correo, clave, curp, cedula`). |
| `PUT /api/admin/abogados/{id}` | Editar; `clave` es opcional. |
| `PATCH /api/admin/abogados/{id}/estado` `{activo?}` | Activar o desactivar (sin cuerpo alterna). Sincroniza `USUARIOS.ACTIVO`. |
| `DELETE /api/admin/abogados/{id}` | Baja física; 409 si tiene audiencias o bitácora. |
| `GET/POST /api/admin/mesas` · `GET/PUT/DELETE …/{id}` · `PATCH …/{id}/estado` `{activa?}` | Mesas (`{materia}`). `GET /api/admin/materias` devuelve el catálogo. |
| `GET /api/admin/audiencias?materia=&estado=&fecha=` · `GET …/{id}` | Listar y consultar. |
| `POST /api/admin/audiencias` `{folio, fecha, hora, mesaId, abogadoId}` | Programar (DFR 4.5). |
| `PUT /api/admin/audiencias/{id}` `{fecha, hora, mesaId, abogadoId}` · `PATCH …/{id}/estado` `{activa?}` | Editar y activar/desactivar. |
| `GET /api/admin/perfil` · `PUT /api/admin/perfil` `{claveActual, correo?, claveNueva?}` | Cuenta del administrador autenticado. |

### Reglas de negocio aplicadas en el servidor

- Contraseña: mínimo 8 caracteres, un número y un carácter especial. Se guarda con PBKDF2-HMAC-SHA256 y nunca se devuelve.
- Abogado: nombre y apellidos solo con letras y espacios, CURP de 18 caracteres, cédula de 7 u 8 dígitos, correo, CURP y cédula únicos. `CLAVE_EMPLEADO` se genera como `ABG-001`.
- Audiencias: las finalizadas son de solo consulta; solo una audiencia «En proceso» activa por expediente; una mesa no puede tener dos audiencias activas a la misma fecha y hora; al programar, el expediente debe existir, la mesa y el abogado deben estar activos y la fecha no puede ser pasada (al editar solo se exige si la fecha cambia). «Inactiva» se guarda como `ACTIVA = 0`, de modo que `ESTADO` conserva el estado previo.
- Cada alta, cambio, estado o baja se registra en `AUDITORIA` dentro de la misma transacción.
- Las filas afectadas se bloquean con `SELECT … FOR UPDATE` para que dos administradores no rompan las reglas a la vez.

### Front de administración conectado

- `assets/js/admin-datos.js` es ahora el cliente del API (`fetch`, asíncrono); desaparecieron las semillas y el `localStorage`. Los controladores `admin-*.js` esperan las respuestas y muestran los errores del servidor.
- Acceso: en `/acceso`, «Entrar como administrador» abre un formulario de correo y contraseña que llama a `POST /api/auth/login`. Sin sesión de administrador, `admin.js` regresa a `/acceso`. La cuenta del lateral y el perfil salen de la sesión y de la base.
- Materias y mesas de los filtros y formularios se cargan de `GET /api/admin/materias` y `/api/admin/mesas`.
- Las pruebas de `pruebas/datos.mjs` cubren el cliente con un `fetch` simulado; el portal del abogado conserva sus datos locales de demostración (no es parte de este módulo).

### Diferencias con la demo anterior

- La API no devuelve contraseñas: en edición de abogado el campo es «Nueva contraseña (opcional)» y en consulta no aparece. El perfil exige la contraseña actual para guardar.
- Los datos de actor y demandado provienen del CLOB JSON de la demanda en Oficialía. Las audiencias muestran al abogado asignado en su listado; sus detalles cargan las partes y representantes de ese mismo registro.
- El correo nuevo del abogado se guarda directamente; el envío del correo de confirmación (DFR 2.2 y 2.3) no está implementado.

# SGA · Abogado de audiencia y Administración

Réplica interactiva de la demostración de Morelos. La primera visita abre **Audiencias activas** con seis sesiones, los filtros en «Todas las materias» y «Todos los estados» y la cuenta de ejemplo abierta.

## Portales integrados

Los dos portales comparten el mismo proyecto Maven, servidor Tomcat, Bootstrap y recursos institucionales. La entrada original continúa abriendo Audiencias activas del abogado.

- En el menú lateral de cualquiera de los dos portales, selecciona **Cambiar portal** y elige el rol en la pantalla de acceso. También puedes cerrar sesión para volver al selector.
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

Las JSP administrativas están en `src/main/webapp/WEB-INF/views/admin*.jsp`, el lateral en `WEB-INF/fragments/lateral-admin.jspf`, los controladores y datos en `assets/js/admin*.js` y los estilos adicionales en `assets/css/admin.css`. `PortalServlet.java` y `WEB-INF/web.xml` incluyen las rutas de ambos portales.

### Alcance de la integración

Se conservan las semillas de ambos ZIP: seis audiencias activas del abogado y ocho registros administrativos, con fechas, estados y horas que no siempre coinciden. Por ello, se mantienen separados sus datos y sesiones de demostración (`sga.demo.v1.*` y `sga.demo.v1.admin.*`); los cambios administrativos no se sincronizan con el listado del abogado. Dentro de administración, los abogados y mesas creados están disponibles para asignar audiencias. Se comparte la navegación, no una base de datos. No se incorporó autenticación real ni backend de negocio; las contraseñas son exclusivamente de demostración y no deben sustituirse por credenciales reales.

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

## Recorrer la demo

- **Audiencias.** Filtra por materia, estado o fecha. La tabla tiene desplazamiento horizontal. «Detalles» muestra las partes, los representantes, el abogado designado y los datos de esa sesión. «Agenda» abre la programación para el mismo expediente. «Registrar» está disponible en las sesiones en proceso.
- **Demandas.** Busca `JUD` para obtener dos expedientes. En `JUD-2026-0148`, abre **Ver detalles → Audiencias → Audiencia de control → Ver detalles → Generar PDF**. En el diálogo del navegador elige guardar como PDF o cancela para volver a la sesión. El enlace de regreso recupera la pestaña Audiencias de la demanda.
- **Agenda.** «Pendientes» contiene los seis expedientes disponibles. Programar crea una sesión independiente en estado Pendiente, con fecha, hora y mesa derivada de la materia. El historial del expediente y el listado activo incluyen la nueva sesión. Todas las fechas de referencia son fijas y se permiten fechas pasadas para repetir la grabación.
- **Cancelar una audiencia.** En `FAM-2026-0094`, confirma la cancelación para pasar de seis audiencias a cinco sobre los datos iniciales. El expediente sigue visible en Demandas y Agenda. El historial identifica la sesión cancelada.
- **Sucesos de la audiencia.** En la primera fila, **JUD-2026-0148 → Registrar** abre el editor vacío. El estado inicial «En proceso» pertenece a los datos y se conserva con independencia del reloj del equipo. Las pestañas son **Registro**, **Datos de la demanda**, **Audiencias**, **Peritaje** y **Anexos**. El borrador se guarda automáticamente por audiencia al escribir o aplicar formato. Puedes consultarlo en el historial de la demanda, dentro de la sesión correspondiente. «Ver / Descargar» en Anexos muestra el aviso con el nombre del documento, como en el video.
- **Perfil.** Pulsa el lápiz para editar el correo, usa Cancelar para descartar y Guardar para validar y conservarlo. Cerrar sesión pide confirmación y lleva a una pantalla de entrada local.

## Código y persistencia

| Ubicación | Responsabilidad |
| --- | --- |
| `src/main/java/mx/gob/morelos/sga/SgaApplication.java` | Arranque local en Tomcat embebido 10.1.48, contexto /sga y Jasper para JSP. |
| `src/main/java/mx/gob/morelos/sga/PortalServlet.java` | Mapea rutas públicas a vistas internas; la raíz redirige a Audiencias. |
| `src/main/webapp/WEB-INF/views/` | Plantilla general, listados, fichas, registro, perfil y acceso. |
| `src/main/webapp/WEB-INF/fragments/` | Navegación institucional y controles del editor. |
| `src/main/webapp/assets/js/datos.js` | Expedientes, variantes de las partes, audiencias, historiales, anexos, filtros y operaciones de la demo. |
| `src/main/webapp/assets/js/` | Controladores visuales de listados, fichas, editor, perfil y sesión. |
| `src/main/webapp/assets/css/sga.css` | Paleta, tipografía, composición, adaptación a móvil y estilos de impresión. |
| `src/main/webapp/assets/vendor/`, `fonts/` e `img/` | Bootstrap 5.3.3, Inter, iconos SVG y PNG institucional servidos localmente. |

El modelo relaciona cada audiencia con su expediente mediante el folio. Las modificaciones usan claves de `localStorage` con el prefijo `sga.demo.v1.`: una por audiencia, una por borrador y claves separadas para sesión y perfil. Cerrar sesión conserva los datos del navegador. Para empezar de cero, abre una ventana privada nueva o elimina las claves de ese prefijo del almacenamiento del sitio. Usa siempre la misma dirección para recuperar tus cambios.

Para incorporar una API REST, reemplaza en `datos.js` la lectura y escritura local por consultas al servicio Java y adapta los controladores para esperar las respuestas. Conserva el identificador de audiencia separado del folio del expediente. El servicio real deberá gestionar autenticación, permisos, persistencia y documentos. La pantalla Acceso de esta entrega usa una sesión simulada.

## Referencias y decisiones de transcripción

- El único recurso del logo es `assets/img/morelos.png`, el PNG adjunto de 285 × 106 píxeles. Se conserva el archivo original y la composición institucional. El lateral dibuja su separador con CSS.
- Judicial y Mercantil reproducen los representantes, teléfonos y correos visibles. En la demanda judicial aparecen Adriana Salazar Cortés y Fernando Robles Ortega. La ficha de la audiencia muestra «Fiscalía del Estado», Verónica Salazar Gómez y Alejandro Cortés Méndez. Los datos de contacto y los nombres corresponden al material de demostración.
- En las otras cuatro demandas, los campos secundarios que no se muestran en el recorrido dicen «Sin registrar». Las fichas sin un dictamen visible indican que no hay dictamen registrado. La descripción superior del perfil y los nombres genéricos de las sesiones sin título visible completan la demo.
- La audiencia de control del historial lleva el identificador visible `AUD-0001`. Para las seis sesiones del listado se asignaron identificadores estables `AUD-0002` a `AUD-0007`. Las nuevas sesiones reciben un identificador único.
- El historial de la demanda judicial conserva **04 nov a las 10:00** y **28 nov a las 10:00**. En la actuación se conserva **07 nov a las 22:07** para el control y **28 nov a las 22:07** para la sesión actual. «Audiencia inicial» figura con fecha sin registrar. La interfaz distingue el historial de la demanda del resumen de la actuación.
- Los tres anexos tienen los nombres y fechas del video. Su acción presenta el aviso con el nombre exacto. El PDF de la ficha de sesión se obtiene mediante la impresión real del navegador.
- El lateral y la barra superior siguen el video. Los encabezados, los filtros en una fila y las proporciones de sus campos siguen las tres capturas. Los selectores y calendarios son controles nativos y su ventana desplegable depende del navegador y del sistema.

## Ajustes de los filtros

Los tres listados comparten `.filtros` en `assets/css/sga.css`. La flecha de cada selector es un SVG de 12 × 8 px, centrado verticalmente a 16 px del extremo derecho. Fecha conserva su selector nativo y utiliza el mismo margen. La lupa mide 16 px y tiene 10 px de separación respecto al inicio del texto. El foco verde de Audiencias y el contorno dorado de Pendientes se aplican al interactuar con el campo. En pantallas estrechas los controles pasan a dos columnas y después a una.

## Ajustes de esta versión

- Administrador: las mesas inactivas se editan sin reactivarlas. Las audiencias usan identificadores de sesión independientes del folio; los registros antiguos se migran en el navegador sin perder sus datos. Al reactivar una sesión se valida que no exista otra en proceso para la misma demanda. Si existe, el modal muestra el error y no modifica los datos.
- Abogado: las acciones de las tablas de Audiencias, Demandas, Pendientes y Anexos son exclusivamente iconos, con texto de ayuda y nombres accesibles. Los botones de formularios y navegación conservan sus etiquetas.
- Perfil del abogado: nombre y apellidos en dos columnas (una en móviles), correo a todo lo ancho en una segunda fila.
- La regla de audiencias se aplica al conjunto de datos administrativo; no existe todavía sincronización ni validación transaccional entre portales o usuarios, ya que el proyecto sigue siendo una demo local.

## Pruebas documentadas en el README del portal original (históricas)

- **Arranque y empaquetado.** Copia limpia del ZIP, JDK 17 en Linux, Maven Wrapper con `./mvnw compile exec:exec` y `./mvnw package`. El navegador recibe HTML generado por las JSP bajo `/sga/`.
- **Filtros y navegación.** Comparación de las tres cabeceras con las capturas a 1376 px, Familiar en Audiencias, búsqueda parcial de JUD, combinación Judicial + Finalizada, estado vacío, restablecimiento y menú móvil a 390 px.
- **Audiencias y demandas.** Registro directo desde JUD-2026-0148, cinco pestañas en orden, formato sobre selección, tres avisos de anexos y borrador tras recarga. Cancelación de FAM-2026-0094 de seis a cinco con la demanda conservada, programación mercantil en Mesa 3, dos fichas de Agenda y regreso al historial de la demanda.
- **Perfil.** Edición y validación del correo, descarte, persistencia al volver y al recargar, cierre y reingreso a la sesión local.
- **Impresión.** Se accionó «Generar PDF» en Chrome sin interfaz gráfica. Se comprobó el aviso y se generó un PDF con el motor de impresión del navegador. Se verificó el texto de la audiencia de control en el documento. La prueba automatizada no cubre la interacción con el diálogo gráfico de impresión.
- **Plataformas.** Se comprobaron los recursos locales, las respuestas HTTP y la consola del navegador durante los recorridos. Las pruebas se ejecutaron en Linux. El botón Run de IntelliJ y el script de Windows se incluyen para ejecución en el equipo de destino.


## Verificaciones (demo anterior, histórico)

- Ejecutado `node pruebas/datos.mjs` (Node.js 22): operaciones de los dos módulos de datos, filtros, validaciones, persistencia simulada, programación y cancelación del abogado y sesión independiente.
- Comprobada la sintaxis de todos los JavaScript propios con `node --check`, las rutas del servlet frente a `web.xml`, la existencia de las vistas, los fragmentos, los recursos y símbolos SVG referenciados.
- No se completó la compilación con Maven: el entorno no pudo resolver `repo.maven.apache.org`. El navegador de pruebas también bloqueó las navegaciones de prueba, por lo que no se verificó la interfaz de extremo a extremo en esta integración. Ejecuta el proyecto en IntelliJ siguiendo los pasos de arriba para comprobarlo en Tomcat real. Las verificaciones históricas anteriores corresponden al README de origen, no a una nueva ejecución.

### Verificación de los ajustes más recientes

- Pruebas automatizadas de Node.js superadas: edición de mesas inactivas, persistencia de su estado, rechazo de dos audiencias en proceso para el mismo folio, reactivación al liberar la primera, coexistencia de pendientes y generación de acciones solo icono con etiquetas accesibles.
- Sintaxis JavaScript comprobada. La navegación local en Chromium volvió a ser bloqueada por la política del entorno (`ERR_BLOCKED_BY_ADMINISTRATOR`); la comprobación visual y el arranque real en Tomcat siguen pendientes.

## Backend (JDBC + MVC) del portal de administración

API REST en JSON sobre Oracle Autonomous Database. Es el backend del módulo de administración (abogados, mesas, audiencias, perfil y acceso); el front de administración ya consume esta API y no usa datos locales.

### Arquitectura

| Capa | Paquete `mx.gob.morelos.sga` | Contenido |
| --- | --- | --- |
| Modelo | `model` | Registros inmutables (`Abogado`, `Mesa`, `Audiencia`, `Perfil`, `Credencial`, `SesionUsuario`, `AbogadoDatos`). |
| Acceso a datos (JDBC) | `dao` | `AbogadoDAO`, `MesaDAO`, `AudienciaDAO`, `UsuarioDAO`, `AuditoriaDAO`; `Tx` gestiona conexión, commit y rollback. Solo `PreparedStatement`, sin concatenar valores en el SQL. |
| Controlador | `controller`, `filter` | Un servlet por recurso (`ApiServlet` es la base) y `AdminFilter`, que exige sesión con rol `ADMIN_AUDIENCIAS` en `/api/admin/*`. |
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

Al arrancar, `Inicializador` inserta (si faltan) las materias Judicial, Familiar, Mercantil y Social, porque el DDL no siembra ese catálogo y las mesas dependen de él, y crea el administrador inicial si se definieron las dos variables anteriores. Si la base no responde, el servidor arranca igualmente y avisa en consola.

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
- Actor y demandado no existen en el esquema (las tablas de Oficialía son mínimas), por lo que la tabla de audiencias muestra el abogado asignado en lugar de las partes.
- El correo nuevo del abogado se guarda directamente; el envío del correo de confirmación (DFR 2.2 y 2.3) no está implementado.

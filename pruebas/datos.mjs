// Pruebas en Node.js 22+. No necesitan servidor ni dependencias.
//  1) Cliente del API de administración (admin-datos.js) con un fetch simulado.
//  2) Portal del abogado, que todavía usa datos locales de demostración (fuera de este módulo).
import assert from 'node:assert/strict';
const storage = Object.create(null);
Object.defineProperties(storage, {
  getItem: {value: k => Object.hasOwn(storage,k) ? storage[k] : null},
  setItem: {value: (k,v) => {storage[k]=String(v);}},
});
globalThis.localStorage = storage;
globalThis.document = {body:{dataset:{base:'/sga',ruta:'admin-abogados'}}};
globalThis.location = {search:'', replaced:null, replace(u){this.replaced=u;}};

// ---- 1) Cliente del API de administración
const llamadas = [];
let respuesta = {status:200, cuerpo:[]};
globalThis.fetch = async (url, op) => {
  llamadas.push({url, metodo:op.method, cuerpo:op.body, cabeceras:op.headers, credenciales:op.credentials});
  return {ok:respuesta.status<400, status:respuesta.status, json:async()=>respuesta.cuerpo};
};
const a = await import('../src/main/webapp/assets/js/admin-datos.js');
await a.listarAbogados({id:'ABG', nombre:'José Luis'});
assert.equal(llamadas.at(-1).url,'/sga/api/admin/abogados?id=ABG&nombre=Jos%C3%A9+Luis');
assert.equal(llamadas.at(-1).credenciales,'same-origin');
await a.listarMesas({materia:''});
assert.equal(llamadas.at(-1).url,'/sga/api/admin/mesas');                       // los filtros vacíos no se envían
await a.crearAbogado({nombre:'Ana'});
assert.equal(llamadas.at(-1).metodo,'POST');assert.equal(llamadas.at(-1).cabeceras['Content-Type'],'application/json');
await a.alternarMesa(3);
assert.equal(llamadas.at(-1).url,'/sga/api/admin/mesas/3/estado');assert.equal(llamadas.at(-1).metodo,'PATCH');assert.equal(llamadas.at(-1).cuerpo,'{}');
await a.actualizarAudiencia(9,{fecha:'2026-12-01',hora:'10:00',abogadoId:2,mesaId:4,extra:'no se envía'});
assert.deepEqual(JSON.parse(llamadas.at(-1).cuerpo),{fecha:'2026-12-01',hora:'10:00',abogadoId:2,mesaId:4});
await a.guardarPerfil({claveActual:'x',correo:undefined,claveNueva:'Nueva#123'});
assert.deepEqual(JSON.parse(llamadas.at(-1).cuerpo),{claveActual:'x',claveNueva:'Nueva#123'});
respuesta = {status:422, cuerpo:{error:'La mesa seleccionada está inactiva.'}};
await assert.rejects(a.actualizarAudiencia(1,{}), e => e.message==='La mesa seleccionada está inactiva.' && e.estado===422);
respuesta = {status:401, cuerpo:{error:'Inicia sesión para continuar.'}};
await assert.rejects(a.todosAbogados(), e => e.estado===401);
assert.equal(location.replaced,'/sga/acceso');                                    // 401 → pantalla de acceso
location.replaced=null;
await assert.rejects(a.iniciarSesion('x@x.mx','mala'), e => e.estado===401);
assert.equal(location.replaced,null);                                             // un login fallido no redirige
respuesta = {status:204, cuerpo:null};
assert.equal(await a.alternarAbogado(1), null);
globalThis.fetch = async () => { throw new TypeError('red'); };
await assert.rejects(a.todasMesas(), e => /No se pudo conectar/.test(e.message));
console.log('OK: cliente del API de administración (rutas, filtros, cuerpos, errores, 401 y red caída).');

// ---- 2) Portal del abogado (datos locales de demostración)
const b = await import('../src/main/webapp/assets/js/datos.js');
assert.equal(b.listarAudiencias().length,6);
assert.equal(b.consultarAudiencia('AUD-0002').estado,'En proceso');
assert.equal(b.consultarAudiencia('AUD-0002').hora,'22:07');
b.guardarBorrador('AUD-0002','<p>Registro de prueba</p>');
assert.equal(b.cargarBorrador('AUD-0002'),'<p>Registro de prueba</p>');
const nueva=b.programar('MER-2026-0031','2026-12-10','13:00');
assert.equal(b.consultarAudiencia(nueva.id).estado,'Pendiente');
assert.equal(b.listarAudiencias().length,7);
b.cancelar(nueva.id);assert.equal(b.listarAudiencias().length,6);
console.log('OK: operaciones del abogado.');

// Acciones gráficas: el HTML no contiene texto visible, pero conserva etiquetas y rutas.
globalThis.document = {body:{dataset:{base:'/sga',ruta:'audiencias'}}};

// Acciones gráficas: el HTML no contiene texto visible, pero conserva etiquetas y rutas.
globalThis.document = {body:{dataset:{base:'/sga',ruta:'audiencias'}}};
globalThis.location = {search:''};
const ui = await import('../src/main/webapp/assets/js/ui.js');
const iconLink=ui.enlaceIcono('Registrar','/sga/registro?id=AUD-0002','gavel','principal');
assert.match(iconLink,/aria-label="Registrar"/);
assert.match(iconLink,/title="Registrar"/);
assert.match(iconLink,/href="\/sga\/registro\?id=AUD-0002"/);
assert.match(iconLink,/<\/svg><\/a>$/);
const iconButton=ui.botonTabla('Programar audiencia','calendar','principal',{programar:'JUD-2026-0148'});
assert.match(iconButton,/data-programar="JUD-2026-0148"/);
assert.match(iconButton,/aria-label="Programar audiencia"/);
assert.match(iconButton,/<\/svg><\/button>$/);
assert.match(ui.botonTabla('Registrar','gavel','',{},true),/ disabled>/);
console.log('OK: acciones de tabla solo icono, etiquetas accesibles, destinos y estado deshabilitado.');


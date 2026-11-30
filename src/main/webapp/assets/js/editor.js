import * as datos from "./datos.js?v=abogado-api-1";
import {$, aviso} from "./ui.js";

// Sólo se persiste el vocabulario del editor. No se aceptan atributos de eventos,
// enlaces, recursos externos ni estilos ajenos a los controles de formato.
export function contenidoSeguro(html) {
  const frag = document.createElement("template");
  frag.innerHTML = html;
  const permitidas = new Set("P DIV H2 H3 BLOCKQUOTE B STRONG I EM U UL OL LI BR SPAN".split(" "));
  for (const nodo of [...frag.content.querySelectorAll("*")]) {
    if (!permitidas.has(nodo.tagName)) {
      if (["SCRIPT","STYLE","IFRAME","OBJECT","TEMPLATE"].includes(nodo.tagName)) nodo.remove();
      else nodo.replaceWith(...nodo.childNodes);
      continue;
    }
    const align = nodo.style.textAlign || nodo.getAttribute("align");
    for (const attr of [...nodo.attributes]) nodo.removeAttribute(attr.name);
    if (["left","right","center","justify","start","end"].includes(align)) nodo.style.textAlign = align;
  }
  return frag.innerHTML;
}
export function iniciarEditor(id, acta) {
  $("#panel-tab").replaceChildren($("#plantilla-editor").content.cloneNode(true));
  const editor = $("#editor");
  const barra = $(".barra-editor");
  const estilo = $("#estilo");
  const asistencia = $("#asistencia"), guardar = $("#guardar-acta"), estado = $("#estado-guardado");
  let rango = null;
  let cambios = false, guardando = false;
  guardar.disabled = true;
  asistencia.value = acta?.asistencia ?? "";
  editor.innerHTML = contenidoSeguro(acta?.contenido ?? "");
  function recordar() {
    const sel = window.getSelection();
    if(sel.rangeCount && editor.contains(sel.anchorNode) && editor.contains(sel.focusNode)) {
      rango = sel.getRangeAt(0).cloneRange();
      const bloque = sel.anchorNode.nodeType === Node.TEXT_NODE ? sel.anchorNode.parentElement : sel.anchorNode;
      const tipo = bloque.closest("h2,h3,blockquote,p,div")?.tagName.toLowerCase();
      estilo.value = ["h2","h3","blockquote"].includes(tipo) ? tipo : "p";
      for(const b of barra.querySelectorAll("button[data-cmd]")) {
        if(!["undo","redo"].includes(b.dataset.cmd)) b.setAttribute("aria-pressed",String(document.queryCommandState(b.dataset.cmd)));
      }
    }
  }
  function actualizarEstado() {
    cambios = true;
    estado.textContent = "Hay cambios sin guardar.";
    guardar.disabled = guardando || !asistencia.value.trim() || !editor.textContent.trim();
  }
  function aplicar(comando, valor = null) {
    editor.focus({preventScroll:true});
    const sel = window.getSelection();
    if(rango && editor.contains(rango.commonAncestorContainer)) {
      sel.removeAllRanges(); sel.addRange(rango);
    }
    document.execCommand(comando,false,valor);
    recordar(); actualizarEstado();
  }
  editor.addEventListener("input",actualizarEstado);
  asistencia.addEventListener("input",actualizarEstado);
  guardar.onclick = async () => {
    const texto = editor.textContent.trim();
    if (!asistencia.value.trim() || !texto) { aviso("Registra la asistencia y el contenido del acta antes de guardar."); return; }
    guardando = true; guardar.disabled = true; estado.textContent = "Guardando en la base de datos…";
    try {
      const guardada = await datos.guardarActa(id, { asistencia: asistencia.value.trim(), contenido: contenidoSeguro(editor.innerHTML) });
      asistencia.value = guardada.asistencia;
      editor.innerHTML = contenidoSeguro(guardada.contenido);
      cambios = false; estado.textContent = "Acta guardada en Oracle.";
    } catch (err) {
      estado.textContent = "No se guardó el acta."; aviso(err.message);
    } finally {
      guardando = false;
      guardar.disabled = !cambios || !asistencia.value.trim() || !editor.textContent.trim();
    }
  };
  editor.addEventListener("keyup",recordar);
  editor.addEventListener("mouseup",recordar);
  editor.addEventListener("focusout",recordar);
  // Se escucha también selección por teclado o tecnología de asistencia.
  const escuchar = () => {
    if(editor.isConnected) recordar();
    else document.removeEventListener("selectionchange",escuchar);
  };
  document.addEventListener("selectionchange",escuchar);
  barra.onmousedown = e => { recordar(); if(e.target.closest("button")) e.preventDefault(); };
  barra.onclick = e => { const b = e.target.closest("[data-cmd]"); if(b) aplicar(b.dataset.cmd); };
  estilo.onchange = () => aplicar("formatBlock",estilo.value);
  editor.onpaste = e => {
    e.preventDefault();
    document.execCommand("insertText",false,e.clipboardData.getData("text/plain"));
  };
  editor.ondrop = e => e.preventDefault();
}

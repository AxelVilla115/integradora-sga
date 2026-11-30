import {cargarBorrador, guardarBorrador} from "./datos.js";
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
export function iniciarEditor(id) {
  $("#panel-tab").replaceChildren($("#plantilla-editor").content.cloneNode(true));
  const editor = $("#editor");
  const barra = $(".barra-editor");
  const estilo = $("#estilo");
  let rango = null;
  editor.innerHTML = contenidoSeguro(cargarBorrador(id));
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
  function persistir() {
    try {
      const html = editor.textContent.trim() || editor.querySelector("ul,ol,blockquote,h2,h3") ? editor.innerHTML : "";
      guardarBorrador(id,contenidoSeguro(html));
    } catch(err) { aviso(err.message); }
  }
  function aplicar(comando, valor = null) {
    editor.focus({preventScroll:true});
    const sel = window.getSelection();
    if(rango && editor.contains(rango.commonAncestorContainer)) {
      sel.removeAllRanges(); sel.addRange(rango);
    }
    document.execCommand(comando,false,valor);
    recordar(); persistir();
  }
  editor.addEventListener("input",persistir);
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

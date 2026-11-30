<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<section class="panel acceso"><p class="antetitulo">Sistema de Gestión de Audiencias (SGA)</p><h1>Selecciona tu portal</h1><p>Elige el rol con el que deseas acceder. El administrador inicia sesión con su cuenta registrada.</p><div class="d-flex flex-column gap-2"><button class="btn boton principal" id="entrar" type="button">Entrar como abogado de audiencia</button><button class="btn boton" id="entrar-admin" type="button">Entrar como administrador</button></div>
<form id="form-admin" class="d-flex flex-column gap-2 mt-3" hidden novalidate aria-label="Acceso de administrador">
<label>Correo electrónico<input class="form-control" type="email" name="correo" required autocomplete="username"></label>
<label>Contraseña<input class="form-control" type="password" name="clave" required autocomplete="current-password"></label>
<p class="error" id="error-acceso" role="alert"></p>
<div class="d-flex gap-2"><button class="btn boton" id="cancelar-admin" type="button">Cancelar</button><button class="btn boton principal" type="submit">Iniciar sesión</button></div></form></section>

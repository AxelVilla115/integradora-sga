-- Ejecutar en Oracle al desplegar la versión que ya no solicita especialidad.
ALTER TABLE SOLICITUDES MODIFY (ID_ESPECIALIDAD NULL);

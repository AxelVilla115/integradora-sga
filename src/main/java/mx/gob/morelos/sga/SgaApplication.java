package mx.gob.morelos.sga;

import java.nio.file.Files;
import java.nio.file.Path;
import mx.gob.morelos.sga.config.Inicializador;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.jasper.servlet.JasperInitializer;
import org.apache.tomcat.util.http.Rfc6265CookieProcessor;
import org.apache.tomcat.util.scan.StandardJarScanner;

public final class SgaApplication {
    public static void main(String[] args) throws Exception {
        Path webapp = Path.of("src/main/webapp").toAbsolutePath().normalize();
        if (!Files.isDirectory(webapp)) {
            throw new IllegalStateException("Arranca SGA desde la carpeta que contiene pom.xml.");
        }
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(Files.createDirectories(Path.of("target/tomcat")).toAbsolutePath().toString());
        tomcat.setPort(Integer.getInteger("sga.port", 8080));
        tomcat.getConnector().setProperty("address", "127.0.0.1");
        Context app = tomcat.addWebapp("/sga", webapp.toString());
        app.setParentClassLoader(SgaApplication.class.getClassLoader());
        app.setContainerSciFilter("org\\.apache\\.jasper\\.servlet\\.JasperInitializer");
        app.addServletContainerInitializer(new JasperInitializer(), null);
        ((StandardJarScanner) app.getJarScanner()).setScanClassPath(false); // las JSP no usan taglibs de jars
        Rfc6265CookieProcessor cookies = new Rfc6265CookieProcessor();
        cookies.setSameSiteCookies("Strict");              // la sesión del API no viaja en peticiones cruzadas
        app.setCookieProcessor(cookies);
        try {
            Inicializador.ejecutar();                      // catálogo de materias y administrador inicial (idempotente)
        } catch (Exception e) {
            System.err.println("AVISO: no se pudo preparar la base de datos (" + e.getMessage() + "). El API no funcionará hasta corregirlo.");
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { tomcat.stop(); tomcat.destroy(); }
            catch (Exception e) { System.err.println(e.getMessage()); }
        }));
        tomcat.start();
        if (!app.getState().isAvailable()) throw new IllegalStateException("No se pudo iniciar SGA.");
        System.out.printf("%nSGA disponible en http://127.0.0.1:%d/sga/%n%n", tomcat.getConnector().getLocalPort());
        tomcat.getServer().await();
    }
}

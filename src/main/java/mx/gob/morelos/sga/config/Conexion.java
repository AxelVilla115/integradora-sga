package mx.gob.morelos.sga.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import oracle.ucp.jdbc.PoolDataSource;
import oracle.ucp.jdbc.PoolDataSourceFactory;

/** Pool de conexiones (Oracle UCP) hacia Autonomous Database usando la Wallet. */
public final class Conexion {
    private static PoolDataSource pool;
    private Conexion() {}

    public static Connection obtener() throws SQLException {
        return pool().getConnection();
    }

    private static synchronized PoolDataSource pool() throws SQLException {
        if (pool != null) return pool;
        String password = Configuracion.valor("db.password", null);
        if (password == null)
            throw new IllegalStateException("Falta la contraseña de la base de datos: define la variable de entorno SGA_DB_PASSWORD.");
        Path wallet = Path.of(Configuracion.valor("db.wallet", "wallet")).toAbsolutePath().normalize();
        if (!Files.isRegularFile(wallet.resolve("tnsnames.ora")))
            throw new IllegalStateException("No se encontró tnsnames.ora en la carpeta de la Wallet: " + wallet + ". Define SGA_DB_WALLET.");
        String url = "jdbc:oracle:thin:@" + Configuracion.valor("db.alias", "integradoranat_tp")
                + "?TNS_ADMIN=" + wallet.toString().replace('\\', '/');

        PoolDataSource p = PoolDataSourceFactory.getPoolDataSource();
        p.setConnectionFactoryClassName("oracle.jdbc.pool.OracleDataSource");
        p.setURL(url);
        p.setUser(Configuracion.valor("db.user", "ADMIN"));
        p.setPassword(password);
        p.setConnectionPoolName("SGA_POOL");
        p.setInitialPoolSize(1);
        p.setMinPoolSize(Configuracion.entero("db.pool.min", 1));
        p.setMaxPoolSize(Configuracion.entero("db.pool.max", 8));
        p.setValidateConnectionOnBorrow(true);
        p.setConnectionWaitTimeout(20);
        pool = p;
        return pool;
    }
}

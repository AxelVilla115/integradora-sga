package mx.gob.morelos.sga.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash de contraseñas con PBKDF2-HMAC-SHA256 (solo JDK). Formato: pbkdf2_sha256$iteraciones$sal$hash. */
public final class Seguridad {
    private static final String ALG = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 600_000, SAL = 16, BITS = 256;
    private static final SecureRandom RND = new SecureRandom();
    /** Hash válido de una contraseña aleatoria: se usa para que "usuario inexistente" tarde lo mismo que "clave incorrecta". */
    public static final String HASH_FALSO = hash(Long.toHexString(RND.nextLong()) + "relleno");
    private Seguridad() {}

    public static String hash(String clave) {
        byte[] sal = new byte[SAL];
        RND.nextBytes(sal);
        byte[] h = derivar(clave, sal, ITERACIONES);
        Base64.Encoder b = Base64.getEncoder();
        return "pbkdf2_sha256$" + ITERACIONES + "$" + b.encodeToString(sal) + "$" + b.encodeToString(h);
    }

    public static boolean verificar(String clave, String almacenado) {
        try {
            String[] p = almacenado.split("\\$");
            if (p.length != 4 || !p[0].equals("pbkdf2_sha256")) return false;
            byte[] esperado = Base64.getDecoder().decode(p[3]);
            byte[] real = derivar(clave, Base64.getDecoder().decode(p[2]), Integer.parseInt(p[1]));
            return MessageDigest.isEqual(esperado, real);
        } catch (RuntimeException e) { return false; }
    }

    private static byte[] derivar(String clave, byte[] sal, int iteraciones) {
        try {
            return SecretKeyFactory.getInstance(ALG).generateSecret(new PBEKeySpec(clave.toCharArray(), sal, iteraciones, BITS)).getEncoded();
        } catch (GeneralSecurityException e) { throw new IllegalStateException("PBKDF2 no disponible", e); }
    }
}

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;

public class Hasher {
    private final byte[] targetHashBytes;
    private final MessageDigest md;

    /**
     * To create the hasher we need an algorithm (MD5, SHA-256), this
     * algorithm is used in creation of a MessageDigest object - hasher engine.
     * Not thread safe so later every thread/GPU core will have their own hasher.
     * We also convert the given password to crack into bytes and store it.
     */
    public Hasher(String algorithm, String targetHexFormat){
        try {
            this.md = MessageDigest.getInstance(algorithm);
            targetHashBytes=HexFormat.of().parseHex(targetHexFormat);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Try to match given string candidate to the password hash we are cracking:
     * 1) Convert the candidate string into hash bytes using the digest
     * 2) Compare against password hash bytes directly
     */
    public boolean matches(String candidate){
        byte[] h = md.digest(candidate.getBytes(StandardCharsets.UTF_8));
        return Arrays.equals(h, targetHashBytes);    }
}

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Locale;

public class InputValidator {
    public static String ConfirmValidAlphabets(String[] tokens){
        StringBuilder alphabet = new StringBuilder();
        HashSet<Alphabet> seen = new HashSet<>(0);
        for (int i = 0; i < tokens.length; i++) {
            Alphabet curr;
            try {
                curr = Alphabet.valueOf(tokens[i]);
            } catch (IllegalArgumentException e) {
                throw new ValidationException("'" + tokens[i] + "' is not a valid alphabet (use AZSMALL, AZLARGE, NUMBERS, SPECIAL).");
            }

            if (!seen.add(curr)) {   // false if already present
                throw new ValidationException("Duplicate alphabet: " + tokens[i]);
            }
            alphabet.append(curr.getAlphabet());
        }
        if(alphabet.toString().isEmpty()){
            throw new ValidationException("Inputted an empty alphabet.");
        }
        return alphabet.toString();
    }

    public static void ConfirmValidHash(String hash, HashAlgorithm algorithm) {
        if (hash == null) {
            throw new ValidationException("Inputted hash cannot be null.");
        }

        if (algorithm == null) {
            throw new ValidationException("Hash algorithm cannot be null.");
        }

        int expectedLength = switch (algorithm) {
            case MD5 -> 32;
            case SHA256 -> 64;
        };

        if (!hash.matches("[a-fA-F0-9]{" + expectedLength + "}")) {
            throw new ValidationException("'" + hash + "' is not a valid " + algorithm + " hash — expected " + expectedLength + " hexadecimal characters.");
        }
    }

    public static HashAlgorithm ConfirmValidAlgorithm(String algorithm){
        HashAlgorithm hashAlgorithm;

        if(algorithm==null){
            throw new ValidationException("Algorithm cannot be null.");
        }

        try {
            hashAlgorithm = HashAlgorithm.valueOf(algorithm.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("'" + algorithm + "' is not a valid hash algorithm.");

        }
        return hashAlgorithm;
    }

    public static void ConfirmValidMask(String mask, String alphabet){
        if (mask == null) {
            throw new ValidationException("Inputted mask cannot be null.");
        }

        if(mask.isEmpty()){
            throw new ValidationException("Mask input must be non empty.");
        }

        for (int i = 0; i < mask.length(); i++) {
            if(mask.charAt(i) != '*' && alphabet.indexOf(mask.charAt(i)) < 0){
                throw new ValidationException("'" + mask.charAt(i) + "' is not a character from the chosen alphabet.");
            }
        }
    }


    public static int ConfirmValidMaxLength(String maxLength){
        int value;
        try {
            value=Integer.parseInt(maxLength);
        }
        catch (NumberFormatException e){
            throw new ValidationException("'" + maxLength + "' is not a valid integer format.");

        }
        if (value <= 0) throw new ValidationException("Max length must be a positive integer.");

        return value;
    }

    public static EngineMode ConfirmValidMode(String mode){
        EngineMode engineMode;

        if(mode==null){
            throw new ValidationException("Engine mode cannot be null.");
        }

        try {
            engineMode = EngineMode.valueOf(mode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("'" + mode + "' is not a valid engine mode.");

        }
        return engineMode;
    }

    public static int ConfirmValidCores(String cores){
        int value;
        try {
            value=Integer.parseInt(cores);
        }
        catch (NumberFormatException e){
            throw new ValidationException("'" + cores + "' is not a valid integer format.");

        }
        if(value<=0){
            value=1;
        }
        return value;
    }

    public static Path ConfirmValidPath(String path){
        if(path==null){
            throw new ValidationException("Path cannot be null");
        }

        Path filePath = Paths.get(path);
        if(!Files.isRegularFile(filePath)){
            throw new ValidationException("'" + path + "' is not a valid file path.");
        }

        if(!Files.isReadable(filePath)){
            throw new ValidationException("'" + path + "' is not a readable file path.");
        }

        if(!filePath.getFileName().toString().toLowerCase().endsWith(".txt")){
            throw new ValidationException("'" + path + "' is not a txt file path.");
        }

        return filePath;
    }

    public static void ConfirmNoOverflow(int maxLength, String charset){
        int n = charset.length();
        long space = 0, blockSize = 1;
        for (int k = 0; k < maxLength; k++) {
            try {
                blockSize = Math.multiplyExact(n, blockSize);
                space = Math.addExact(blockSize, space);
            }
            catch (ArithmeticException e){
                throw new ValidationException("Max length: '" + maxLength + "', and Charset: '" + charset +" overflow for long.");

            }
        }

    }
}

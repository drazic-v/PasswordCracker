import java.util.Locale;
import java.util.Scanner;

public class Main {
    //'hello' md5 hash: 5d41402abc4b2a76b9719d911017c592
    //    sha-256 hash: 2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824
    //'qxwz' md5 hash: 62ede85072a7ea70eeb97db5ac3b6a91
    //   sha-256 hash: 58a5a74f0435802788c37a1b6be4b38f67a24128bd9968bf61854ef2c3fe0018
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        String alphabet = "";
        HashAlgorithm algorithm;
        String targetHash = "";
        String mask = null;
        int maxLength = 0;
        int cores = 1;
        while(true){
            System.out.println("Please enter the alphabets you would like to include (AZSMALL, AZLARGE, NUMBERS, SPECIAL) separated by a space:");
            String[] tokens = sc.nextLine().toUpperCase(Locale.ROOT).split(" ");

            try {
                alphabet=InputValidator.ConfirmValidAlphabets(tokens);
                break;
            }
            catch (ValidationException e){
                System.out.println("Exception: " + e.getMessage());
            }
        }


        while(true){
            System.out.println("Please enter the method of your hash (MD5/SHA256):");
            try {
                algorithm = InputValidator.ConfirmValidAlgorithm(sc.nextLine());
                break;
            }
            catch (ValidationException e){
                System.out.println("Exception: " + e.getMessage());
            }
        }

        while(true){
            System.out.println("Please enter the hash of the password you would like to crack:");
            targetHash = sc.nextLine();

            try {
                InputValidator.ConfirmValidHash(targetHash,algorithm);
                break;
            }
            catch (ValidationException e){
                System.out.println("Exception: " + e.getMessage());
            }
        }

        while(true){
            System.out.println("Would you like to give a mask? (y/n)");
            String answer = sc.nextLine().trim();
            if (answer.equalsIgnoreCase("y"))
            {
                while(true) {
                    System.out.println("Then please input the mask ('*' is the placeholder char): ");
                    mask = sc.nextLine();
                    try {
                        InputValidator.ConfirmValidMask(mask,alphabet);
                        break;
                    }
                    catch (ValidationException e){
                        System.out.println("Exception: " + e.getMessage());
                    }
                }
                break;
            }
            else if (answer.equalsIgnoreCase("n"))
            {
                while(true) {
                    System.out.println("Then please enter the max length of the alphabets scope:");
                    try {
                        maxLength=InputValidator.ConfirmValidMaxLength(sc.nextLine());
                        break;
                    }
                    catch (ValidationException e){
                        System.out.println("Exception: " + e.getMessage());
                    }
                }
                break;
            }
            else System.out.println("Please enter y or n.");
        }


        EngineMode mode;
        while(true)
        {
            System.out.println("Please enter the engine mode (SEQUENTIAL/PARALLEL):");

            try {
                mode = InputValidator.ConfirmValidMode(sc.nextLine());
                break;
            }
            catch (ValidationException e){
                System.out.println("Exception: " + e.getMessage());
            }
        }


        if(mode == EngineMode.PARALLEL)
        {
            while(true){
                System.out.println("How many cores would you like to utilize?");
                try {
                    cores = InputValidator.ConfirmValidCores(sc.nextLine());
                    break;
                }
                catch (ValidationException e){
                    System.out.println("Exception: " + e.getMessage());
                }
            }
        }

        System.out.println("------------------------------------------");
        Engine engine = null;

        if(mask!=null){
            engine = new Engine(mode,alphabet,algorithm,targetHash,cores,mask);
        }
        else{
            engine = new Engine(mode,alphabet,algorithm,targetHash,cores,maxLength, new WordlistCandidateGenerator());
        }
        Engine finalEngine = engine;
        Thread computation = new Thread(()-> finalEngine.start());
        computation.start();

        while(!finalEngine.isDone()){
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }

            System.out.print("\rCurrent number of attempts: " + engine.getCurrentAttempts());
            System.out.flush();
        }
        try {
            computation.join();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        System.out.println("\n------------------------------------------");

        System.out.println("The computation is done!");
        if(finalEngine.getCrackedPassword() == null)
            System.out.println("Password couldn't be found within the given space!");
        else
            System.out.println("Cracked password is: " + finalEngine.getCrackedPassword());
        System.out.println("Total computation time in ms: " + finalEngine.getTotalTime());
    }
}

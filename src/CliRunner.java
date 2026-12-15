import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

//'hello' md5 hash: 5d41402abc4b2a76b9719d911017c592
//    sha-256 hash: 2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824
//'qxwz' md5 hash: 62ede85072a7ea70eeb97db5ac3b6a91
//   sha-256 hash: 58a5a74f0435802788c37a1b6be4b38f67a24128bd9968bf61854ef2c3fe0018
public class CliRunner {
    public static void run() {
        Scanner sc = new Scanner(System.in);

        String alphabet;
        HashAlgorithm algorithm;
        String targetHash;
        String mask = null;
        int maxLength = 0;
        int cores = 1;
        boolean dictionaryUtilize = true;
        boolean defaultDict = true;
        Path dictPath = null;

        while (true) {
            System.out.println("Please enter the alphabets you would like to include (AZSMALL, AZLARGE, NUMBERS, SPECIAL) separated by a space:");
            String[] tokens = sc.nextLine().toUpperCase(Locale.ROOT).split(" ");
            try {
                alphabet = InputValidator.ConfirmValidAlphabets(tokens);
                break;
            } catch (ValidationException e) {
                System.out.println("Exception: " + e.getMessage());
            }
        }

        while (true) {
            System.out.println("Please enter the method of your hash (MD5/SHA256):");
            try {
                algorithm = InputValidator.ConfirmValidAlgorithm(sc.nextLine());
                break;
            } catch (ValidationException e) {
                System.out.println("Exception: " + e.getMessage());
            }
        }

        while (true) {
            System.out.println("Please enter the hash of the password you would like to crack:");
            targetHash = sc.nextLine();
            try {
                InputValidator.ConfirmValidHash(targetHash, algorithm);
                break;
            } catch (ValidationException e) {
                System.out.println("Exception: " + e.getMessage());
            }
        }

        EngineMode mode;
        Engine engine;
        while (true) {
            System.out.println("Please enter the engine mode (SEQUENTIAL/PARALLEL/CUDA):");
            try {
                mode = InputValidator.ConfirmValidMode(sc.nextLine());
                break;
            } catch (ValidationException e) {
                System.out.println("Exception: " + e.getMessage());
            }
        }

        if (mode == EngineMode.CUDA) {
            System.out.println("(CUDA runs as one GPU batch — live progress and cancel are unavailable.)");
            while (true) {
                System.out.println("Please enter the max length of the alphabets scope:");
                try {
                    maxLength = InputValidator.ConfirmValidMaxLength(sc.nextLine());
                    InputValidator.ConfirmNoOverflow(maxLength, alphabet);
                    break;
                } catch (ValidationException e) {
                    System.out.println("Exception: " + e.getMessage());
                }
            }
            engine = new Engine(mode, alphabet, algorithm, targetHash, cores, maxLength);
        }
        else{
            while (true) {
                System.out.println("Would you like to give a mask? (y/n)");
                String answer = sc.nextLine().trim();
                if (answer.equalsIgnoreCase("y")) {
                    while (true) {
                        System.out.println("Then please input the mask ('*' is the placeholder char): ");
                        mask = sc.nextLine();
                        try {
                            InputValidator.ConfirmValidMask(mask, alphabet);
                            break;
                        } catch (ValidationException e) {
                            System.out.println("Exception: " + e.getMessage());
                        }
                    }
                    break;
                } else if (answer.equalsIgnoreCase("n")) {
                    while (true) {
                        System.out.println("Would you like to utilize the dictionary (y/n)");
                        answer = sc.nextLine().trim();
                        if (answer.equalsIgnoreCase("y")) {
                            while (true) {
                                System.out.println("Would you like to use the given dictionary (y/n)");
                                answer = sc.nextLine().trim();
                                if (answer.equalsIgnoreCase("y")) {
                                    defaultDict = true;
                                    break;
                                } else if (answer.equalsIgnoreCase("n")) {
                                    defaultDict = false;
                                    while (true) {
                                        System.out.println("Enter the custom path you would like to use: ");
                                        try {
                                            dictPath = InputValidator.ConfirmValidPath(sc.nextLine().trim());
                                            break;
                                        } catch (ValidationException e) {
                                            System.out.println("Exception: " + e.getMessage());
                                        }
                                    }
                                    break;
                                } else {
                                    System.out.println("Please enter y or n.");
                                }
                            }
                            break;
                        } else if (answer.equalsIgnoreCase("n")) {
                            dictionaryUtilize = false;
                            break;
                        } else {
                            System.out.println("Please enter y or n.");
                        }
                    }

                    while (true) {
                        System.out.println("Then please enter the max length of the alphabets scope:");
                        try {
                            maxLength = InputValidator.ConfirmValidMaxLength(sc.nextLine());
                            InputValidator.ConfirmNoOverflow(maxLength, alphabet);
                            break;
                        } catch (ValidationException e) {
                            System.out.println("Exception: " + e.getMessage());
                        }
                    }
                    break;
                } else {
                    System.out.println("Please enter y or n.");
                }
            }


            if (mode == EngineMode.PARALLEL) {
                while (true) {
                    System.out.println("How many cores would you like to utilize?");
                    try {
                        cores = InputValidator.ConfirmValidCores(sc.nextLine());
                        break;
                    } catch (ValidationException e) {
                        System.out.println("Exception: " + e.getMessage());
                    }
                }
            }

            if (mask != null) {
                engine = new Engine(mode, alphabet, algorithm, targetHash, cores, mask);
            } else {
                WordlistCandidateGenerator dict = new WordlistCandidateGenerator(false);
                try {
                    if (!dictionaryUtilize) {
                        dict = new WordlistCandidateGenerator(false);
                    } else if (defaultDict) {
                        dict = new WordlistCandidateGenerator(true);
                    } else {
                        dict = new WordlistCandidateGenerator(dictPath);
                    }
                } catch (ValidationException e) {
                    System.out.println("Error occurred while loading the dictionary, loading the engine without a dictionary. Error msg: " + e.getMessage());
                }
                engine = new Engine(mode, alphabet, algorithm, targetHash, cores, maxLength, dict);
            }
        }



        System.out.println("------------------------------------------");
        if(mode != EngineMode.CUDA) {
            System.out.println("If you would like to cancel please input 'c':");
        }

        Engine finalEngine = engine;
        AtomicBoolean cancelledByUser = new AtomicBoolean(false);
        Thread computation = new Thread(finalEngine::start);
        Thread cancellation = new Thread(() -> {
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            try {
                String cancel;
                while ((cancel = reader.readLine()) != null) {
                    if (cancel.equalsIgnoreCase("c")) {
                        finalEngine.cancelCompute();
                        cancelledByUser.set(true);
                        return;
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        computation.start();
        cancellation.setDaemon(true);
        cancellation.start();

        while (!finalEngine.isDone()) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            System.out.print("\rCurrent number of attempts: " + engine.getCurrentAttempts());
            System.out.flush();
        }

        try {
            computation.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("\n------------------------------------------");
        if (cancelledByUser.get()) {
            System.out.println("Computation was cancelled.");
        }
        System.out.println("The computation is done!");
        if (finalEngine.getCrackedPassword() == null) {
            System.out.println("Password couldn't be found within the given space!");
        } else {
            System.out.println("Cracked password is: " + finalEngine.getCrackedPassword());
        }
        System.out.println("Total computation time in ms: " + finalEngine.getTotalTime());
    }
}
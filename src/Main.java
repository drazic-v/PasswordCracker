import java.util.Scanner;

public class Main {
    //'hello' md5 hash: 5d41402abc4b2a76b9719d911017c592
    //    sha-256 hash: 2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824
    //'qxwz' md5 hash: 62ede85072a7ea70eeb97db5ac3b6a91
    //   sha-256 hash: 58a5a74f0435802788c37a1b6be4b38f67a24128bd9968bf61854ef2c3fe0018
    public static void main(String[] args) {
        String azSmall= "abcdefghijklmnopqrstuvwxyz";
        CandidateGenerator cg = new CandidateGenerator(azSmall);
        Scanner sc = new Scanner(System.in);

        System.out.println("For this version of the cracker the alphabet is only a-z!");
        System.out.println("Please enter the hash of the password you would like to crack:");
        String targetHash = sc.nextLine();

        System.out.println("Please enter the method of your hash (MD5/SHA256):");
        HashAlgorithm algorithm = HashAlgorithm.valueOf(sc.nextLine().toUpperCase());

        System.out.println("Please enter the max length of the alphabets scope:");
        int maxLength=Integer.parseInt(sc.nextLine());

        System.out.println("Please enter the engine mode (SEQUENTIAL/PARALLEL):");
        EngineMode mode = EngineMode.valueOf(sc.nextLine().toUpperCase());
        int cores = 1;
        if(mode == EngineMode.PARALLEL)
        {
            System.out.println("How many cores would you like to utilize?");
            cores=Integer.parseInt(sc.nextLine());
        }

        System.out.println("------------------------------------------");
        Engine engine = new Engine(mode,azSmall,algorithm,targetHash,cores,maxLength, new WordlistCandidateGenerator());
        Thread computation = new Thread(()->engine.start());
        computation.start();

        while(!engine.isDone()){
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
        if(engine.getCrackedPassword() == null)
            System.out.println("Password couldn't be found within the given space!");
        else
            System.out.println("Cracked password is: " + engine.getCrackedPassword());
        System.out.println("Total computation time in ms: " + engine.getTotalTime());
    }
}

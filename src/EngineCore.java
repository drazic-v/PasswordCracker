import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class EngineCore implements Runnable{
    private final long startIndex;
    private final long count;
    private final long stride;
    private final AtomicBoolean stop;
    private final AtomicLong attemptsCumulative;
    private final AtomicReference<String> crackedPassword;
    private final Hasher hasher;
    private final ICandidateGenerator candidateGenerator;

    /**
     * Main computational part of the cracker. Scales to however many cores our hardware can support.
     * Atomic variables for sharing information and computing the final results. Hasher is individual
     * per core as it isn't thread safe while CandidateGenerator is immutable and thus safe to share.
     * Updated to share an Atomic String reference as there are now two computational phases so index
     * alone wouldn't tell us where - easier and more efficient to store a string.
     */
    public EngineCore(long startIndex, long count, long stride, AtomicBoolean stop,
                      AtomicLong attemptsCumulative, AtomicReference<String> crackedPassword,
                      HashAlgorithm algorithm, String targetHex, ICandidateGenerator candidateGenerator) {
        this.startIndex = startIndex;
        this.count = count;
        this.stride=stride;
        this.stop = stop;
        this.attemptsCumulative = attemptsCumulative;
        this.crackedPassword=crackedPassword;
        this.hasher=new Hasher(algorithm.getAlgorithmName(), targetHex);
        this.candidateGenerator=candidateGenerator;
    }

    /**
     * The main cracker loop. We start from our given start index and perform
     * a given count number of checks. Number of attempts accumulated locally
     * and updated to the shared counter once per 1 million checks to reduce
     * cache contention on the shared variable.
     */
    @Override
    public void run() {
        long attemptsLocal = 0;
        long currentIndex;
        String currentCandidate = "";
        for (long i = 0; i < count && !stop.get(); i++) {
            currentIndex = startIndex + i*stride;
            attemptsLocal++;

            currentCandidate = candidateGenerator.indexToCandidate(currentIndex);
            if(hasher.matches(currentCandidate)){
                stop.set(true);
                crackedPassword.compareAndSet(null,currentCandidate);
                break;
            }

            if(attemptsLocal % 1_000_000 == 0){
                attemptsCumulative.addAndGet(attemptsLocal);
                attemptsLocal=0;
            }
        }
        //Flush at the end so every worker returns the exact sum
        attemptsCumulative.addAndGet(attemptsLocal);
    }
}

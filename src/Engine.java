import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class Engine {
    private int AVAILABLE_PROCESSORS = Math.max(Runtime.getRuntime().availableProcessors()-1, 1);
    private final EngineMode mode;
    private final AtomicBoolean stop = new AtomicBoolean(false);
    private final AtomicLong attemptsCumulative = new AtomicLong(0);
    private final AtomicLong crackedIndex = new AtomicLong(-1);
    private long totalTime = 0;
    private final CandidateGenerator candidateGenerator;
    private final HashAlgorithm algorithm;
    private final String targetHex;
    private final int maxLength;
    private final AtomicBoolean finished = new AtomicBoolean(false);

    public Engine(EngineMode mode, String charset, HashAlgorithm algorithm, String targetHex, int maxCores, int maxLength) {
        this.mode = mode;
        this.candidateGenerator = new CandidateGenerator(charset);
        this.algorithm = algorithm;
        this.targetHex = targetHex;
        if(maxCores<AVAILABLE_PROCESSORS) {
            AVAILABLE_PROCESSORS = Math.max(maxCores,1);
        }
        this.maxLength = maxLength;
    }

    /**
     * Starts the engine in the appropriate mode.
     * Takes care of time calculation and setting up
     * the finished variable state.
     */
    public void start(){
        totalTime=System.currentTimeMillis();
        finished.set(false);

        switch (mode){
            case SEQUENTIAL -> startSequential();
            case PARALLEL -> startParallel();
            default -> throw new UnsupportedOperationException("Unsupported ENGINE mode.");
        }

        totalTime = System.currentTimeMillis()-totalTime;
        finished.set(true);
    }

    /**
     * Parallel solution first must distribute the work to all
     * available cores (determined on engine creation) - split
     * with division into equal chunks and then split the remainder
     * equally (among the first remainder workers -> count +1). Make
     * all the workers, start them and wait for them to finish.
     */
    private void startParallel() {
        int k = AVAILABLE_PROCESSORS;
        long total = candidateGenerator.totalSpace(maxLength);
        long baseChunk = total/k;
        long remainder = total%k;
        Thread[] cores = new Thread[k];
        for (int i = 0; i < k; i++) {
            long count = baseChunk + (i < remainder ? 1 : 0); // first `remainder` workers get one extra
            cores[i] = new Thread(new EngineCore(
                    i, count, k, stop, attemptsCumulative, crackedIndex,
                    algorithm, targetHex, candidateGenerator));
        }

        for (int i = 0; i < k; i++) {
            cores[i].start();
        }

        for (int i = 0; i < k; i++) {
            try {
                cores[i].join();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    /**
     * Sequential solution just creates a single EngineCore instance
     * but doesn't start it on a thread - only as a normal method. On
     * the thread it gets started on works like it isn't a runnable
     * interface - no overhead (granted it must be started on a separate
     * thread from the UI for the live updates to work).
     */
    private void startSequential(){
        EngineCore single = new EngineCore(0, candidateGenerator.totalSpace(maxLength), 1, stop,attemptsCumulative,crackedIndex,algorithm,targetHex,candidateGenerator);
        single.run();
    }


    public boolean isDone(){
        return finished.get();
    }
    public long getCrackedIndex(){
        return crackedIndex.get();
    }
    public long getCurrentAttempts(){
        return attemptsCumulative.get();
    }
    public long getTotalTime() {
        return totalTime;
    }
}

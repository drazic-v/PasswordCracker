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

    public void start(){
        switch (mode){
            case SEQUENTIAL -> startSequential();
            default -> throw new UnsupportedOperationException("Unsupported ENGINE mode.");
        }
    }

    private void startSequential(){
        EngineCore single = new EngineCore(0, candidateGenerator.totalSpace(maxLength),stop,attemptsCumulative,crackedIndex,algorithm,targetHex,candidateGenerator);
        long timeMillis = System.currentTimeMillis();
        single.run();
        timeMillis = System.currentTimeMillis()-timeMillis;
        totalTime = timeMillis;
        finished.set(true);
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

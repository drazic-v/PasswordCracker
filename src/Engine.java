import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class Engine {
    private int availableProcessors = Math.max(Runtime.getRuntime().availableProcessors()-1, 1);
    private final EngineMode mode;
    private final AtomicBoolean stop = new AtomicBoolean(false);
    private final AtomicLong attemptsCumulative = new AtomicLong(0);
    private final AtomicReference<String> crackedPassword = new AtomicReference<>(null);
    private final AtomicReference<Throwable> foundThrowable = new AtomicReference<>(null);
    private long totalTime = 0;
    private final CandidateGenerator candidateGenerator;
    private final WordlistCandidateGenerator dictionary;
    private final MaskCandidateGenerator maskGenerator;
    private final HashAlgorithm algorithm;
    private final String targetHex;
    private final int maxLength;
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final String charset;

    public Engine(EngineMode mode, String charset, HashAlgorithm algorithm, String targetHex, int maxCores, int maxLength, WordlistCandidateGenerator dictionary) {
        this.mode = mode;
        this.candidateGenerator = new CandidateGenerator(charset);
        this.dictionary = dictionary;
        this.algorithm = algorithm;
        this.targetHex = targetHex;
        if(maxCores< availableProcessors) {
            availableProcessors = Math.max(maxCores,1);
        }
        this.maxLength = maxLength;
        this.maskGenerator=null;
        this.charset=charset;
    }

    public Engine(EngineMode mode, String charset, HashAlgorithm algorithm, String targetHex, int maxCores, String mask) {
        this.mode = mode;
        this.candidateGenerator = new CandidateGenerator(charset);
        this.algorithm = algorithm;
        this.targetHex = targetHex;
        if(maxCores< availableProcessors) {
            availableProcessors = Math.max(maxCores,1);
        }
        this.dictionary=null;
        this.maskGenerator = new MaskCandidateGenerator(mask,charset);
        this.maxLength = mask.length();
        this.charset=charset;
    }

    public Engine(EngineMode mode, String charset, HashAlgorithm algorithm, String targetHex, int maxCores, int maxLength) {
        this.mode = mode;
        this.candidateGenerator = new CandidateGenerator(charset);
        this.algorithm = algorithm;
        this.targetHex = targetHex;
        if(maxCores< availableProcessors) {
            availableProcessors = Math.max(maxCores,1);
        }
        this.maxLength=maxLength;
        this.dictionary=null;
        this.maskGenerator = null;
        this.charset=charset;
    }

    /**
     * Starts the engine in the appropriate mode.
     * Takes care of time calculation and setting up
     * the finished variable state.
     */
    public void start(){
        totalTime=System.currentTimeMillis();
        finished.set(false);

        try {
            switch (mode){
                case SEQUENTIAL:
                    startSequential();
                    break;
                case PARALLEL:
                    startParallel();
                    break;
                case CUDA:
                    startCuda();
                    break;
                default:
                    throw new ValidationException("Unsupported ENGINE mode.");
            }
        }
        catch (Throwable t){
            foundThrowable.set(t);
        }
        finally {
            totalTime = System.currentTimeMillis()-totalTime;
            finished.set(true);
        }
    }


    private void startCuda() {
        if (maskGenerator != null)
            throw new RuntimeException("CUDA mode supports brute-force only (no mask).");

        try {
            // OS-aware binary name; path is relative to the working directory
            String exe = System.getProperty("os.name").toLowerCase().contains("win")
                    ? "cuda/crack.exe" : "cuda/crack";

            ProcessBuilder pb = new ProcessBuilder(
                    exe,
                    algorithm.name(),              // "MD5" / "SHA256" — matches crack.exe's arg
                    targetHex,
                    charset,
                    String.valueOf(maxLength));
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                output = reader.readLine();        // single result line
            }
            int exit = proc.waitFor();

            if (output == null || exit != 0)
                throw new RuntimeException("CUDA process failed (exit " + exit + "): " + output);

            String[] parts = output.trim().split("\\s+");
            switch (parts[0]) {
                case "FOUND":
                    crackedPassword.compareAndSet(null, parts[1]);
                    attemptsCumulative.set(Long.parseLong(parts[2]));
                    break;
                case "NOTFOUND":
                    attemptsCumulative.set(Long.parseLong(parts[1]));
                    break;
                default:                            // "ERROR ..." (e.g. SHA256 stub)
                    throw new RuntimeException("CUDA error: " + output);
            }
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("CUDA invocation failed: " + e.getMessage(), e);
        }
    }

    /**
     * Parallel solution first must distribute the work to all
     * available cores (determined on engine creation) - split
     * with division into equal chunks and then split the remainder
     * equally (among the first remainder workers -> count +1). Make
     * all the workers, start them and wait for them to finish.
     */
    private void startParallel() {
        int k = availableProcessors;
        long total = dictionary!=null ? dictionary.totalSpace(maxLength) : 0;
        long baseChunk = total/k;
        long remainder = total%k;
        if(maskGenerator==null) {
            configureWorkers(true, k, baseChunk, remainder);
            if (!stop.get()) {
                total = candidateGenerator.totalSpace(maxLength);
                baseChunk = total / k;
                remainder = total % k;
                configureWorkers(false, k, baseChunk, remainder);
            }
        }
        else{
            total=maskGenerator.totalSpace(maxLength);
            baseChunk=total/k;
            remainder=total%k;
            configureWorkers(false,k,baseChunk,remainder);
        }
    }

    /**
     * Helper method that starts up workers for both phases of computation
     * depending on an inputted boolean variable. Since contiguous slicing
     * doesn't really help with list of strings (negligible fixed gains)
     * stride remains for both (simpler solution that still works well).
     */
    private void configureWorkers(boolean dictPhase, int k, long baseChunk, long remainder){
        Thread[] cores = new Thread[k];
        for (int i = 0; i < k; i++) {
            long count = baseChunk + (i < remainder ? 1 : 0); // first `remainder` workers get one extra
            if(maskGenerator==null){
                if(dictPhase){
                    cores[i] = new Thread(new EngineCore(
                            i, count, k, stop, attemptsCumulative, crackedPassword,
                            algorithm, targetHex, dictionary));

                }
                else{
                    cores[i] = new Thread(new EngineCore(
                            i, count, k, stop, attemptsCumulative, crackedPassword,
                            algorithm, targetHex, candidateGenerator));
                }
            }
            else{
                cores[i] = new Thread(new EngineCore(
                        i, count, k, stop, attemptsCumulative, crackedPassword,
                        algorithm, targetHex, maskGenerator));
            }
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
        if(maskGenerator==null) {
            EngineCore single = new EngineCore(0, dictionary.totalSpace(maxLength), 1, stop, attemptsCumulative, crackedPassword, algorithm, targetHex, dictionary);
            single.run();
            if (!stop.get()) {
                single = new EngineCore(0, candidateGenerator.totalSpace(maxLength), 1, stop, attemptsCumulative, crackedPassword, algorithm, targetHex, candidateGenerator);
                single.run();
            }
        }
        else{
            EngineCore single = new EngineCore(0, maskGenerator.totalSpace(maxLength), 1, stop, attemptsCumulative, crackedPassword, algorithm, targetHex, maskGenerator);
            single.run();
        }
    }


    public boolean isDone(){
        return finished.get();
    }
    public String getCrackedPassword(){
        return crackedPassword.get();
    }
    public long getCurrentAttempts(){
        return attemptsCumulative.get();
    }
    public long getTotalTime() {
        return totalTime;
    }
    public long getTotalSpace(){
        long total = dictionary == null ? 0 : dictionary.totalSpace(maxLength);
        if(maskGenerator!=null)
            return total + maskGenerator.totalSpace(maxLength);
        else
            return total + candidateGenerator.totalSpace(maxLength);
    }

    public Throwable getFailure(){ return foundThrowable.get(); }
    public void cancelCompute(){stop.set(true);}
}

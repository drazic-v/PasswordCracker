public class CandidateGenerator implements ICandidateGenerator{
    private final String charset;
    private final int n;

    public CandidateGenerator(String charset) {
        if (charset == null || charset.isEmpty())
            throw new IllegalArgumentException("Charset must be non-empty.");
        this.charset = charset;
        this.n = charset.length();
    }

    /**
     * Maps a flat index to the i-th candidate over this charset.
     * Two stages: (1) peel off whole length-blocks (n, n^2, n^3, ...) to find the
     * word length and the offset within that block; (2) convert that offset to
     * characters by base-n digit extraction (the "odometer").
     */
    public String indexToCandidate(long i){
        if (i < 0)
            throw new IllegalArgumentException("Index must be >= 0.");

        //Stage 1: finding the candidates length
        int candidateLength = 1;
        long blockSize = n;
        while (i - blockSize >=0){
            i-=blockSize;
            blockSize*=n;
            candidateLength++;
        }

        StringBuilder candidate = new StringBuilder(candidateLength);
        for (int j = 0; j < candidateLength; j++) {
            candidate.insert(0, charset.charAt((int) (i % n)));
            i/=n;
        }
        return candidate.toString();
    }

    /** Inverse of indexToCandidate: the index a given word sits at. */
    public long stringToIndex(String word){
        int len = word.length();

        //First calculate the index of first word within this block
        long index = 0, blockSize = 1;
        for (int j = 0; j < len; j++) {
            index +=blockSize;
            blockSize*=n;
        }
        index--;//Remove extra added from first iteration

        //K-th string read from right to left is n^k * its position in the charset
        long offsetMultiplier = 1;
        for (int j = len-1; j >= 0; j--) {
            int d = charset.indexOf(word.charAt(j));
            if (d == -1)
                throw new IllegalArgumentException(
                        "Character '" + word.charAt(j) + "' is not in the charset.");
            index +=d*offsetMultiplier;
            offsetMultiplier*=n;
        }
        return index;
    }

    /** Total number of candidates of length 1...maxLen -> the progress-bar denominator. */
    public long totalSpace(int maxLen) {
        long space = 0, blockSize = n;
        for (int k = 0; k < maxLen; k++) {
            space += blockSize;
            blockSize *= n;
        }
        return space;
    }
}

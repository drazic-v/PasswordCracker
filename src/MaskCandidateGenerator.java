public class MaskCandidateGenerator implements ICandidateGenerator {
    private final Character PLACEHOLDER = '*';
    private final String charset;
    private final int n;
    private int lengthToGenerate = 0;
    private final CandidateGenerator candidateGenerator;
    private final char[] skeleton;
    private final long baseIndex;

    public MaskCandidateGenerator(String mask, String charset) {
        this.charset = charset;
        mask = mask.trim();
        if (charset.indexOf(PLACEHOLDER) != -1) {
            throw new IllegalArgumentException(
                    "The mask must not contain the placeholder character: " + PLACEHOLDER
            );
        }
        this.n = mask.length();
        this.skeleton = new char[n];
        for (int i = 0; i < n; i++) {
            char curr = mask.charAt(i);
            if(curr != PLACEHOLDER){
                skeleton[i]=curr;
            }
            else{
                skeleton[i]=PLACEHOLDER;
                lengthToGenerate++;
            }
        }
        this.candidateGenerator = new CandidateGenerator(charset);
        baseIndex = (lengthToGenerate == 0) ? 0 : minIndexOf(lengthToGenerate);
    }

    @Override
    public String indexToCandidate(long i)
    {
        if (lengthToGenerate == 0) return String.valueOf(skeleton);
        char[] copy = skeleton.clone();
        long index = baseIndex+i;
        String missingChars = candidateGenerator.indexToCandidate(index);
        int k = 0, m = 0;
        while (k < n && m < n){
            if(copy[m]==PLACEHOLDER){
                copy[m]=missingChars.charAt(k);
                k++;
                m++;
            }
            else{
                m++;
            }
        }

        return String.valueOf(copy);
    }

    @Override
    public long totalSpace(int maxLen) {
        if (lengthToGenerate == 0) return 1;            // fully-fixed mask: one candidate
        return minIndexOf(lengthToGenerate + 1) - minIndexOf(lengthToGenerate);
    }

    public long minIndexOf(int length){
        String first = "";
        for (int i = 0; i < length; i++) {
            first+=charset.charAt(0);
        }
        return candidateGenerator.stringToIndex(first);
    }
}

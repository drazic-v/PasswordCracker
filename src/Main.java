public class Main {
    static void main() {
        String azSmall= "abcdefghijklmnopqrstuvwxyz";
        CandidateGenerator cg = new CandidateGenerator(azSmall);
        System.out.println(cg.indexToCandidate(2000));
        System.out.println(cg.stringToIndex("bxy"));
    }
}

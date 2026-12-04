public class Main {
    static void main() {
        String azSmall= "abcdefghijklmnopqrstuvwxyz";
        CandidateGenerator cg = new CandidateGenerator(azSmall);
        System.out.println(cg.indexToCandidate(2000));
        System.out.println(cg.stringToIndex("bxy"));

        Hasher h1 = new Hasher("MD5", "5d41402abc4b2a76b9719d911017c592");
        System.out.println(h1.matches("hello"));
        System.out.println(h1.matches("world"));

        Hasher h2 = new Hasher("SHA-256", "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824");
        System.out.println(h2.matches("hello"));
        System.out.println(h2.matches("Hello"));
    }
}

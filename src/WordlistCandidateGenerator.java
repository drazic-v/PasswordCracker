import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

public class WordlistCandidateGenerator implements ICandidateGenerator{
    List<String> wordList;

    public WordlistCandidateGenerator(Path filePath){
        try {
            this.wordList = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ValidationException("File path: '" + filePath +"' could not be read as UTF-8 text");
        }
    }

    public WordlistCandidateGenerator(boolean utilizeBase){
       if(utilizeBase){
           try (InputStream input = getClass().getResourceAsStream("/dictionary.txt")){
               if (input == null) {
                   throw new IOException("Default word list not found!");
               }
               this.wordList=new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
           } catch (IOException e) {
               throw new ValidationException(e.getMessage());
           }
       }
       else {
           wordList= Collections.emptyList();
       }
    }

    @Override
    public String indexToCandidate(long i) {
        return wordList.get((int)i);
    }

    @Override
    public long totalSpace(int maxLen) {
        return wordList.size();
    }
}

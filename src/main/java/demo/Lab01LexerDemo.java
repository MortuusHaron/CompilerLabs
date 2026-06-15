package demo;

import com.compilerLabs.core.RandomProgramGenerator;
import com.compilerLabs.core.lexer.Lexer;
import com.compilerLabs.core.lexer.Token;

public class Lab01LexerDemo {
    public static void main(String[] args) {
        RandomProgramGenerator generator = new RandomProgramGenerator();
        String randomCode = generator.generate(10);

        System.out.println("=== GENERATED CODE ===");
        System.out.println(randomCode);
        System.out.println("======================\n");

        try {
            Lexer lexer = new Lexer(randomCode);
            for (Token token : lexer.tokenize()) {
                System.out.println(token);
            }
        } catch (Lexer.LexerException e) {
            System.err.println("Lexer error: " + e.getMessage());
        }
    }
}
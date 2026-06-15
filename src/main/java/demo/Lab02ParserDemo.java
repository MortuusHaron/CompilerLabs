package demo;

import com.compilerLabs.core.lexer.Lexer;
import com.compilerLabs.core.optimizer.AstOptimizer;
import com.compilerLabs.core.parser.Parser;
import com.compilerLabs.core.parser.ast.Statement;
import com.compilerLabs.core.semantic.SemanticAnalyzer;
import com.compilerLabs.core.interpreter.TreeInterpreter;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Lab02ParserDemo {
    public static void main(String[] args) {
        boolean running = true;
        Scanner scanner = new Scanner(System.in);

        while (running) {
            System.out.println("==================================================================");
            System.out.println("AUTOMATIC TEST SUITE (ENTERPRISE TEST STAND)");
            System.out.println("==================================================================");
            System.out.println("1 - Run semantic tests (Errors and Warnings)");
            System.out.println("2 - Run interpreter tests (Runtime execution)");
            System.out.println("3 - Run with optimizer");
            System.out.println("q - Quit");
            System.out.println("==================================================================");
            System.out.print("Choose mode: ");

            String choice = scanner.nextLine().trim().toLowerCase();

            if (choice.equals("q")) {
                running = false;
            } else if (choice.equals("1")) {
                runTestSuite(false, false);
            } else if (choice.equals("2")) {
                runTestSuite(true, false);
            } else if (choice.equals("3")) {
                runTestSuite(true, true);
            } else {
                System.out.println("Invalid input.");
            }

            System.out.println("\nPress Enter to continue...");
            scanner.nextLine();
        }
        scanner.close();
    }

    static void runTestSuite(boolean runInterpreter, boolean useOptimizer) {
        String modeName = runInterpreter ? (useOptimizer ? "INTERPRETER WITH OPTIMIZER" : "INTERPRETER (RUNTIME)") : "SEMANTIC (STATIC ANALYSIS)";
        System.out.println("\n=== RUNNING " + modeName + " TESTS ===\n");

        Path testsDir = Paths.get("tests");
        if (!Files.exists(testsDir)) {
            System.err.println("[ERROR] Tests directory not found: " + testsDir.toAbsolutePath());
            return;
        }

        try {
            List<Path> testFiles = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(testsDir, "*.txt")) {
                for (Path path : stream) {
                    testFiles.add(path);
                }
            }
            Collections.sort(testFiles);

            if (testFiles.isEmpty()) {
                System.out.println("No test files found in " + testsDir);
                return;
            }

            for (Path filePath : testFiles) {
                String fileName = filePath.getFileName().toString();

                if (runInterpreter && !fileName.toLowerCase().contains("interp")) continue;
                if (!runInterpreter && fileName.toLowerCase().contains("interp")) continue;

                System.out.println("\n> RUNNING TEST: " + fileName);
                System.out.println("--------------------------------------------------");

                String code = Files.readString(filePath);
                if (!runInterpreter) {
                    System.out.println(code.trim());
                }
                System.out.println("--------------------------------------------------");

                Lexer lexer = new Lexer(code);
                List<com.compilerLabs.core.lexer.Token> tokens = lexer.tokenize();

                Parser parser = new Parser(tokens);
                List<Statement> ast = parser.parse();

                if (!parser.getErrors().isEmpty()) {
                    System.out.println("PARSING ERRORS (Syntax):");
                    for (String err : parser.getErrors()) {
                        System.out.println("  - " + err);
                    }
                    continue;
                }

                // Оптимизация (если включена)
                if (useOptimizer) {
                    AstOptimizer optimizer = new AstOptimizer();
                    ast = optimizer.optimize(ast);
                    System.out.println("[Optimizer] AST optimized.");
                }

                SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
                semanticAnalyzer.analyze(ast);

                if (!runInterpreter) {
                    printSemanticResults(semanticAnalyzer);
                } else {
                    if (!semanticAnalyzer.getErrors().isEmpty()) {
                        System.err.println("Semantic analysis failed. Execution cancelled.");
                        for (String error : semanticAnalyzer.getErrors()) {
                            System.err.println("  - " + error);
                        }
                        continue;
                    }

                    System.out.println(">>> PROGRAM OUTPUT:");
                    TreeInterpreter interpreter = new TreeInterpreter();
                    interpreter.interpret(ast);
                }
            }

            System.out.println("\n=== TESTING COMPLETED ===");

        } catch (IOException | Lexer.LexerException e) {
            System.err.println("Error reading tests: " + e.getMessage());
        }
    }

    static void printSemanticResults(SemanticAnalyzer analyzer) {
        boolean hasIssues = false;

        if (!analyzer.getErrors().isEmpty()) {
            hasIssues = true;
            System.err.println("COMPILATION ERRORS:");
            for (String error : analyzer.getErrors()) {
                System.err.println("  - " + error);
            }
        }

        if (!analyzer.getWarnings().isEmpty()) {
            hasIssues = true;
            System.out.println("WARNINGS:");
            for (String warning : analyzer.getWarnings()) {
                System.out.println("  - " + warning);
            }
        }

        if (!hasIssues) {
            System.out.println("Semantic analysis successful! Code is clean.");
        }
    }
}
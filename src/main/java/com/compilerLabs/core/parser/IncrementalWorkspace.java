package com.compilerLabs.core.parser;

import com.compilerLabs.core.lexer.Lexer;
import com.compilerLabs.core.parser.ast.Statement;
import java.util.*;
import java.util.concurrent.*;
import java.security.MessageDigest;

public class IncrementalWorkspace {
    private final ConcurrentHashMap<String, BlockState> blocks = new ConcurrentHashMap<>();

    private static class BlockState {
        String textHash;
        List<Statement> astNodes = new ArrayList<>();
        List<String> errors = new ArrayList<>();
    }

    public CompletableFuture<Void> updateBlockAsync(String blockId, String newCode) {
        String newHash = computeHash(newCode);

        BlockState existing = blocks.get(blockId);
        if (existing != null && existing.textHash.equals(newHash)) {
            return CompletableFuture.completedFuture(null);
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                Lexer lexer = new Lexer(newCode);
                List<com.compilerlabs.core.lexer.Token> tokens = lexer.tokenize();

                Parser parser = new Parser(tokens);
                List<Statement> ast = parser.parse();

                BlockState state = new BlockState();
                state.textHash = newHash;
                state.astNodes = ast;
                state.errors = new ArrayList<>(parser.getErrors());
                blocks.put(blockId, state);
            } catch (Lexer.LexerException e) {
                BlockState state = new BlockState();
                state.textHash = newHash;
                state.astNodes = new ArrayList<>();
                state.errors = List.of(e.getMessage());
                blocks.put(blockId, state);
            }
            return null;
        });
    }

    public CompletableFuture<Void> updateMultipleBlocksAsync(Map<String, String> files) {
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (Map.Entry<String, String> entry : files.entrySet()) {
            futures.add(updateBlockAsync(entry.getKey(), entry.getValue()));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    public List<Statement> getFullAst() {
        List<Statement> fullAst = new ArrayList<>();
        for (BlockState state : blocks.values()) {
            fullAst.addAll(state.astNodes);
        }
        return fullAst;
    }

    public List<String> getAllErrors() {
        List<String> allErrors = new ArrayList<>();
        for (Map.Entry<String, BlockState> entry : blocks.entrySet()) {
            if (!entry.getValue().errors.isEmpty()) {
                allErrors.add("--- Errors in block " + entry.getKey() + " ---");
                allErrors.addAll(entry.getValue().errors);
            }
        }
        return allErrors;
    }

    private String computeHash(String input) {
        if (input == null || input.isEmpty()) return "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}
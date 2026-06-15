package com.compilerLabs.core.lexer;

import java.util.*;
import java.util.Map;

public class Lexer {
    private final String input;
    private int position = 0;
    private int line = 1;
    private int column = 1;

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();
    private static final Map<String, TokenType> OPERATORS = new HashMap<>();

    static {
        KEYWORDS.put("var", TokenType.VAR);
        KEYWORDS.put("print", TokenType.PRINT);
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("fun", TokenType.FUNC);
        KEYWORDS.put("return", TokenType.RETURN);
        KEYWORDS.put("true", TokenType.TRUE);
        KEYWORDS.put("false", TokenType.FALSE);

        OPERATORS.put("==", TokenType.EQEQ);
        OPERATORS.put("!=", TokenType.NEQ);
        OPERATORS.put("<=", TokenType.LTEQ);
        OPERATORS.put(">=", TokenType.GTEQ);
        OPERATORS.put("&&", TokenType.AND);
        OPERATORS.put("||", TokenType.OR);
        OPERATORS.put("+", TokenType.PLUS);
        OPERATORS.put("-", TokenType.MINUS);
        OPERATORS.put("*", TokenType.STAR);
        OPERATORS.put("/", TokenType.SLASH);
        OPERATORS.put("=", TokenType.EQ);
        OPERATORS.put("<", TokenType.LT);
        OPERATORS.put(">", TokenType.GT);
        OPERATORS.put("!", TokenType.EXCL);
        OPERATORS.put("(", TokenType.LPAREN);
        OPERATORS.put(")", TokenType.RPAREN);
        OPERATORS.put("{", TokenType.LBRACE);
        OPERATORS.put("}", TokenType.RBRACE);
        OPERATORS.put(";", TokenType.SEMICOLON);
        OPERATORS.put(",", TokenType.COMMA);
    }

    public Lexer(String input) {
        this.input = input == null ? "" : input;
    }

    public List<Token> tokenize() throws LexerException {
        List<Token> tokens = new ArrayList<>();
        while (position < input.length()) {
            char current = peek();

            if (Character.isWhitespace(current)) {
                next();
                continue;
            }

            if (Character.isDigit(current)) {
                tokens.add(readNumber());
                continue;
            }

            if (Character.isLetter(current)) {
                tokens.add(readWord());
                continue;
            }

            if (current == '"') {
                tokens.add(readString());
                continue;
            }

            tokens.add(readOperatorOrPunctuation());
        }

        tokens.add(new Token(TokenType.EOF, "\0", position, line, column));
        return tokens;
    }

    private Token readString() throws LexerException {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        next(); // съедаем "

        StringBuilder sb = new StringBuilder();
        while (peek() != '"' && peek() != '\0') {
            sb.append(next());
        }

        if (peek() == '\0') {
            throw new LexerException(String.format("Unterminated string starting at Line %d, Column %d", startLine, startCol));
        }

        next(); // съедаем "

        return new Token(TokenType.STRING, sb.toString(), startPos, startLine, startCol);
    }

    private Token readNumber() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        while (Character.isDigit(peek())) {
            next();
        }

        String text = input.substring(startPos, position);
        return new Token(TokenType.NUMBER, text, startPos, startLine, startCol);
    }

    private Token readWord() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        while (Character.isLetterOrDigit(peek())) {
            next();
        }

        String text = input.substring(startPos, position);
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.ID);
        return new Token(type, text, startPos, startLine, startCol);
    }

    private Token readOperatorOrPunctuation() throws LexerException {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        if (position + 1 < input.length()) {
            String twoChars = input.substring(position, position + 2);
            if (OPERATORS.containsKey(twoChars)) {
                next();
                next();
                return new Token(OPERATORS.get(twoChars), twoChars, startPos, startLine, startCol);
            }
        }

        String oneChar = input.substring(position, position + 1);
        if (OPERATORS.containsKey(oneChar)) {
            next();
            return new Token(OPERATORS.get(oneChar), oneChar, startPos, startLine, startCol);
        }

        throw new LexerException(String.format("Unexpected character '%c' at Line %d, Column %d", peek(), startLine, startCol));
    }

    private char peek() {
        return position >= input.length() ? '\0' : input.charAt(position);
    }

    private char next() {
        if (position >= input.length()) return '\0';
        char current = input.charAt(position++);
        if (current == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return current;
    }

    public static class LexerException extends Exception {
        public LexerException(String message) { super(message); }
    }
}
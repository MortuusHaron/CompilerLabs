package com.compilerLabs.core.lexer;

public enum TokenType {
    NUMBER, ID, STRING, VAR,
    PRINT, IF, ELSE, WHILE, FUNC, RETURN,
    PLUS, MINUS, STAR, SLASH,
    EQ, EQEQ, EXCL, NEQ,
    LT, GT, LTEQ, GTEQ,
    AND, OR,
    LPAREN, RPAREN, LBRACE, RBRACE,
    SEMICOLON, COMMA,
    TRUE, FALSE,  // для boolean литералов
    EOF
}

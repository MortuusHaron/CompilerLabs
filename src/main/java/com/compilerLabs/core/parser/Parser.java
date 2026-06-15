package com.compilerLabs.core.parser;

import com.compilerLabs.core.lexer.*;
import com.compilerLabs.core.parser.ast.*;
import com.compilerLabs.core.parser.ast.ExpressionsImpl.*;
import com.compilerLabs.core.parser.ast.StatementsImpl.*;
import java.util.*;

public class Parser {
    private final List<Token> tokens;
    private int position = 0;
    private final List<String> errors = new ArrayList<>();

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public List<String> getErrors() { return errors; }

    public List<Statement> parse() {
        List<Statement> statements = new ArrayList<>();
        while (!isAtEnd()) {
            try {
                statements.add(parseDeclaration());
            } catch (ParseException e) {
                synchronize();
            }
        }
        return statements;
    }

    private Statement parseDeclaration() {
        if (match(TokenType.FUNC)) return parseFunction();
        if (match(TokenType.VAR)) return parseVarDeclaration();
        return parseStatement();
    }

    private Statement parseFunction() {
        Token keyword = previous();
        Token name = consume(TokenType.ID, "Expected function name.");
        consume(TokenType.LPAREN, "Expected '(' after function name.");

        List<String> parameters = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                Token param = consume(TokenType.ID, "Expected parameter name.");
                parameters.add(param.getValue());
            } while (match(TokenType.COMMA));
        }
        consume(TokenType.RPAREN, "Expected ')' after parameters.");
        consume(TokenType.LBRACE, "Expected '{' before function body.");

        BlockStatement body = new BlockStatement(parseBlock(), keyword.getLine(), keyword.getColumn());
        return new FunctionStatement(name.getValue(), parameters, body, keyword.getLine(), keyword.getColumn());
    }

    private Statement parseVarDeclaration() {
        Token keyword = previous();
        Token name = consume(TokenType.ID, "Expected variable name.");
        Expression initializer = null;
        if (match(TokenType.EQ)) {
            initializer = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Expected ';' after variable declaration.");
        return new VarStatement(name.getValue(), initializer, keyword.getLine(), keyword.getColumn());
    }

    private Statement parseStatement() {
        if (match(TokenType.IF)) return parseIfStatement();
        if (match(TokenType.WHILE)) return parseWhileStatement();
        if (match(TokenType.PRINT)) return parsePrintStatement();
        if (match(TokenType.RETURN)) return parseReturnStatement();
        if (match(TokenType.LBRACE)) {
            Token brace = previous();
            return new BlockStatement(parseBlock(), brace.getLine(), brace.getColumn());
        }
        return parseExpressionStatement();
    }

    private Statement parseReturnStatement() {
        Token keyword = previous();
        Expression value = null;
        if (!check(TokenType.SEMICOLON)) {
            value = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Expected ';' after return.");
        return new ReturnStatement(value, keyword.getLine(), keyword.getColumn());
    }

    private Statement parseIfStatement() {
        Token keyword = previous();
        consume(TokenType.LPAREN, "Expected '(' after 'if'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after if condition.");
        Statement thenBranch = parseStatement();
        Statement elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = parseStatement();
        }
        return new IfStatement(condition, thenBranch, elseBranch, keyword.getLine(), keyword.getColumn());
    }

    private Statement parseWhileStatement() {
        Token keyword = previous();
        consume(TokenType.LPAREN, "Expected '(' after 'while'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Expected ')' after while condition.");
        Statement body = parseStatement();
        return new WhileStatement(condition, body, keyword.getLine(), keyword.getColumn());
    }

    private Statement parsePrintStatement() {
        Token keyword = previous();
        Expression value = parseExpression();
        consume(TokenType.SEMICOLON, "Expected ';' after value.");
        return new PrintStatement(value, keyword.getLine(), keyword.getColumn());
    }

    private Statement parseExpressionStatement() {
        Expression expr = parseExpression();
        Token prev = previous();
        consume(TokenType.SEMICOLON, "Expected ';' after expression.");
        return new ExpressionStatement(expr, prev.getLine(), prev.getColumn());
    }

    private List<Statement> parseBlock() {
        List<Statement> statements = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            statements.add(parseDeclaration());
        }
        consume(TokenType.RBRACE, "Expected '}' after block.");
        return statements;
    }

    private Expression parseExpression() {
        return parseAssignment();
    }

    private Expression parseAssignment() {
        Expression expr = parseLogicalOr();
        if (match(TokenType.EQ)) {
            Token equals = previous();
            Expression value = parseAssignment();
            if (expr instanceof VariableExpression varExpr) {
                return new AssignExpression(varExpr.getName(), value, equals.getLine(), equals.getColumn());
            }
            error(equals, "Invalid assignment target.");
            throw new ParseException();
        }
        return expr;
    }

    private Expression parseLogicalOr() {
        Expression expr = parseLogicalAnd();
        while (match(TokenType.OR)) {
            Token op = previous();
            Expression right = parseLogicalAnd();
            expr = new BinaryExpression(expr, op.getType(), right, op.getLine(), op.getColumn());
        }
        return expr;
    }

    private Expression parseLogicalAnd() {
        Expression expr = parseEquality();
        while (match(TokenType.AND)) {
            Token op = previous();
            Expression right = parseEquality();
            expr = new BinaryExpression(expr, op.getType(), right, op.getLine(), op.getColumn());
        }
        return expr;
    }

    private Expression parseEquality() {
        Expression expr = parseComparison();
        while (match(TokenType.EQEQ, TokenType.NEQ)) {
            Token op = previous();
            Expression right = parseComparison();
            expr = new BinaryExpression(expr, op.getType(), right, op.getLine(), op.getColumn());
        }
        return expr;
    }

    private Expression parseComparison() {
        Expression expr = parseTerm();
        while (match(TokenType.LT, TokenType.LTEQ, TokenType.GT, TokenType.GTEQ)) {
            Token op = previous();
            Expression right = parseTerm();
            expr = new BinaryExpression(expr, op.getType(), right, op.getLine(), op.getColumn());
        }
        return expr;
    }

    private Expression parseTerm() {
        Expression expr = parseFactor();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            Token op = previous();
            Expression right = parseFactor();
            expr = new BinaryExpression(expr, op.getType(), right, op.getLine(), op.getColumn());
        }
        return expr;
    }

    private Expression parseFactor() {
        Expression expr = parseUnary();
        while (match(TokenType.STAR, TokenType.SLASH)) {
            Token op = previous();
            Expression right = parseUnary();
            expr = new BinaryExpression(expr, op.getType(), right, op.getLine(), op.getColumn());
        }
        return expr;
    }

    private Expression parseUnary() {
        if (match(TokenType.EXCL, TokenType.MINUS)) {
            Token op = previous();
            Expression right = parseUnary();
            return new UnaryExpression(op.getType(), right, op.getLine(), op.getColumn());
        }
        return parseCall();
    }

    private Expression parseCall() {
        Expression expr = parsePrimary();
        while (true) {
            if (match(TokenType.LPAREN)) {
                List<Expression> args = new ArrayList<>();
                if (!check(TokenType.RPAREN)) {
                    do {
                        args.add(parseExpression());
                    } while (match(TokenType.COMMA));
                }
                Token paren = consume(TokenType.RPAREN, "Expected ')' after arguments.");
                if (expr instanceof VariableExpression varExpr) {
                    expr = new CallExpression(varExpr.getName(), args, paren.getLine(), paren.getColumn());
                } else {
                    error(paren, "Expected function name before '('");
                    throw new ParseException();
                }
            } else {
                break;
            }
        }
        return expr;
    }

    private Expression parsePrimary() {
        if (match(TokenType.NUMBER)) {
            Token token = previous();
            double value = Double.parseDouble(token.getValue());
            return new NumberExpression(value, token.getLine(), token.getColumn());
        }
        if (match(TokenType.STRING)) {
            Token token = previous();
            return new StringExpression(token.getValue(), token.getLine(), token.getColumn());
        }
        if (match(TokenType.TRUE)) {
            Token token = previous();
            return new BooleanExpression(true, token.getLine(), token.getColumn());
        }
        if (match(TokenType.FALSE)) {
            Token token = previous();
            return new BooleanExpression(false, token.getLine(), token.getColumn());
        }
        if (match(TokenType.ID)) {
            Token token = previous();
            return new VariableExpression(token.getValue(), token.getLine(), token.getColumn());
        }
        if (match(TokenType.LPAREN)) {
            Expression expr = parseExpression();
            consume(TokenType.RPAREN, "Expected ')' after expression.");
            return expr;
        }
        error(peek(), "Expected expression.");
        throw new ParseException();
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(TokenType type) {
        return !isAtEnd() && peek().getType() == type;
    }

    private Token advance() {
        if (!isAtEnd()) position++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token previous() {
        return tokens.get(position - 1);
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        error(peek(), message);
        throw new ParseException();
    }

    private void error(Token token, String message) {
        errors.add(String.format("[Parser Error] Line %d, Col %d: %s", token.getLine(), token.getColumn(), message));
    }

    private void synchronize() {
        advance();
        while (!isAtEnd()) {
            if (previous().getType() == TokenType.SEMICOLON) return;
            switch (peek().getType()) {
                case VAR:
                case PRINT:
                case IF:
                case WHILE:
                case FUNC:
                case RETURN:
                    return;
                default:
                    advance();
            }
        }
    }

    public static class ParseException extends RuntimeException {}
}
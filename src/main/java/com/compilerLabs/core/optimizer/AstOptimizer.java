package com.compilerLabs.core.optimizer;

import com.compilerLabs.core.lexer.TokenType;
import com.compilerLabs.core.parser.ast.*;
import com.compilerLabs.core.parser.ast.ExpressionsImpl.*;
import com.compilerLabs.core.parser.ast.StatementsImpl.*;
import java.util.*;

public class AstOptimizer {

    public List<Statement> optimize(List<Statement> statements) {
        List<Statement> optimized = new ArrayList<>();
        for (Statement stmt : statements) {
            Statement optStmt = optimizeStatement(stmt);
            if (optStmt != null) {
                optimized.add(optStmt);
            }
        }
        return optimized;
    }

    private Statement optimizeStatement(Statement stmt) {
        if (stmt == null) return null;

        if (stmt instanceof IfStatement) {
            return optimizeIfStatement((IfStatement) stmt);
        } else if (stmt instanceof BlockStatement) {
            return optimizeBlockStatement((BlockStatement) stmt);
        } else if (stmt instanceof WhileStatement) {
            return optimizeWhileStatement((WhileStatement) stmt);
        } else if (stmt instanceof ExpressionStatement) {
            ExpressionStatement exprStmt = (ExpressionStatement) stmt;
            Expression optimizedExpr = optimizeExpression(exprStmt.getExpression());
            if (optimizedExpr != null) {
                return new ExpressionStatement(optimizedExpr, stmt.getLine(), stmt.getColumn());
            }
            return null;
        } else if (stmt instanceof VarStatement) {
            VarStatement varStmt = (VarStatement) stmt;
            if (varStmt.getInitializer() != null) {
                Expression optimizedInit = optimizeExpression(varStmt.getInitializer());
                return new VarStatement(varStmt.getName(), optimizedInit, stmt.getLine(), stmt.getColumn());
            }
            return stmt;
        } else if (stmt instanceof PrintStatement) {
            PrintStatement printStmt = (PrintStatement) stmt;
            Expression optimizedExpr = optimizeExpression(printStmt.getExpression());
            return new PrintStatement(optimizedExpr, stmt.getLine(), stmt.getColumn());
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement returnStmt = (ReturnStatement) stmt;
            if (returnStmt.getValue() != null) {
                Expression optimizedValue = optimizeExpression(returnStmt.getValue());
                return new ReturnStatement(optimizedValue, stmt.getLine(), stmt.getColumn());
            }
            return stmt;
        }

        return stmt;
    }

    private Statement optimizeIfStatement(IfStatement ifStmt) {
        Expression optimizedCond = optimizeExpression(ifStmt.getCondition());

        // Dead Code Elimination
        if (optimizedCond instanceof BooleanExpression boolExpr) {
            if (boolExpr.getValue()) {
                // условие всегда true — берём thenBranch
                return optimizeStatement(ifStmt.getThenBranch());
            } else {
                // условие всегда false — берём elseBranch (если есть)
                if (ifStmt.getElseBranch() != null) {
                    return optimizeStatement(ifStmt.getElseBranch());
                }
                return null; // целый if удаляется
            }
        }

        Statement optimizedThen = optimizeStatement(ifStmt.getThenBranch());
        Statement optimizedElse = ifStmt.getElseBranch() != null ? optimizeStatement(ifStmt.getElseBranch()) : null;

        return new IfStatement(optimizedCond, optimizedThen, optimizedElse, ifStmt.getLine(), ifStmt.getColumn());
    }

    private Statement optimizeWhileStatement(WhileStatement whileStmt) {
        Expression optimizedCond = optimizeExpression(whileStmt.getCondition());

        // Dead Code Elimination: если условие всегда false, удаляем весь while
        if (optimizedCond instanceof BooleanExpression boolExpr && !boolExpr.getValue()) {
            return null;
        }

        Statement optimizedBody = optimizeStatement(whileStmt.getBody());
        return new WhileStatement(optimizedCond, optimizedBody, whileStmt.getLine(), whileStmt.getColumn());
    }

    private Statement optimizeBlockStatement(BlockStatement blockStmt) {
        List<Statement> optimizedStatements = new ArrayList<>();
        for (Statement stmt : blockStmt.getStatements()) {
            Statement optStmt = optimizeStatement(stmt);
            if (optStmt != null) {
                optimizedStatements.add(optStmt);
            }
        }
        return new BlockStatement(optimizedStatements, blockStmt.getLine(), blockStmt.getColumn());
    }

    private Expression optimizeExpression(Expression expr) {
        if (expr == null) return null;

        if (expr instanceof BinaryExpression) {
            return optimizeBinaryExpression((BinaryExpression) expr);
        } else if (expr instanceof UnaryExpression) {
            return optimizeUnaryExpression((UnaryExpression) expr);
        } else if (expr instanceof NumberExpression) {
            return expr; // константы не меняем
        } else if (expr instanceof StringExpression) {
            return expr;
        } else if (expr instanceof BooleanExpression) {
            return expr;
        }

        return expr;
    }

    private Expression optimizeBinaryExpression(BinaryExpression bin) {
        Expression left = optimizeExpression(bin.getLeft());
        Expression right = optimizeExpression(bin.getRight());

        // Constant Folding: если оба операнда — числа
        if (left instanceof NumberExpression numL && right instanceof NumberExpression numR) {
            double result;
            switch (bin.getOperator()) {
                case PLUS:
                    result = numL.getValue() + numR.getValue();
                    break;
                case MINUS:
                    result = numL.getValue() - numR.getValue();
                    break;
                case STAR:
                    result = numL.getValue() * numR.getValue();
                    break;
                case SLASH:
                    if (numR.getValue() == 0) return bin; // нельзя сворачивать деление на ноль
                    result = numL.getValue() / numR.getValue();
                    break;
                default:
                    return new BinaryExpression(left, bin.getOperator(), right, bin.getLine(), bin.getColumn());
            }
            return new NumberExpression(result, bin.getLine(), bin.getColumn());
        }

        // Constant Folding: если оба операнда — строки
        if (left instanceof StringExpression strL && right instanceof StringExpression strR && bin.getOperator() == TokenType.PLUS) {
            return new StringExpression(strL.getValue() + strR.getValue(), bin.getLine(), bin.getColumn());
        }

        // Constant Folding: логические операции с булевыми константами
        if (left instanceof BooleanExpression boolL && right instanceof BooleanExpression boolR) {
            boolean result;
            switch (bin.getOperator()) {
                case AND:
                    result = boolL.getValue() && boolR.getValue();
                    break;
                case OR:
                    result = boolL.getValue() || boolR.getValue();
                    break;
                case EQEQ:
                    result = boolL.getValue() == boolR.getValue();
                    break;
                case NEQ:
                    result = boolL.getValue() != boolR.getValue();
                    break;
                default:
                    return new BinaryExpression(left, bin.getOperator(), right, bin.getLine(), bin.getColumn());
            }
            return new BooleanExpression(result, bin.getLine(), bin.getColumn());
        }

        return new BinaryExpression(left, bin.getOperator(), right, bin.getLine(), bin.getColumn());
    }

    private Expression optimizeUnaryExpression(UnaryExpression un) {
        Expression right = optimizeExpression(un.getRight());

        // Constant Folding для унарных операций
        if (right instanceof NumberExpression num && un.getOperator() == TokenType.MINUS) {
            return new NumberExpression(-num.getValue(), un.getLine(), un.getColumn());
        }

        if (right instanceof BooleanExpression bool && un.getOperator() == TokenType.EXCL) {
            return new BooleanExpression(!bool.getValue(), un.getLine(), un.getColumn());
        }

        return new UnaryExpression(un.getOperator(), right, un.getLine(), un.getColumn());
    }
}
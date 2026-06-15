package com.compilerLabs.core.interpreter;

import com.compilerLabs.core.lexer.TokenType;
import com.compilerLabs.core.parser.ast.*;
import com.compilerLabs.core.parser.ast.ExpressionsImpl.*;
import com.compilerLabs.core.parser.ast.StatementsImpl.*;
import java.util.*;

public class TreeInterpreter {
    private RuntimeEnvironment environment = new RuntimeEnvironment();

    public void interpret(List<Statement> statements) {
        try {
            for (Statement statement : statements) {
                execute(statement);
            }
        } catch (RuntimeException ex) {
            System.err.println("[CRITICAL RUNTIME ERROR]: " + ex.getMessage());
        }
    }

    private void execute(Statement stmt) {
        if (stmt instanceof PrintStatement) {
            PrintStatement p = (PrintStatement) stmt;
            Object value = evaluate(p.getExpression());
            System.out.println(value);
        } else if (stmt instanceof VarStatement) {
            VarStatement v = (VarStatement) stmt;
            Object initValue = null;
            if (v.getInitializer() != null) {
                initValue = evaluate(v.getInitializer());
            }
            environment.define(v.getName(), initValue);
        } else if (stmt instanceof ExpressionStatement) {
            ExpressionStatement e = (ExpressionStatement) stmt;
            evaluate(e.getExpression());
        } else if (stmt instanceof BlockStatement) {
            BlockStatement b = (BlockStatement) stmt;
            RuntimeEnvironment previousEnv = environment;
            environment = environment.createChild();
            try {
                for (Statement innerStmt : b.getStatements()) {
                    execute(innerStmt);
                }
            } finally {
                environment = previousEnv;
            }
        } else if (stmt instanceof IfStatement) {
            IfStatement i = (IfStatement) stmt;
            if (isTruthy(evaluate(i.getCondition()))) {
                execute(i.getThenBranch());
            } else if (i.getElseBranch() != null) {
                execute(i.getElseBranch());
            }
        } else if (stmt instanceof WhileStatement) {
            WhileStatement w = (WhileStatement) stmt;
            while (isTruthy(evaluate(w.getCondition()))) {
                execute(w.getBody());
            }
        } else if (stmt instanceof FunctionStatement) {
            FunctionStatement f = (FunctionStatement) stmt;
            environment.defineFunction(f.getName(), f);
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement r = (ReturnStatement) stmt;
            Object returnValue = null;
            if (r.getValue() != null) {
                returnValue = evaluate(r.getValue());
            }
            throw new ReturnException(returnValue);
        } else {
            throw new RuntimeException("Unknown statement: " + stmt.getClass().getSimpleName());
        }
    }

    private Object evaluate(Expression expr) {
        if (expr instanceof NumberExpression) {
            NumberExpression n = (NumberExpression) expr;
            return n.getValue();
        } else if (expr instanceof StringExpression) {
            StringExpression s = (StringExpression) expr;
            return s.getValue();
        } else if (expr instanceof BooleanExpression) {
            BooleanExpression b = (BooleanExpression) expr;
            return b.getValue();
        } else if (expr instanceof VariableExpression) {
            VariableExpression v = (VariableExpression) expr;
            return environment.get(v.getName());
        } else if (expr instanceof AssignExpression) {
            AssignExpression a = (AssignExpression) expr;
            Object val = evaluate(a.getValue());
            environment.assign(a.getName(), val);
            return val;
        } else if (expr instanceof BinaryExpression) {
            BinaryExpression b = (BinaryExpression) expr;

            // Ленивые вычисления для && и ||
            if (b.getOperator() == TokenType.OR) {
                Object left = evaluate(b.getLeft());
                if (isTruthy(left)) return true;
                return isTruthy(evaluate(b.getRight()));
            }
            if (b.getOperator() == TokenType.AND) {
                Object left = evaluate(b.getLeft());
                if (!isTruthy(left)) return false;
                return isTruthy(evaluate(b.getRight()));
            }

            Object left = evaluate(b.getLeft());
            Object right = evaluate(b.getRight());

            switch (b.getOperator()) {
                case MINUS:
                    return (double) left - (double) right;
                case SLASH:
                    if ((double) right == 0) throw new RuntimeException("Division by zero!");
                    return (double) left / (double) right;
                case STAR:
                    return (double) left * (double) right;
                case PLUS:
                    if (left instanceof Double && right instanceof Double) {
                        return (double) left + (double) right;
                    }
                    return left.toString() + right.toString(); // конкатенация
                case GT:
                    return (double) left > (double) right;
                case GTEQ:
                    return (double) left >= (double) right;
                case LT:
                    return (double) left < (double) right;
                case LTEQ:
                    return (double) left <= (double) right;
                case EQEQ:
                    return isEqual(left, right);
                case NEQ:
                    return !isEqual(left, right);
                default:
                    throw new RuntimeException("Unknown binary operator: " + b.getOperator());
            }
        } else if (expr instanceof UnaryExpression) {
            UnaryExpression u = (UnaryExpression) expr;
            Object right = evaluate(u.getRight());
            if (u.getOperator() == TokenType.MINUS) {
                return -(double) right;
            }
            if (u.getOperator() == TokenType.EXCL) {
                return !isTruthy(right);
            }
            return right;
        } else if (expr instanceof CallExpression) {
            CallExpression call = (CallExpression) expr;
            FunctionStatement functionDecl = environment.getFunction(call.getCalleeName());

            List<Object> args = new ArrayList<>();
            for (Expression argExpr : call.getArguments()) {
                args.add(evaluate(argExpr));
            }

            RuntimeEnvironment callEnv = environment.createChild();
            for (int i = 0; i < functionDecl.getParameters().size(); i++) {
                String paramName = functionDecl.getParameters().get(i);
                Object argValue = i < args.size() ? args.get(i) : null;
                callEnv.define(paramName, argValue);
            }

            RuntimeEnvironment previousEnv = environment;
            environment = callEnv;
            try {
                for (Statement stmt : functionDecl.getBody().getStatements()) {
                    execute(stmt);
                }
            } catch (ReturnException ret) {
                return ret.getValue();
            } finally {
                environment = previousEnv;
            }
            return null;
        }
        throw new RuntimeException("Unknown expression: " + expr.getClass().getSimpleName());
    }

    private boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (boolean) obj;
        return true; // всё, что не null и не false — true
    }

    private boolean isEqual(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null) return false;
        return a.equals(b);
    }
}
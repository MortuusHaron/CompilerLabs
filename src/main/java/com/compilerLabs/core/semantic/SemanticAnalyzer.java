package com.compilerLabs.core.semantic;

import com.compilerLabs.core.lexer.TokenType;
import com.compilerLabs.core.parser.ast.*;
import com.compilerLabs.core.parser.ast.ExpressionsImpl.*;
import com.compilerLabs.core.parser.ast.StatementsImpl.*;
import java.util.*;

public class SemanticAnalyzer {
    private SemanticEnvironment environment = new SemanticEnvironment();
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    public List<String> getErrors() { return errors; }
    public List<String> getWarnings() { return warnings; }

    public void analyze(List<Statement> statements) {
        for (Statement statement : statements) {
            visitStatement(statement);
        }
        checkUnusedVariables();
        checkUnusedFunctions();
    }

    private void visitStatement(Statement statement) {
        if (statement instanceof VarStatement) {
            analyzeVarStatement((VarStatement) statement);
        } else if (statement instanceof PrintStatement) {
            analyzePrintStatement((PrintStatement) statement);
        } else if (statement instanceof ExpressionStatement) {
            analyzeExpressionStatement((ExpressionStatement) statement);
        } else if (statement instanceof BlockStatement) {
            analyzeBlockStatement((BlockStatement) statement);
        } else if (statement instanceof IfStatement) {
            analyzeIfStatement((IfStatement) statement);
        } else if (statement instanceof WhileStatement) {
            analyzeWhileStatement((WhileStatement) statement);
        } else if (statement instanceof FunctionStatement) {
            analyzeFunctionStatement((FunctionStatement) statement);
        } else if (statement instanceof ReturnStatement) {
            analyzeReturnStatement((ReturnStatement) statement);
        } else {
            errors.add(String.format("[%d:%d] Unsupported statement: %s",
                    statement.getLine(), statement.getColumn(), statement.getClass().getSimpleName()));
        }
    }

    private void analyzeReturnStatement(ReturnStatement stmt) {
        if (stmt.getValue() != null) {
            visitExpression(stmt.getValue());
        }
    }

    private void analyzeFunctionStatement(FunctionStatement stmt) {
        if (!environment.defineFunction(stmt.getName(), stmt.getParameters().size())) {
            errors.add(String.format("[%d:%d] Function '%s' already declared in this scope.",
                    stmt.getLine(), stmt.getColumn(), stmt.getName()));
            return;
        }

        SemanticEnvironment previousEnv = environment;
        environment = new SemanticEnvironment(previousEnv);

        for (String param : stmt.getParameters()) {
            if (!environment.defineVariable(param, true, DataType.Unknown)) {
                errors.add(String.format("[%d:%d] Parameter '%s' already declared in function '%s'.",
                        stmt.getLine(), stmt.getColumn(), param, stmt.getName()));
            }
        }

        for (Statement innerStmt : stmt.getBody().getStatements()) {
            visitStatement(innerStmt);
        }

        checkUnusedVariables();
        environment = previousEnv;
    }

    private DataType analyzeFunctionCallExpression(CallExpression expr) {
        SymbolInfo symbol = environment.getFunction(expr.getCalleeName());

        if (symbol == null) {
            errors.add(String.format("[%d:%d] Call to undefined function '%s'.",
                    expr.getLine(), expr.getColumn(), expr.getCalleeName()));
            return DataType.Unknown;
        }

        symbol.setUsed(true);

        if (expr.getArguments().size() != symbol.getArity()) {
            errors.add(String.format("[%d:%d] Wrong number of arguments for function '%s'. Expected: %d, got: %d.",
                    expr.getLine(), expr.getColumn(), expr.getCalleeName(), symbol.getArity(), expr.getArguments().size()));
        }

        for (Expression arg : expr.getArguments()) {
            visitExpression(arg);
        }

        return DataType.Unknown;
    }

    private void analyzeVarStatement(VarStatement stmt) {
        DataType initType = DataType.Unknown;
        if (stmt.getInitializer() != null) {
            initType = visitExpression(stmt.getInitializer());
        }
        if (!environment.defineVariable(stmt.getName(), stmt.getInitializer() != null, initType)) {
            errors.add(String.format("[%d:%d] Variable '%s' already declared in this scope.",
                    stmt.getLine(), stmt.getColumn(), stmt.getName()));
        }
    }

    private void analyzePrintStatement(PrintStatement stmt) {
        visitExpression(stmt.getExpression());
    }

    private void analyzeExpressionStatement(ExpressionStatement stmt) {
        visitExpression(stmt.getExpression());
    }

    private void analyzeBlockStatement(BlockStatement stmt) {
        SemanticEnvironment previousEnv = environment;
        environment = new SemanticEnvironment(previousEnv);

        for (Statement innerStmt : stmt.getStatements()) {
            visitStatement(innerStmt);
        }

        checkUnusedVariables();
        environment = previousEnv;
    }

    private void analyzeIfStatement(IfStatement stmt) {
        DataType conditionType = visitExpression(stmt.getCondition());

        if (conditionType != DataType.Bool && conditionType != DataType.Unknown) {
            errors.add(String.format("[%d:%d] 'if' condition must be boolean expression, got: %s.",
                    stmt.getLine(), stmt.getColumn(), conditionType));
        }

        if (isAlwaysFalse(stmt.getCondition())) {
            warnings.add(String.format("[%d:%d] Dead code detected: 'then' branch will never execute.",
                    stmt.getLine(), stmt.getColumn()));
        }

        visitStatement(stmt.getThenBranch());
        if (stmt.getElseBranch() != null) {
            visitStatement(stmt.getElseBranch());
        }
    }

    private void analyzeWhileStatement(WhileStatement stmt) {
        DataType conditionType = visitExpression(stmt.getCondition());

        if (conditionType != DataType.Bool && conditionType != DataType.Unknown) {
            errors.add(String.format("[%d:%d] 'while' condition must be boolean expression, got: %s.",
                    stmt.getLine(), stmt.getColumn(), conditionType));
        }

        if (isAlwaysFalse(stmt.getCondition())) {
            warnings.add(String.format("[%d:%d] Dead code detected: 'while' body will never execute.",
                    stmt.getLine(), stmt.getColumn()));
        }

        visitStatement(stmt.getBody());
    }

    private void checkUnusedVariables() {
        for (SymbolInfo symbol : environment.getLocalVariables()) {
            if (!symbol.isUsed()) {
                warnings.add(String.format("[Semantic Warning] Variable '%s' is declared but never used.", symbol.getName()));
            }
        }
    }

    private void checkUnusedFunctions() {
        for (SymbolInfo symbol : environment.getLocalFunctions()) {
            if (!symbol.isUsed()) {
                warnings.add(String.format("[Semantic Warning] Function '%s' is declared but never called.", symbol.getName()));
            }
        }
    }

    public DataType visitExpression(Expression expression) {
        if (expression instanceof NumberExpression) {
            return DataType.Number;
        } else if (expression instanceof StringExpression) {
            return DataType.String;
        } else if (expression instanceof BooleanExpression) {
            return DataType.Bool;
        } else if (expression instanceof VariableExpression) {
            return analyzeVariableExpression((VariableExpression) expression);
        } else if (expression instanceof AssignExpression) {
            return analyzeAssignExpression((AssignExpression) expression);
        } else if (expression instanceof BinaryExpression) {
            return analyzeBinaryExpression((BinaryExpression) expression);
        } else if (expression instanceof UnaryExpression) {
            return analyzeUnaryExpression((UnaryExpression) expression);
        } else if (expression instanceof CallExpression) {
            return analyzeFunctionCallExpression((CallExpression) expression);
        } else {
            errors.add(String.format("[%d:%d] Unsupported expression: %s",
                    expression.getLine(), expression.getColumn(), expression.getClass().getSimpleName()));
            return DataType.Unknown;
        }
    }

    private DataType analyzeVariableExpression(VariableExpression expr) {
        SymbolInfo symbol = environment.getVariable(expr.getName());
        if (symbol == null) {
            errors.add(String.format("[%d:%d] Use of undeclared variable '%s'.",
                    expr.getLine(), expr.getColumn(), expr.getName()));
            return DataType.Unknown;
        }

        symbol.setUsed(true);

        if (!symbol.isInitialized()) {
            errors.add(String.format("[%d:%d] Use of uninitialized variable '%s'.",
                    expr.getLine(), expr.getColumn(), expr.getName()));
        }

        return symbol.getType();
    }

    private DataType analyzeAssignExpression(AssignExpression expr) {
        DataType valueType = visitExpression(expr.getValue());
        SymbolInfo symbol = environment.getVariable(expr.getName());

        if (symbol == null) {
            errors.add(String.format("[%d:%d] Assignment to undeclared variable '%s'.",
                    expr.getLine(), expr.getColumn(), expr.getName()));
            return valueType;
        }

        symbol.setInitialized(true);

        if (symbol.getType() != DataType.Unknown && valueType != DataType.Unknown && symbol.getType() != valueType) {
            errors.add(String.format("[%d:%d] Type mismatch: cannot assign %s to variable '%s' (expected %s).",
                    expr.getLine(), expr.getColumn(), valueType, expr.getName(), symbol.getType()));
        } else if (symbol.getType() == DataType.Unknown && valueType != DataType.Unknown) {
            symbol.setType(valueType);
        }

        return symbol.getType();
    }

    private DataType analyzeBinaryExpression(BinaryExpression expr) {
        DataType leftType = visitExpression(expr.getLeft());
        DataType rightType = visitExpression(expr.getRight());

        if (leftType == DataType.Unknown || rightType == DataType.Unknown) {
            return DataType.Unknown;
        }

        TokenType op = expr.getOperator();

        if (op == TokenType.PLUS) {
            if (leftType == DataType.String || rightType == DataType.String) {
                return DataType.String; // конкатенация
            }
            if (leftType == DataType.Number && rightType == DataType.Number) {
                return DataType.Number;
            }
            errors.add(String.format("[%d:%d] Cannot apply '+' to %s and %s.",
                    expr.getLine(), expr.getColumn(), leftType, rightType));
            return DataType.Unknown;
        }

        if (op == TokenType.MINUS || op == TokenType.STAR || op == TokenType.SLASH) {
            if (leftType == DataType.Number && rightType == DataType.Number) {
                return DataType.Number;
            }
            errors.add(String.format("[%d:%d] Operator '%s' works only with numbers. Got: %s and %s.",
                    expr.getLine(), expr.getColumn(), op, leftType, rightType));
            return DataType.Unknown;
        }

        if (op == TokenType.LT || op == TokenType.GT || op == TokenType.LTEQ || op == TokenType.GTEQ) {
            if (leftType == DataType.Number && rightType == DataType.Number) {
                return DataType.Bool;
            }
            errors.add(String.format("[%d:%d] Comparison operators work only with numbers. Got: %s and %s.",
                    expr.getLine(), expr.getColumn(), leftType, rightType));
            return DataType.Unknown;
        }

        if (op == TokenType.EQEQ || op == TokenType.NEQ) {
            if (leftType != rightType && leftType != DataType.Unknown && rightType != DataType.Unknown) {
                warnings.add(String.format("[%d:%d] Comparing different types (%s and %s) will always be false/true.",
                        expr.getLine(), expr.getColumn(), leftType, rightType));
            }
            return DataType.Bool;
        }

        if (op == TokenType.AND || op == TokenType.OR) {
            if ((leftType == DataType.Bool || leftType == DataType.Unknown) &&
                    (rightType == DataType.Bool || rightType == DataType.Unknown)) {
                return DataType.Bool;
            }
            errors.add(String.format("[%d:%d] Logical operators (&&, ||) require boolean operands. Got: %s and %s.",
                    expr.getLine(), expr.getColumn(), leftType, rightType));
            return DataType.Unknown;
        }

        return DataType.Unknown;
    }

    private DataType analyzeUnaryExpression(UnaryExpression expr) {
        DataType rightType = visitExpression(expr.getRight());
        if (rightType == DataType.Unknown) return DataType.Unknown;

        TokenType op = expr.getOperator();

        if (op == TokenType.MINUS) {
            if (rightType != DataType.Number) {
                errors.add(String.format("[%d:%d] Unary minus works only with numbers. Got: %s.",
                        expr.getLine(), expr.getColumn(), rightType));
                return DataType.Unknown;
            }
            return DataType.Number;
        }

        if (op == TokenType.EXCL) {
            if (rightType != DataType.Bool) {
                errors.add(String.format("[%d:%d] Operator '!' works only with booleans. Got: %s.",
                        expr.getLine(), expr.getColumn(), rightType));
                return DataType.Unknown;
            }
            return DataType.Bool;
        }

        return rightType;
    }

    private boolean isAlwaysFalse(Expression expr) {
        if (expr instanceof BinaryExpression bin) {
            if (bin.getOperator() == TokenType.EQEQ) {
                if (bin.getLeft() instanceof NumberExpression numL && bin.getRight() instanceof NumberExpression numR) {
                    return numL.getValue() != numR.getValue();
                }
            } else if (bin.getOperator() == TokenType.NEQ) {
                if (bin.getLeft() instanceof NumberExpression numL && bin.getRight() instanceof NumberExpression numR) {
                    return numL.getValue() == numR.getValue();
                }
            } else if (bin.getOperator() == TokenType.AND || bin.getOperator() == TokenType.OR) {
                // можно расширить для оптимизаций
            }
        } else if (expr instanceof BooleanExpression boolExpr) {
            return !boolExpr.getValue();
        }
        return false;
    }
}
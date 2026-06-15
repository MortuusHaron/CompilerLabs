// StatementsImpl.java
package com.compilerLabs.core.parser.ast;

import com.compilerLabs.core.parser.ast.ExpressionsImpl.*;
import java.util.List;

public class StatementsImpl {

    public static class ExpressionStatement extends Statement {
        private final Expression expression;
        public ExpressionStatement(Expression expression, int line, int column) {
            super(line, column);
            this.expression = expression;
        }
        public Expression getExpression() { return expression; }
    }

    public static class PrintStatement extends Statement {
        private final Expression expression;
        public PrintStatement(Expression expression, int line, int column) {
            super(line, column);
            this.expression = expression;
        }
        public Expression getExpression() { return expression; }
    }

    public static class VarStatement extends Statement {
        private final String name;
        private final Expression initializer;
        public VarStatement(String name, Expression initializer, int line, int column) {
            super(line, column);
            this.name = name;
            this.initializer = initializer;
        }
        public String getName() { return name; }
        public Expression getInitializer() { return initializer; }
    }

    public static class BlockStatement extends Statement {
        private final List<Statement> statements;
        public BlockStatement(List<Statement> statements, int line, int column) {
            super(line, column);
            this.statements = statements;
        }
        public List<Statement> getStatements() { return statements; }
    }

    public static class IfStatement extends Statement {
        private final Expression condition;
        private final Statement thenBranch;
        private final Statement elseBranch;
        public IfStatement(Expression condition, Statement thenBranch, Statement elseBranch, int line, int column) {
            super(line, column);
            this.condition = condition;
            this.thenBranch = thenBranch;
            this.elseBranch = elseBranch;
        }
        public Expression getCondition() { return condition; }
        public Statement getThenBranch() { return thenBranch; }
        public Statement getElseBranch() { return elseBranch; }
    }

    public static class WhileStatement extends Statement {
        private final Expression condition;
        private final Statement body;
        public WhileStatement(Expression condition, Statement body, int line, int column) {
            super(line, column);
            this.condition = condition;
            this.body = body;
        }
        public Expression getCondition() { return condition; }
        public Statement getBody() { return body; }
    }

    public static class FunctionStatement extends Statement {
        private final String name;
        private final List<String> parameters;
        private final BlockStatement body;
        public FunctionStatement(String name, List<String> parameters, BlockStatement body, int line, int column) {
            super(line, column);
            this.name = name;
            this.parameters = parameters;
            this.body = body;
        }
        public String getName() { return name; }
        public List<String> getParameters() { return parameters; }
        public BlockStatement getBody() { return body; }
    }

    public static class ReturnStatement extends Statement {
        private final Expression value;
        public ReturnStatement(Expression value, int line, int column) {
            super(line, column);
            this.value = value;
        }
        public Expression getValue() { return value; }
    }
}
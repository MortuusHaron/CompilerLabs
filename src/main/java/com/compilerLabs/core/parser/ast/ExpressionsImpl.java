// ExpressionsImpl.java
package com.compilerLabs.core.parser.ast;

import com.compilerLabs.core.lexer.TokenType;
import java.util.List;

public class ExpressionsImpl {

    public static class NumberExpression extends Expression {
        private final double value;
        public NumberExpression(double value, int line, int column) {
            super(line, column);
            this.value = value;
        }
        public double getValue() { return value; }
    }

    public static class StringExpression extends Expression {
        private final String value;
        public StringExpression(String value, int line, int column) {
            super(line, column);
            this.value = value;
        }
        public String getValue() { return value; }
    }

    public static class BooleanExpression extends Expression {
        private final boolean value;
        public BooleanExpression(boolean value, int line, int column) {
            super(line, column);
            this.value = value;
        }
        public boolean getValue() { return value; }
    }

    public static class VariableExpression extends Expression {
        private final String name;
        public VariableExpression(String name, int line, int column) {
            super(line, column);
            this.name = name;
        }
        public String getName() { return name; }
    }

    public static class BinaryExpression extends Expression {
        private final Expression left;
        private final TokenType operator;
        private final Expression right;
        public BinaryExpression(Expression left, TokenType operator, Expression right, int line, int column) {
            super(line, column);
            this.left = left;
            this.operator = operator;
            this.right = right;
        }
        public Expression getLeft() { return left; }
        public TokenType getOperator() { return operator; }
        public Expression getRight() { return right; }
    }

    public static class UnaryExpression extends Expression {
        private final TokenType operator;
        private final Expression right;
        public UnaryExpression(TokenType operator, Expression right, int line, int column) {
            super(line, column);
            this.operator = operator;
            this.right = right;
        }
        public TokenType getOperator() { return operator; }
        public Expression getRight() { return right; }
    }

    public static class AssignExpression extends Expression {
        private final String name;
        private final Expression value;
        public AssignExpression(String name, Expression value, int line, int column) {
            super(line, column);
            this.name = name;
            this.value = value;
        }
        public String getName() { return name; }
        public Expression getValue() { return value; }
    }

    public static class CallExpression extends Expression {
        private final String calleeName;
        private final List<Expression> arguments;
        public CallExpression(String calleeName, List<Expression> arguments, int line, int column) {
            super(line, column);
            this.calleeName = calleeName;
            this.arguments = arguments;
        }
        public String getCalleeName() { return calleeName; }
        public List<Expression> getArguments() { return arguments; }
    }
}
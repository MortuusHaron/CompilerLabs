package com.compilerLabs.core.parser.ast;

public abstract class Statement {
    protected final int line;
    protected final int column;

    protected Statement(int line, int column) {
        this.line = line;
        this.column = column;
    }

    public int getLine() { return line; }
    public int getColumn() { return column; }
}
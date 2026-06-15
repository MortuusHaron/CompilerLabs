package com.compilerLabs.core.interpreter;

import com.compilerLabs.core.parser.ast.StatementsImpl.FunctionStatement;
import java.util.*;

public class RuntimeEnvironment {
    private final RuntimeEnvironment parent;
    private final Map<String, Object> values;
    private final Map<String, FunctionStatement> functions;

    public RuntimeEnvironment() {
        this(null);
    }

    public RuntimeEnvironment(RuntimeEnvironment parent) {
        this.parent = parent;
        this.values = new HashMap<>();
        this.functions = new HashMap<>();
    }

    public void define(String name, Object value) {
        values.put(name, value);
    }

    public void assign(String name, Object value) {
        if (values.containsKey(name)) {
            values.put(name, value);
            return;
        }
        if (parent != null) {
            parent.assign(name, value);
            return;
        }
        throw new RuntimeException("[Runtime Error] Unknown variable '" + name + "'.");
    }

    public Object get(String name) {
        if (values.containsKey(name)) {
            return values.get(name);
        }
        if (parent != null) {
            return parent.get(name);
        }
        throw new RuntimeException("[Runtime Error] Unknown variable '" + name + "'.");
    }

    public void defineFunction(String name, FunctionStatement function) {
        functions.put(name, function);
    }

    public FunctionStatement getFunction(String name) {
        if (functions.containsKey(name)) {
            return functions.get(name);
        }
        if (parent != null) {
            return parent.getFunction(name);
        }
        throw new RuntimeException("[Runtime Error] Unknown function '" + name + "'.");
    }

    public RuntimeEnvironment createChild() {
        return new RuntimeEnvironment(this);
    }
}
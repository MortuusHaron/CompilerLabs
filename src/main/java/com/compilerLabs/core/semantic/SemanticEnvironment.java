package com.compilerLabs.core.semantic;

import java.util.*;

public class SemanticEnvironment {
    private final SemanticEnvironment parent;
    private final Map<String, SymbolInfo> variables;
    private final Map<String, SymbolInfo> functions;

    public SemanticEnvironment() {
        this(null);
    }

    public SemanticEnvironment(SemanticEnvironment parent) {
        this.parent = parent;
        this.variables = new HashMap<>();
        this.functions = new HashMap<>();
    }

    public boolean defineFunction(String name, int arity) {
        if (functions.containsKey(name)) {
            return false;
        }
        SymbolInfo symbol = new SymbolInfo();
        symbol.setName(name);
        symbol.setInitialized(true);
        symbol.setUsed(false);
        symbol.setType(DataType.Function);
        symbol.setArity(arity);
        functions.put(name, symbol);
        return true;
    }

    public boolean defineVariable(String name, boolean isInitialized, DataType type) {
        if (variables.containsKey(name)) {
            return false;
        }
        SymbolInfo symbol = new SymbolInfo(name, isInitialized, false, type);
        variables.put(name, symbol);
        return true;
    }

    public SymbolInfo getVariable(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        if (parent != null) {
            return parent.getVariable(name);
        }
        return null;
    }

    public SymbolInfo getFunction(String name) {
        if (functions.containsKey(name)) {
            return functions.get(name);
        }
        if (parent != null) {
            return parent.getFunction(name);
        }
        return null;
    }

    public boolean isVariableDefined(String name) {
        return variables.containsKey(name) || (parent != null && parent.isVariableDefined(name));
    }

    public void setInitialized(String name) {
        SymbolInfo symbol = getVariable(name);
        if (symbol != null) {
            symbol.setInitialized(true);
        }
    }

    public Collection<SymbolInfo> getLocalVariables() {
        return variables.values();
    }

    public Collection<SymbolInfo> getLocalFunctions() {
        return functions.values();
    }
}
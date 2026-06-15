package com.compilerLabs.core.semantic;

public class SymbolInfo {
    private String name;
    private boolean isInitialized;
    private boolean isUsed;
    private DataType type;
    private Integer arity; // для функций

    public SymbolInfo() {}

    public SymbolInfo(String name, boolean isInitialized, boolean isUsed, DataType type) {
        this.name = name;
        this.isInitialized = isInitialized;
        this.isUsed = isUsed;
        this.type = type;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isInitialized() { return isInitialized; }
    public void setInitialized(boolean initialized) { isInitialized = initialized; }

    public boolean isUsed() { return isUsed; }
    public void setUsed(boolean used) { isUsed = used; }

    public DataType getType() { return type; }
    public void setType(DataType type) { this.type = type; }

    public Integer getArity() { return arity; }
    public void setArity(Integer arity) { this.arity = arity; }
}
package com.project.exception;

/** Checked: an expression reads a variable that was never assigned with LET. */
public class UndefinedVariableException extends DslException {
    private static final long serialVersionUID = 1L;
    private final String variableName;

    public UndefinedVariableException(String variableName) {
        super("Undefined variable: '" + variableName + "'");
        this.variableName = variableName;
    }

    public String getVariableName() {
        return variableName;
    }
}

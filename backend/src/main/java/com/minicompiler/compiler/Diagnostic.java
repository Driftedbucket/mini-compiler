package com.minicompiler.compiler;

/** A problem found in the source, with enough position detail to underline it. */
public record Diagnostic(Stage stage, Severity severity, int line, int column, int length,
                         String message, String hint) {

    public enum Stage { LEXER, PARSER, SEMANTIC }

    public enum Severity { ERROR, WARNING }

    public boolean isError() {
        return severity == Severity.ERROR;
    }
}

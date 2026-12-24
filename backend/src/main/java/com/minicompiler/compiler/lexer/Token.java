package com.minicompiler.compiler.lexer;

/** Lines and columns start at 1. */
public record Token(TokenType type, String text, int line, int column) {

    public boolean is(TokenType other) {
        return type == other;
    }
}

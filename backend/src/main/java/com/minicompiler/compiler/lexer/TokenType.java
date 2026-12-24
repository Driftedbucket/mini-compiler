package com.minicompiler.compiler.lexer;

public enum TokenType {
    BEGIN, END, INTEGER, INPUT, LET, WRITE,
    NAME, NUMBER,
    PLUS, MINUS, STAR, SLASH, EQUALS, COMMA, LEFT_PAREN, RIGHT_PAREN,
    NEWLINE, END_OF_FILE;

    public boolean isKeyword() {
        return ordinal() <= WRITE.ordinal();
    }
}

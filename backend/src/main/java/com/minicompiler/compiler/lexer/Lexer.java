package com.minicompiler.compiler.lexer;

import com.minicompiler.compiler.Diagnostic;
import com.minicompiler.compiler.Diagnostic.Severity;
import com.minicompiler.compiler.Diagnostic.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Turns source text into tokens. A bad character is reported and skipped so later errors still show. */
public final class Lexer {

    private static final Map<String, TokenType> KEYWORDS = Map.of(
            "BEGIN", TokenType.BEGIN,
            "END", TokenType.END,
            "INTEGER", TokenType.INTEGER,
            "INPUT", TokenType.INPUT,
            "LET", TokenType.LET,
            "WRITE", TokenType.WRITE);

    private static final int MAX_NAME_LENGTH = 32;

    private final String source;
    private final List<Diagnostic> diagnostics;
    private final List<Token> tokens = new ArrayList<>();
    private int position = 0;
    private int line = 1;
    private int lineStart = 0;

    public Lexer(String source, List<Diagnostic> diagnostics) {
        this.source = source.replace("\r\n", "\n");
        this.diagnostics = diagnostics;
    }

    public List<Token> tokenize() {
        while (position < source.length()) {
            char c = source.charAt(position);
            if (c == '\n') {
                add(TokenType.NEWLINE, position, position + 1);
                position++;
                line++;
                lineStart = position;
            } else if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                position++;
            } else if (isLetter(c)) {
                word();
            } else if (isDigit(c)) {
                number();
            } else {
                symbol(c);
            }
        }
        tokens.add(new Token(TokenType.END_OF_FILE, "", line, position - lineStart + 1));
        return tokens;
    }

    private void word() {
        int start = position;
        while (position < source.length() && (isLetter(source.charAt(position)) || isDigit(source.charAt(position)))) {
            position++;
        }
        TokenType type = KEYWORDS.getOrDefault(source.substring(start, position), TokenType.NAME);
        if (position - start > MAX_NAME_LENGTH) {
            error(start, position, "This name is too long", "Use at most " + MAX_NAME_LENGTH + " characters.");
        }
        add(type, start, position);
    }

    private void number() {
        int start = position;
        while (position < source.length() && isDigit(source.charAt(position))) {
            position++;
        }
        try {
            Integer.parseInt(source.substring(start, position));
        } catch (NumberFormatException e) {
            error(start, position, "The number " + source.substring(start, position) + " is too large",
                    "The largest value is " + Integer.MAX_VALUE + ".");
        }
        add(TokenType.NUMBER, start, position);
    }

    private void symbol(char c) {
        TokenType type = switch (c) {
            case '+' -> TokenType.PLUS;
            case '-' -> TokenType.MINUS;
            case '*' -> TokenType.STAR;
            case '/' -> TokenType.SLASH;
            case '=' -> TokenType.EQUALS;
            case ',' -> TokenType.COMMA;
            case '(' -> TokenType.LEFT_PAREN;
            case ')' -> TokenType.RIGHT_PAREN;
            default -> null;
        };
        if (type == null) {
            String hint = c == ';' ? "Statements end at the end of the line, so remove it."
                    : "Expressions can use + - * / and brackets.";
            // An emoji takes two chars, so read the whole code point.
            int end = source.offsetByCodePoints(position, 1);
            error(position, end, "'" + source.substring(position, end) + "' is not part of the language", hint);
            position = end;
        } else {
            add(type, position, position + 1);
            position++;
        }
    }

    private void add(TokenType type, int start, int end) {
        String text = type == TokenType.NEWLINE ? "" : source.substring(start, end);
        tokens.add(new Token(type, text, line, start - lineStart + 1));
    }

    private void error(int start, int end, String message, String hint) {
        diagnostics.add(new Diagnostic(Stage.LEXER, Severity.ERROR, line, start - lineStart + 1, end - start,
                message, hint));
    }

    private static boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }
}

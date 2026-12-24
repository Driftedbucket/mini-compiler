package com.minicompiler.compiler.parser;

import com.minicompiler.compiler.Diagnostic;
import com.minicompiler.compiler.Diagnostic.Severity;
import com.minicompiler.compiler.Diagnostic.Stage;
import com.minicompiler.compiler.ast.Expression;
import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ast.Statement;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;

/**
 * Recursive descent parser. Each grammar rule below is one method.
 *
 * <pre>
 * program    = BEGIN { statement } END
 * statement  = INTEGER names | INPUT names | [LET] NAME "=" expression | WRITE expression { "," expression }
 * expression = term { ("+" | "-") term }
 * term       = unary { ("*" | "/") unary }
 * unary      = "-" unary | primary
 * primary    = NUMBER | NAME | "(" expression ")"
 * </pre>
 *
 * After an error the parser skips to the next line, so one mistake does not hide the others.
 */
public final class Parser {

    /** Keeps the tree shallow enough to walk recursively. */
    static final int MAX_EXPRESSION_SIZE = 200;

    private static final List<String> STATEMENT_WORDS = List.of("BEGIN", "END", "INTEGER", "INPUT", "LET", "WRITE");

    private final List<Token> tokens;
    private final List<Diagnostic> diagnostics;
    private int position = 0;
    private int expressionSize = 0;

    public Parser(List<Token> tokens, List<Diagnostic> diagnostics) {
        this.tokens = tokens;
        this.diagnostics = diagnostics;
    }

    public Program parse() {
        List<Statement> statements = new ArrayList<>();
        skipBlankLines();
        if (peek().is(TokenType.BEGIN)) {
            advance();
            endLine();
        } else if (peek().is(TokenType.NAME)
                && Spelling.closest(peek().text().toUpperCase(), List.of("BEGIN")).isPresent()
                && !tokens.get(position + 1).is(TokenType.EQUALS)) {
            report(peek(), "The program must start with BEGIN", "Did you mean BEGIN?");
            skipLine();
        } else {
            report(peek(), "The program must start with BEGIN", "Add BEGIN on the first line.");
        }

        skipBlankLines();
        while (!peek().is(TokenType.END) && !peek().is(TokenType.END_OF_FILE)) {
            try {
                statements.add(statement());
                expectEndOfLine();
            } catch (ParseException e) {
                skipLine();
            }
            skipBlankLines();
        }

        if (peek().is(TokenType.END)) {
            advance();
            endLine();
            skipBlankLines();
            if (!peek().is(TokenType.END_OF_FILE)) {
                report(peek(), "Nothing can come after END", "Move this line above END.");
            }
        } else {
            report(peek(), "The program must finish with END", "Add END on the last line.");
        }
        return new Program(statements);
    }

    private Statement statement() {
        Token start = peek();
        expressionSize = 0;
        return switch (start.type()) {
            case INTEGER -> {
                advance();
                yield new Statement.Declare(start, names());
            }
            case INPUT -> {
                advance();
                yield new Statement.Input(start, names());
            }
            case WRITE -> {
                advance();
                List<Expression> values = new ArrayList<>();
                do {
                    values.add(expression());
                } while (match(TokenType.COMMA));
                yield new Statement.Write(start, values);
            }
            case LET -> {
                advance();
                yield assignment(start);
            }
            case NAME -> {
                if (!tokens.get(position + 1).is(TokenType.EQUALS)) {
                    String hint = Spelling.closest(start.text().toUpperCase(), STATEMENT_WORDS)
                            .map(word -> "Did you mean " + word + "?")
                            .orElse("To store a value, write " + start.text() + " = ...");
                    throw error(start, "'" + start.text() + "' does not start a statement", hint);
                }
                yield assignment(start);
            }
            default -> throw error(start, "A statement cannot start with '" + start.text() + "'",
                    "Start with INTEGER, INPUT, LET, WRITE or a variable name.");
        };
    }

    private Statement assignment(Token start) {
        Token target = expect(TokenType.NAME, "a variable name");
        expect(TokenType.EQUALS, "'='");
        return new Statement.Assign(start, target, expression());
    }

    private List<Token> names() {
        List<Token> names = new ArrayList<>();
        do {
            names.add(expect(TokenType.NAME, "a variable name"));
        } while (match(TokenType.COMMA));
        return names;
    }

    private Expression expression() {
        Expression left = term();
        while (peek().is(TokenType.PLUS) || peek().is(TokenType.MINUS)) {
            Token operator = advance();
            grow(operator);
            left = new Expression.Binary(operator, operatorFor(operator), left, term());
        }
        return left;
    }

    private Expression term() {
        Expression left = unary();
        while (peek().is(TokenType.STAR) || peek().is(TokenType.SLASH)) {
            Token operator = advance();
            grow(operator);
            left = new Expression.Binary(operator, operatorFor(operator), left, unary());
        }
        return left;
    }

    private Expression unary() {
        if (peek().is(TokenType.MINUS)) {
            Token minus = advance();
            grow(minus);
            return new Expression.Negate(minus, unary());
        }
        return primary();
    }

    private Expression primary() {
        Token token = peek();
        switch (token.type()) {
            case NUMBER -> {
                advance();
                return new Expression.Number(token, Integer.parseInt(token.text()));
            }
            case NAME -> {
                advance();
                return new Expression.Variable(token);
            }
            case LEFT_PAREN -> {
                advance();
                grow(token);
                Expression inside = expression();
                if (!match(TokenType.RIGHT_PAREN)) {
                    throw error(token, "This bracket is never closed", "Add ) after the expression.");
                }
                return inside;
            }
            default -> throw error(token, "Expected a value but found " + describe(token),
                    "Put a number, a variable or a bracket here.");
        }
    }

    private static Operator operatorFor(Token token) {
        return switch (token.type()) {
            case PLUS -> Operator.ADD;
            case MINUS -> Operator.SUBTRACT;
            case STAR -> Operator.MULTIPLY;
            case SLASH -> Operator.DIVIDE;
            default -> throw new IllegalArgumentException("Not an operator: " + token);
        };
    }

    private void grow(Token at) {
        if (++expressionSize > MAX_EXPRESSION_SIZE) {
            throw error(at, "This statement is too long", "Split it into smaller steps.");
        }
    }

    private Token expect(TokenType type, String description) {
        if (!peek().is(type)) {
            throw error(peek(), "Expected " + description + " but found " + describe(peek()), null);
        }
        return advance();
    }

    private void expectEndOfLine() {
        if (!peek().is(TokenType.NEWLINE) && !peek().is(TokenType.END_OF_FILE)) {
            throw error(peek(), "Unexpected " + describe(peek()), "Put each statement on its own line.");
        }
    }

    /** For BEGIN and END, where the parser carries on in place instead of throwing. */
    private void endLine() {
        if (!peek().is(TokenType.NEWLINE) && !peek().is(TokenType.END_OF_FILE)) {
            report(peek(), "Unexpected " + describe(peek()), "Put each statement on its own line.");
            skipLine();
        }
    }

    private static String describe(Token token) {
        return switch (token.type()) {
            case NEWLINE -> "the end of the line";
            case END_OF_FILE -> "the end of the program";
            default -> "'" + token.text() + "'";
        };
    }

    private void skipBlankLines() {
        while (peek().is(TokenType.NEWLINE)) {
            advance();
        }
    }

    private void skipLine() {
        while (!peek().is(TokenType.NEWLINE) && !peek().is(TokenType.END_OF_FILE)) {
            advance();
        }
    }

    private boolean match(TokenType type) {
        if (peek().is(type)) {
            advance();
            return true;
        }
        return false;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token advance() {
        Token token = peek();
        if (!token.is(TokenType.END_OF_FILE)) {
            position++;
        }
        return token;
    }

    private void report(Token at, String message, String hint) {
        diagnostics.add(new Diagnostic(Stage.PARSER, Severity.ERROR, at.line(), at.column(),
                Math.max(1, at.text().length()), message, hint));
    }

    private ParseException error(Token at, String message, String hint) {
        report(at, message, hint);
        return new ParseException();
    }

    /** Unwinds to the statement loop. The diagnostic has already been recorded. */
    private static final class ParseException extends RuntimeException { }
}

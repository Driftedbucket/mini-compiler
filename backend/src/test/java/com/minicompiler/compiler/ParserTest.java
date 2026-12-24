package com.minicompiler.compiler;

import com.minicompiler.compiler.ast.Expression;
import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ast.Statement;
import com.minicompiler.compiler.lexer.Lexer;
import com.minicompiler.compiler.parser.Parser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ParserTest {

    private final List<Diagnostic> diagnostics = new ArrayList<>();

    private Program parse(String source) {
        return new Parser(new Lexer(source, diagnostics).tokenize(), diagnostics).parse();
    }

    private static String show(Expression expression) {
        return switch (expression) {
            case Expression.Number n -> String.valueOf(n.value());
            case Expression.Variable v -> v.name();
            case Expression.Negate n -> "(-" + show(n.operand()) + ")";
            case Expression.Binary b -> "(" + show(b.left()) + b.operator().symbol() + show(b.right()) + ")";
        };
    }

    @ParameterizedTest
    @CsvSource({
            "A/B+C,           ((A/B)+C)",
            "A-B-C,           ((A-B)-C)",
            "G/H-I+a*B/c,     (((G/H)-I)+((a*B)/c))",
            "A*(B+C),         (A*(B+C))",
            "-A*B,            ((-A)*B)",
            "A - -3,          (A-(-3))",
    })
    void groupsOperatorsByPrecedence(String source, String expected) {
        Program program = parse("BEGIN\nM = " + source + "\nEND");
        assertThat(diagnostics).isEmpty();
        assertThat(show(((Statement.Assign) program.statements().getFirst()).value())).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(quoteCharacter = '"', value = {
            "LET B = A */ M,  Expected a value but found '/'",
            "LET,             Expected a variable name but found the end of the line",
            "= = A + +,       A statement cannot start with '='",
            "A B C,           'A' does not start a statement",
            "M = (A + B,      This bracket is never closed",
            "M = A + B),      Unexpected ')'",
    })
    void rejectsBrokenStatements(String line, String message) {
        parse("BEGIN\n" + line + "\nEND");
        assertThat(diagnostics).singleElement().extracting(Diagnostic::message).isEqualTo(message);
    }

    @Test
    void suggestsTheKeywordThatWasMeant() {
        parse("BEGIN\nWRITEE F\nEND");
        assertThat(diagnostics).singleElement().extracting(Diagnostic::hint).isEqualTo("Did you mean WRITE?");
    }

    @Test
    void reportsErrorsOnSeveralLines() {
        parse("BEGIN\nM = +\nWRITE M\nN = *\nEND");
        assertThat(diagnostics).extracting(Diagnostic::line).containsExactly(2, 4);
    }

    @Test
    void needsBeginAndEnd() {
        parse("WRITE 1");
        assertThat(diagnostics).extracting(Diagnostic::message)
                .containsExactly("The program must start with BEGIN", "The program must finish with END");
    }

    @Test
    void reportsAMisspelledBeginOnce() {
        parse("BEGN\nWRITE 1\nEND");
        assertThat(diagnostics).singleElement().extracting(Diagnostic::hint).isEqualTo("Did you mean BEGIN?");
    }

    @Test
    void refusesVeryDeepNestingInsteadOfOverflowingTheStack() {
        parse("BEGIN\nM = " + "(".repeat(5000) + "\nEND");
        assertThat(diagnostics).singleElement().extracting(Diagnostic::message).isEqualTo("This statement is too long");
    }
}

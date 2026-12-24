package com.minicompiler.compiler;

import com.minicompiler.compiler.lexer.Lexer;
import com.minicompiler.compiler.parser.Parser;
import com.minicompiler.compiler.semantic.SemanticAnalyzer;
import com.minicompiler.compiler.semantic.Symbol;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SemanticAnalyzerTest {

    private final List<Diagnostic> diagnostics = new ArrayList<>();

    private List<Symbol> analyze(String body) {
        var program = new Parser(new Lexer("BEGIN\n" + body + "\nEND", diagnostics).tokenize(), diagnostics).parse();
        return new SemanticAnalyzer(diagnostics).analyze(program);
    }

    private List<String> messages() {
        return diagnostics.stream().map(Diagnostic::message).toList();
    }

    @Test
    void buildsASymbolTable() {
        assertThat(analyze("INTEGER A, M\nINPUT A\nM = A * A\nWRITE M")).containsExactly(
                new Symbol("A", 2, 3, 2), new Symbol("M", 2, 4, 1));
        assertThat(diagnostics).isEmpty();
    }

    @Test
    void catchesUndeclaredNamesAndSuggestsACloseOne() {
        analyze("INTEGER total\nINPUT total\nWRITE totl");
        assertThat(diagnostics.getFirst().message()).isEqualTo("'totl' is not declared");
        assertThat(diagnostics.getFirst().hint()).isEqualTo("Did you mean total?");
    }

    @Test
    void catchesReadingAVariableInItsOwnFirstAssignment() {
        analyze("INTEGER A\nA = A + 1");
        assertThat(messages()).containsExactly("'A' has no value yet");
    }

    @Test
    void readingTooEarlyDoesNotCountAsAssigning() {
        assertThat(analyze("INTEGER A\nWRITE A\nWRITE A\nA = 5")).containsExactly(new Symbol("A", 2, 5, 2));
        assertThat(messages()).containsExactly("'A' has no value yet");
    }

    @Test
    void catchesDuplicatesAndLiteralDivisionByZero() {
        analyze("INTEGER A, A\nINPUT A\nWRITE A / 0");
        assertThat(messages()).containsExactly("'A' is already declared", "Cannot divide by zero");
    }

    @Test
    void warnsAboutUnusedVariables() {
        analyze("INTEGER A");
        assertThat(diagnostics).singleElement().matches(d -> !d.isError() && d.message().equals("'A' is never used"));
    }
}

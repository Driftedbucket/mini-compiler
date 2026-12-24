package com.minicompiler.compiler.semantic;

import com.minicompiler.compiler.Diagnostic;
import com.minicompiler.compiler.Diagnostic.Severity;
import com.minicompiler.compiler.Diagnostic.Stage;
import com.minicompiler.compiler.ast.Expression;
import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ast.Statement;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.parser.Spelling;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks that variables are declared and hold a value before they are read.
 * Programs run top to bottom with no branches, so walking the statements once in order is exact.
 */
public final class SemanticAnalyzer {

    private final List<Diagnostic> diagnostics;
    private final Map<String, Entry> table = new LinkedHashMap<>();

    public SemanticAnalyzer(List<Diagnostic> diagnostics) {
        this.diagnostics = diagnostics;
    }

    public List<Symbol> analyze(Program program) {
        for (Statement statement : program.statements()) {
            switch (statement) {
                case Statement.Declare declare -> declare.names().forEach(this::declare);
                case Statement.Input input -> input.names().forEach(this::assign);
                case Statement.Assign assign -> {
                    // The value is checked first: A = A + 1 reads the old A.
                    check(assign.value());
                    assign(assign.target());
                }
                case Statement.Write write -> write.values().forEach(this::check);
            }
        }
        table.values().stream().filter(entry -> entry.reads == 0).forEach(entry ->
                add(Severity.WARNING, entry.declaration, "'" + entry.declaration.text() + "' is never used", null));
        return table.values().stream()
                .map(e -> new Symbol(e.declaration.text(), e.declaration.line(), e.assignedLine, e.reads))
                .toList();
    }

    private void declare(Token name) {
        Entry existing = table.putIfAbsent(name.text(), new Entry(name));
        if (existing != null) {
            add(Severity.ERROR, name, "'" + name.text() + "' is already declared",
                    "It was declared on line " + existing.declaration.line() + ".");
        }
    }

    private void assign(Token name) {
        Entry entry = lookUp(name);
        if (entry != null && entry.assignedLine == 0) {
            entry.assignedLine = name.line();
        }
    }

    private void check(Expression expression) {
        switch (expression) {
            case Expression.Number number -> { }
            case Expression.Variable variable -> read(variable.token());
            case Expression.Negate negate -> check(negate.operand());
            case Expression.Binary binary -> {
                check(binary.left());
                check(binary.right());
                if (binary.operator() == Operator.DIVIDE
                        && binary.right() instanceof Expression.Number number && number.value() == 0) {
                    add(Severity.ERROR, number.token(), "Cannot divide by zero", null);
                }
            }
        }
    }

    private void read(Token name) {
        Entry entry = lookUp(name);
        if (entry == null) {
            return;
        }
        entry.reads++;
        if (entry.assignedLine == 0 && !entry.reported) {
            entry.reported = true;
            add(Severity.ERROR, name, "'" + name.text() + "' has no value yet",
                    "Read it with INPUT or assign it before this line.");
        }
    }

    private Entry lookUp(Token name) {
        Entry entry = table.get(name.text());
        if (entry == null) {
            String hint = Spelling.closest(name.text(), table.keySet())
                    .map(known -> "Did you mean " + known + "?")
                    .orElse("Add it to an INTEGER line first.");
            add(Severity.ERROR, name, "'" + name.text() + "' is not declared", hint);
        }
        return entry;
    }

    private void add(Severity severity, Token at, String message, String hint) {
        diagnostics.add(new Diagnostic(Stage.SEMANTIC, severity, at.line(), at.column(), at.text().length(),
                message, hint));
    }

    private static final class Entry {
        private final Token declaration;
        private int assignedLine;
        private int reads;
        private boolean reported;

        private Entry(Token declaration) {
            this.declaration = declaration;
        }
    }
}

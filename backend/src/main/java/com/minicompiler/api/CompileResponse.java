package com.minicompiler.api;

import com.minicompiler.compiler.Compilation;
import com.minicompiler.compiler.Diagnostic;
import com.minicompiler.compiler.ast.Expression;
import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ast.Statement;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.lexer.TokenType;
import com.minicompiler.compiler.machine.MachineInstruction;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.Opcode;
import com.minicompiler.compiler.semantic.Symbol;

import java.util.ArrayList;
import java.util.List;

/** Every stage in a shape the UI can draw. Stages that never ran are null. */
public record CompileResponse(boolean succeeded, List<Diagnostic> diagnostics, List<TokenView> tokens,
                              List<StatementView> statements, List<Symbol> symbols, List<String> inputs,
                              List<IrView> ir, List<PassView> passes, CodeView baseline, CodeView optimized) {

    public record TokenView(String kind, String text, int line, int column) { }

    public record StatementView(int line, Node tree) { }

    public record Node(String kind, String label, List<Node> children) { }

    public record IrView(int id, int line, String text) { }

    public record PassView(String title, String explanation, List<IrView> code) { }

    public record CodeView(List<AsmView> instructions, List<MachineProgram.Cell> memory) { }

    public record AsmView(String text, String opcode, int line, int irId, List<BitField> bits) { }

    public record BitField(String kind, String bits) { }

    static CompileResponse from(Compilation c) {
        return new CompileResponse(c.succeeded(), c.diagnostics(), tokens(c.tokens()),
                c.program() == null ? null : statements(c.program()),
                c.symbols(),
                c.program() == null ? null : inputs(c.program()),
                c.ir() == null ? null : ir(c.ir()),
                c.optimized() == null ? null : c.optimized().steps().stream()
                        .map(step -> new PassView(step.title(), step.explanation(), ir(step.code()))).toList(),
                c.baselineCode() == null ? null : code(c.baselineCode()),
                c.optimizedCode() == null ? null : code(c.optimizedCode()));
    }

    private static List<TokenView> tokens(List<Token> tokens) {
        return tokens.stream()
                .filter(token -> !token.is(TokenType.NEWLINE) && !token.is(TokenType.END_OF_FILE))
                .map(token -> new TokenView(kind(token.type()), token.text(), token.line(), token.column()))
                .toList();
    }

    private static String kind(TokenType type) {
        if (type.isKeyword()) {
            return "keyword";
        }
        return switch (type) {
            case NAME -> "name";
            case NUMBER -> "number";
            case COMMA, LEFT_PAREN, RIGHT_PAREN -> "punctuation";
            default -> "operator";
        };
    }

    /** One entry per value the program will ask for, in order. */
    private static List<String> inputs(Program program) {
        return program.statements().stream()
                .filter(Statement.Input.class::isInstance)
                .flatMap(statement -> ((Statement.Input) statement).names().stream())
                .map(Token::text).toList();
    }

    private static List<StatementView> statements(Program program) {
        return program.statements().stream()
                .map(statement -> new StatementView(statement.line(), tree(statement))).toList();
    }

    private static Node tree(Statement statement) {
        return switch (statement) {
            case Statement.Declare declare -> new Node("keyword", "INTEGER", names(declare.names()));
            case Statement.Input input -> new Node("keyword", "INPUT", names(input.names()));
            case Statement.Write write ->
                    new Node("keyword", "WRITE", write.values().stream().map(CompileResponse::tree).toList());
            case Statement.Assign assign -> new Node("operator", "=",
                    List.of(new Node("name", assign.target().text(), List.of()), tree(assign.value())));
        };
    }

    private static List<Node> names(List<Token> names) {
        return names.stream().map(name -> new Node("name", name.text(), List.of())).toList();
    }

    private static Node tree(Expression expression) {
        return switch (expression) {
            case Expression.Number number -> new Node("number", String.valueOf(number.value()), List.of());
            case Expression.Variable variable -> new Node("name", variable.name(), List.of());
            case Expression.Negate negate -> new Node("operator", "-", List.of(tree(negate.operand())));
            case Expression.Binary binary -> new Node("operator", binary.operator().symbol(),
                    List.of(tree(binary.left()), tree(binary.right())));
        };
    }

    private static List<IrView> ir(List<Instruction> code) {
        return code.stream().map(i -> new IrView(i.id(), i.line(), i.toString())).toList();
    }

    private static CodeView code(MachineProgram program) {
        return new CodeView(program.code().stream()
                .map(line -> new AsmView(program.assembly(line.instruction()), line.instruction().opcode().name(),
                        line.sourceLine(), line.irId(), bits(line.instruction())))
                .toList(), program.memory());
    }

    private static List<BitField> bits(MachineInstruction instruction) {
        String word = String.format("%32s", Integer.toBinaryString(instruction.encode())).replace(' ', '0');
        Opcode opcode = instruction.opcode();
        List<BitField> fields = new ArrayList<>();
        fields.add(new BitField("opcode", word.substring(0, 8)));
        fields.add(new BitField(opcode == Opcode.HALT ? "unused" : "register", word.substring(8, 12)));
        if (instruction.usesRegisterLayout()) {
            fields.add(new BitField("register", word.substring(12, 16)));
            fields.add(new BitField(opcode == Opcode.MOVE ? "unused" : "register", word.substring(16, 20)));
            fields.add(new BitField("unused", word.substring(20)));
        } else {
            boolean usesValue = opcode == Opcode.LOAD || opcode == Opcode.STORE || opcode == Opcode.LOADI;
            fields.add(new BitField("unused", word.substring(12, 16)));
            fields.add(new BitField(usesValue ? "value" : "unused", word.substring(16)));
        }
        return fields;
    }
}

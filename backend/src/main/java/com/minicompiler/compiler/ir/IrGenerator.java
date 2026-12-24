package com.minicompiler.compiler.ir;

import com.minicompiler.compiler.ast.Expression;
import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ast.Statement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Flattens the syntax tree into three-address code. Expects a program with no semantic errors. */
public final class IrGenerator {

    private final List<Instruction> code = new ArrayList<>();
    private final Map<String, Integer> versions = new HashMap<>();
    private int temporaries = 0;
    private int line;

    public List<Instruction> generate(Program program) {
        for (Statement statement : program.statements()) {
            line = statement.line();
            switch (statement) {
                case Statement.Declare declare -> { }
                case Statement.Input input -> input.names().forEach(name ->
                        code.add(new Instruction.Read(nextId(), line, newVersion(name.text()))));
                case Statement.Assign assign -> {
                    // Evaluate before making the new version: A = A + 1 reads the old A.
                    Operand value = evaluate(assign.value());
                    code.add(new Instruction.Copy(nextId(), line, newVersion(assign.target().text()), value));
                }
                case Statement.Write write -> write.values().forEach(value -> {
                    Operand source = evaluate(value);
                    code.add(new Instruction.Write(nextId(), line, source));
                });
            }
        }
        return List.copyOf(code);
    }

    private Operand evaluate(Expression expression) {
        return switch (expression) {
            case Expression.Number number -> new Operand.Constant(number.value());
            case Expression.Variable variable ->
                    new Operand.Variable(variable.name(), versions.get(variable.name()));
            case Expression.Negate negate ->
                    binary(Operator.SUBTRACT, new Operand.Constant(0), evaluate(negate.operand()));
            case Expression.Binary binary -> {
                Operand left = evaluate(binary.left());
                Operand right = evaluate(binary.right());
                yield binary(binary.operator(), left, right);
            }
        };
    }

    private Operand binary(Operator operator, Operand left, Operand right) {
        Operand target = new Operand.Temporary(++temporaries);
        code.add(new Instruction.Binary(nextId(), line, target, operator, left, right));
        return target;
    }

    private Operand newVersion(String name) {
        return new Operand.Variable(name, versions.merge(name, 1, Integer::sum));
    }

    private int nextId() {
        return code.size() + 1;
    }
}

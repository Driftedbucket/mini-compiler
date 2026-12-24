package com.minicompiler.compiler;

import com.minicompiler.compiler.ast.Expression;
import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ast.Statement;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.Opcode;
import com.minicompiler.compiler.machine.VirtualMachine;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Generates programs and checks that three independent routes agree: walking the syntax tree directly,
 * running the baseline machine code, and running the optimized machine code.
 * Variables are named t0, t1 and so on, to check they never mix with the compiler's own temporaries.
 */
class RandomProgramTest {

    private static final int PROGRAMS = 5_000;
    private static final int VARIABLES = 12;

    private record Outcome(List<Integer> output, boolean failed) { }

    @Test
    void optimizingNeverChangesWhatAProgramDoes() {
        int failures = 0;
        int spills = 0;
        for (int seed = 0; seed < PROGRAMS; seed++) {
            Random random = new Random(seed);
            String source = program(random);
            List<Integer> inputs = random.ints(VARIABLES, -5, 6).boxed().toList();

            Compilation compilation = new Compiler().compile(source);
            assertThat(compilation.succeeded()).as("seed %d%n%s", seed, source).isTrue();

            Outcome expected = interpret(compilation.program(), inputs);
            String description = "seed " + seed + ", inputs " + inputs + "\n" + source;
            assertThat(execute(compilation.baselineCode(), inputs)).as(description).isEqualTo(expected);
            assertThat(execute(compilation.optimizedCode(), inputs)).as(description).isEqualTo(expected);

            failures += expected.failed() ? 1 : 0;
            spills += compilation.optimizedCode().code().stream()
                    .anyMatch(line -> line.instruction().opcode() == Opcode.STORE) ? 1 : 0;
        }
        // Make sure the interesting paths were really exercised.
        assertThat(failures).as("programs that divided by zero").isBetween(100, PROGRAMS - 100);
        assertThat(spills).as("programs that ran out of registers").isGreaterThan(100);
    }

    private static String program(Random random) {
        StringBuilder names = new StringBuilder("t0");
        for (int i = 1; i < VARIABLES; i++) {
            names.append(", t").append(i);
        }
        StringBuilder source = new StringBuilder("BEGIN\nINTEGER " + names + "\nINPUT " + names + "\n");
        int statements = 1 + random.nextInt(15);
        for (int i = 0; i < statements; i++) {
            if (random.nextInt(4) == 0) {
                source.append("WRITE ").append(expression(random, 2)).append('\n');
            } else {
                source.append("t").append(random.nextInt(VARIABLES)).append(" = ")
                        .append(expression(random, 3)).append('\n');
            }
        }
        return source.append("WRITE ").append(names).append("\nEND").toString();
    }

    private static String expression(Random random, int depth) {
        if (depth == 0 || random.nextInt(4) == 0) {
            return switch (random.nextInt(8)) {
                case 0, 1 -> String.valueOf(random.nextInt(4));
                case 2 -> String.valueOf(random.nextInt(Integer.MAX_VALUE));
                default -> "t" + random.nextInt(VARIABLES);
            };
        }
        if (random.nextInt(8) == 0) {
            return "-(" + expression(random, depth - 1) + ")";
        }
        String left = expression(random, depth - 1);
        return switch (random.nextInt(10)) {
            case 0 -> "(" + left + " / t" + random.nextInt(VARIABLES) + ")";
            case 1 -> "(" + left + " / " + (1 + random.nextInt(9)) + ")";
            case 2, 3, 4 -> "(" + left + " + " + expression(random, depth - 1) + ")";
            case 5, 6 -> "(" + left + " - " + expression(random, depth - 1) + ")";
            default -> "(" + left + " * " + expression(random, depth - 1) + ")";
        };
    }

    private static Outcome execute(MachineProgram program, List<Integer> inputs) {
        VirtualMachine.Run run = new VirtualMachine().run(program.words(), program.memory(), inputs);
        return new Outcome(run.output(), run.error() != null);
    }

    private static Outcome interpret(Program program, List<Integer> inputs) {
        Map<String, Integer> variables = new HashMap<>();
        List<Integer> output = new ArrayList<>();
        int next = 0;
        try {
            for (Statement statement : program.statements()) {
                switch (statement) {
                    case Statement.Declare declare -> { }
                    case Statement.Input input -> {
                        for (Token name : input.names()) {
                            variables.put(name.text(), inputs.get(next++));
                        }
                    }
                    case Statement.Assign assign ->
                            variables.put(assign.target().text(), evaluate(assign.value(), variables));
                    case Statement.Write write -> {
                        for (Expression value : write.values()) {
                            output.add(evaluate(value, variables));
                        }
                    }
                }
            }
            return new Outcome(output, false);
        } catch (ArithmeticException e) {
            return new Outcome(output, true);
        }
    }

    private static int evaluate(Expression expression, Map<String, Integer> variables) {
        return switch (expression) {
            case Expression.Number number -> number.value();
            case Expression.Variable variable -> variables.get(variable.name());
            case Expression.Negate negate -> -evaluate(negate.operand(), variables);
            case Expression.Binary binary -> binary.operator().apply(
                    evaluate(binary.left(), variables), evaluate(binary.right(), variables));
        };
    }
}

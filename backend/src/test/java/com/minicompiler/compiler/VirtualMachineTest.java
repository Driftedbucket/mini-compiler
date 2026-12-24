package com.minicompiler.compiler;

import com.minicompiler.compiler.machine.MachineInstruction;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.Opcode;
import com.minicompiler.compiler.machine.VirtualMachine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;

class VirtualMachineTest {

    private static VirtualMachine.Run run(MachineProgram program, Integer... inputs) {
        return new VirtualMachine().run(program.words(), program.memory(), List.of(inputs));
    }

    private static void assertOutput(String source, List<Integer> inputs, Integer... expected) {
        Compilation compilation = new Compiler().compile(source);
        assertThat(compilation.diagnostics()).filteredOn(Diagnostic::isError).isEmpty();
        Integer[] values = inputs.toArray(Integer[]::new);
        assertThat(run(compilation.baselineCode(), values).output()).containsExactly(expected);
        assertThat(run(compilation.optimizedCode(), values).output()).containsExactly(expected);
    }

    @ParameterizedTest
    @EnumSource(Opcode.class)
    void decodingUndoesEncoding(Opcode opcode) {
        MachineInstruction original = opcode.isArithmetic() || opcode == Opcode.MOVE
                ? MachineInstruction.arithmetic(opcode, 7, 3, 5)
                : MachineInstruction.withValue(opcode, 7, opcode == Opcode.LOADI ? -5 : 40_000);
        assertThat(MachineInstruction.decode(original.encode())).isEqualTo(original);
    }

    @Test
    void runsTheExpressionsTheOriginalCompilerGotWrong() {
        assertOutput("""
                BEGIN
                INTEGER A, B, C, M, N
                INPUT A, B, C
                M = A/B+C
                N = A-B-C
                WRITE M, N
                END""", List.of(20, 5, 3), 7, 12);
    }

    @Test
    void handlesNumbersTooBigForAnInstruction() {
        assertOutput("BEGIN\nINTEGER A\nINPUT A\nWRITE A + 1000000\nEND", List.of(1), 1_000_001);
    }

    @Test
    void stopsOnDivisionByZeroWithOrWithoutOptimizing() {
        Compilation c = new Compiler().compile("BEGIN\nINTEGER A, B\nINPUT A\nB = 1 / A\nWRITE A\nEND");
        assertThat(run(c.baselineCode(), 0).error()).isEqualTo("Division by zero");
        assertThat(run(c.optimizedCode(), 0).error()).isEqualTo("Division by zero");
    }

    @Test
    void compilesLongProgramsQuickly() {
        String names = "A, B, C, D, E, F, G, Z";
        String source = "BEGIN\nINTEGER " + names + "\nINPUT " + names
                + ("\nZ = " + "-".repeat(200) + "Z").repeat(23) + "\nWRITE " + names + "\nEND";
        assertTimeout(Duration.ofSeconds(2), () -> new Compiler().compile(source));
    }

    @Test
    void stopsWhenInputRunsOut() {
        Compilation c = new Compiler().compile("BEGIN\nINTEGER A\nINPUT A\nWRITE A\nEND");
        assertThat(run(c.optimizedCode()).error()).isEqualTo("Not enough input values");
    }
}

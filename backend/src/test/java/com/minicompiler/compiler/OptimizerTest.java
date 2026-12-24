package com.minicompiler.compiler;

import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.IrGenerator;
import com.minicompiler.compiler.lexer.Lexer;
import com.minicompiler.compiler.optimizer.Optimizer;
import com.minicompiler.compiler.parser.Parser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OptimizerTest {

    private static List<Instruction> ir(String body) {
        List<Diagnostic> diagnostics = new ArrayList<>();
        var program = new Parser(new Lexer("BEGIN\n" + body + "\nEND", diagnostics).tokenize(), diagnostics).parse();
        assertThat(diagnostics).isEmpty();
        return new IrGenerator().generate(program);
    }

    private static List<String> optimized(String body) {
        return new Optimizer().optimize(ir(body)).code().stream().map(Object::toString).toList();
    }

    @Test
    void generatesOneOperationPerInstruction() {
        assertThat(ir("INPUT A, B, C\nM = A/B+C\nWRITE M")).extracting(Object::toString).containsExactly(
                "A.1 = input", "B.1 = input", "C.1 = input",
                "t1 = A.1 / B.1", "t2 = t1 + C.1", "M.1 = t2", "output M.1");
    }

    @Test
    void givesEachAssignmentItsOwnVersion() {
        assertThat(ir("A = 1\nA = A + 1")).extracting(Object::toString)
                .containsExactly("A.1 = 1", "t1 = A.1 + 1", "A.2 = t1");
    }

    @Test
    void foldsConstantsThroughVariables() {
        assertThat(optimized("A = 2 + 3\nB = A * 4\nWRITE B")).containsExactly("output 20");
    }

    @Test
    void reusesRepeatedWorkEvenWhenSwapped() {
        assertThat(optimized("INPUT A, B\nWRITE A * B\nWRITE B * A")).containsExactly(
                "A.1 = input", "B.1 = input", "t1 = A.1 * B.1", "output t1", "output t1");
    }

    @Test
    void doesNotReuseAValueAfterItsVariableChanges() {
        assertThat(optimized("INPUT A\nB = A + 1\nINPUT A\nC = A + 1\nWRITE B\nWRITE C"))
                .filteredOn(line -> line.contains("+")).hasSize(2);
    }

    @Test
    void longChainsDoNotNeedAPassPerLink() {
        String constants = "A = 1" + "\nA = A + 1".repeat(300) + "\nWRITE A";
        assertThat(new Optimizer().optimize(ir(constants)).steps()).hasSizeLessThan(5);

        String sum = "A" + " + A".repeat(190);
        String repeated = "INPUT A\nB = " + sum + "\nC = " + sum + "\nWRITE B, C";
        assertThat(new Optimizer().optimize(ir(repeated)).steps()).hasSizeLessThan(5);
    }

    @Test
    void keepsTheRecordingShortWhenManyRoundsAreNeeded() {
        String source = "INPUT X\nY = X" + "\nY = X - Y + X".repeat(100) + "\nWRITE Y";
        assertThat(new Optimizer().optimize(ir(source)).steps()).hasSizeLessThanOrEqualTo(12);
    }

    @Test
    void removesResultsNobodyReads() {
        assertThat(optimized("INPUT A\nB = A * 2\nWRITE A")).containsExactly("A.1 = input", "output A.1");
    }

    @Test
    void keepsAnUnusedDivisionThatCouldFail() {
        assertThat(optimized("INPUT A\nB = 1 / A * 0\nWRITE B"))
                .containsExactly("A.1 = input", "t1 = 1 / A.1", "output 0");
        assertThat(optimized("INPUT A\nB = A / 2")).containsExactly("A.1 = input");
    }
}

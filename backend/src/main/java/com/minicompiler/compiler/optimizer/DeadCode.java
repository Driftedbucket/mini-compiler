package com.minicompiler.compiler.optimizer;

import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.Operand;
import com.minicompiler.compiler.ir.Operand.Constant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Walks backwards from the outputs and drops anything that never reaches one. */
final class DeadCode implements Pass {

    @Override
    public String title() {
        return "Dead code removal";
    }

    @Override
    public String explanation() {
        return "Deletes results that nothing reads.";
    }

    @Override
    public List<Instruction> run(List<Instruction> code) {
        Set<Operand> needed = new HashSet<>();
        List<Instruction> kept = new ArrayList<>();
        for (Instruction instruction : code.reversed()) {
            if (hasEffect(instruction) || needed.contains(instruction.target())) {
                needed.addAll(instruction.operands());
                kept.add(instruction);
            }
        }
        Collections.reverse(kept);
        return kept;
    }

    /** Input and output are visible outside the program, and a division that might fail must still fail. */
    private static boolean hasEffect(Instruction instruction) {
        return switch (instruction) {
            case Instruction.Read read -> true;
            case Instruction.Write write -> true;
            case Instruction.Copy copy -> false;
            case Instruction.Binary binary -> binary.operator() == Operator.DIVIDE
                    && !(binary.right() instanceof Constant(int divisor) && divisor != 0);
        };
    }
}

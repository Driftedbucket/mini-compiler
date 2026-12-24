package com.minicompiler.compiler.optimizer;

import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.Instruction.Binary;
import com.minicompiler.compiler.ir.Instruction.Copy;
import com.minicompiler.compiler.ir.Operand;
import com.minicompiler.compiler.ir.Operand.Constant;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Does arithmetic on known numbers now, and simplifies cases such as x + 0 and x * 1. */
final class ConstantFolding implements Pass {

    @Override
    public String title() {
        return "Constant folding";
    }

    @Override
    public String explanation() {
        return "Works out sums that don't depend on input, so the CPU doesn't have to.";
    }

    @Override
    public List<Instruction> run(List<Instruction> code) {
        // Remembering constants found so far lets a long chain fold in one pass instead of one pass per link.
        Map<Operand, Operand> constants = new HashMap<>();
        List<Instruction> result = new ArrayList<>();
        for (Instruction instruction : code) {
            Instruction folded = fold(instruction.mapOperands(operand -> constants.getOrDefault(operand, operand)));
            if (folded instanceof Copy copy && copy.source() instanceof Constant) {
                constants.put(copy.target(), copy.source());
            }
            result.add(folded);
        }
        return result;
    }

    private static Instruction fold(Instruction instruction) {
        if (instruction instanceof Binary binary) {
            Operand result = simplify(binary.operator(), binary.left(), binary.right());
            if (result != null) {
                return new Copy(binary.id(), binary.line(), binary.target(), result);
            }
        }
        return instruction;
    }

    /** Returns the simpler value, or null if there is none. */
    private static Operand simplify(Operator operator, Operand left, Operand right) {
        if (left instanceof Constant(int a) && right instanceof Constant(int b)) {
            boolean dividesByZero = operator == Operator.DIVIDE && b == 0;
            return dividesByZero ? null : new Constant(operator.apply(a, b)); // The failure must stay at run time.
        }
        return switch (operator) {
            case ADD -> is(left, 0) ? right : is(right, 0) ? left : null;
            case SUBTRACT -> is(right, 0) ? left : left.equals(right) ? new Constant(0) : null;
            case MULTIPLY -> is(left, 0) || is(right, 0) ? new Constant(0)
                    : is(left, 1) ? right : is(right, 1) ? left : null;
            // x / x and 0 / x are left alone because x might be zero.
            case DIVIDE -> is(right, 1) ? left : null;
        };
    }

    private static boolean is(Operand operand, int value) {
        return operand instanceof Constant(int actual) && actual == value;
    }
}

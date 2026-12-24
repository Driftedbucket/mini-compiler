package com.minicompiler.compiler.optimizer;

import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.Instruction.Binary;
import com.minicompiler.compiler.ir.Instruction.Copy;
import com.minicompiler.compiler.ir.Operand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Computes a repeated expression once. A + B and B + A count as the same expression. */
final class CommonSubexpressions implements Pass {

    private record Key(Operator operator, Operand left, Operand right) {
        static Key of(Binary binary) {
            Operand left = binary.left();
            Operand right = binary.right();
            boolean swap = binary.operator().isCommutative() && left.toString().compareTo(right.toString()) > 0;
            return swap ? new Key(binary.operator(), right, left) : new Key(binary.operator(), left, right);
        }
    }

    @Override
    public String title() {
        return "Common subexpressions";
    }

    @Override
    public String explanation() {
        return "Spots work that was already done and reuses the answer.";
    }

    @Override
    public List<Instruction> run(List<Instruction> code) {
        Map<Key, Operand> computed = new HashMap<>();
        // Later instructions use the earlier result straight away, so repeated chains match in one pass.
        Map<Operand, Operand> replaced = new HashMap<>();
        List<Instruction> result = new ArrayList<>();
        for (Instruction original : code) {
            Instruction instruction = original.mapOperands(operand -> replaced.getOrDefault(operand, operand));
            if (instruction instanceof Binary binary) {
                Operand earlier = computed.putIfAbsent(Key.of(binary), binary.target());
                if (earlier != null) {
                    replaced.put(binary.target(), earlier);
                    result.add(new Copy(binary.id(), binary.line(), binary.target(), earlier));
                    continue;
                }
            }
            result.add(instruction);
        }
        return result;
    }
}

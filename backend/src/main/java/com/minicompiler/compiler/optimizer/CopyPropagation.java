package com.minicompiler.compiler.optimizer;

import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.Operand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** After x = y, reads y directly wherever x was used. Safe because no value is ever reassigned. */
final class CopyPropagation implements Pass {

    @Override
    public String title() {
        return "Copy propagation";
    }

    @Override
    public String explanation() {
        return "Skips the middleman: uses the original value instead of a copy of it.";
    }

    @Override
    public List<Instruction> run(List<Instruction> code) {
        Map<Operand, Operand> originals = new HashMap<>();
        List<Instruction> result = new ArrayList<>();
        for (Instruction instruction : code) {
            Instruction updated = instruction.mapOperands(operand -> originals.getOrDefault(operand, operand));
            if (updated instanceof Instruction.Copy copy) {
                originals.put(copy.target(), copy.source());
            }
            result.add(updated);
        }
        return result;
    }
}

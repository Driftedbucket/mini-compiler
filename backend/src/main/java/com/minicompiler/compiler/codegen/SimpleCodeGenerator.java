package com.minicompiler.compiler.codegen;

import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.Operand;
import com.minicompiler.compiler.machine.MachineInstruction;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.Opcode;

import java.util.List;

/**
 * The baseline, like the original coursework version: load operands, do the operation, store the result.
 * Only for unoptimized code. There, a new version of a variable always replaces the old one, so both can
 * share one memory cell.
 */
public final class SimpleCodeGenerator implements CodeGenerator {

    @Override
    public MachineProgram generate(List<Instruction> code) {
        Assembler assembler = new Assembler();
        for (Instruction instruction : code) {
            assembler.startInstruction(instruction);
            switch (instruction) {
                case Instruction.Read read -> {
                    assembler.emit(MachineInstruction.of(Opcode.IN, 0));
                    assembler.store(0, cell(read.target()));
                }
                case Instruction.Copy copy -> {
                    load(assembler, 0, copy.source());
                    assembler.store(0, cell(copy.target()));
                }
                case Instruction.Binary binary -> {
                    load(assembler, 0, binary.left());
                    load(assembler, 1, binary.right());
                    assembler.emit(MachineInstruction.arithmetic(Assembler.opcodeFor(binary.operator()), 0, 0, 1));
                    assembler.store(0, cell(binary.target()));
                }
                case Instruction.Write write -> {
                    load(assembler, 0, write.source());
                    assembler.emit(MachineInstruction.of(Opcode.OUT, 0));
                }
            }
        }
        return assembler.finish();
    }

    private static void load(Assembler assembler, int register, Operand operand) {
        if (operand instanceof Operand.Constant(int value)) {
            assembler.loadConstant(register, value);
        } else {
            assembler.load(register, cell(operand));
        }
    }

    /** The dot keeps temporary t1 apart from a variable the user called t1. */
    private static String cell(Operand operand) {
        return operand instanceof Operand.Variable variable ? variable.name() : "." + operand;
    }
}

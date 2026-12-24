package com.minicompiler.compiler.codegen;

import com.minicompiler.compiler.ast.Operator;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.machine.MachineInstruction;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.MachineProgram.Cell;
import com.minicompiler.compiler.machine.MachineProgram.Line;
import com.minicompiler.compiler.machine.Opcode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Collects instructions and hands out memory addresses. Shared by both code generators. */
final class Assembler {

    private final List<Line> code = new ArrayList<>();
    private final List<Cell> memory = new ArrayList<>();
    private final Map<String, Integer> addresses = new HashMap<>();
    private int sourceLine = 0;
    private int irId = 0;

    void startInstruction(Instruction instruction) {
        sourceLine = instruction.line();
        irId = instruction.id();
    }

    void emit(MachineInstruction instruction) {
        code.add(new Line(instruction, sourceLine, irId));
    }

    void load(int register, String cell) {
        emit(MachineInstruction.withValue(Opcode.LOAD, register, address(cell, 0)));
    }

    void store(int register, String cell) {
        emit(MachineInstruction.withValue(Opcode.STORE, register, address(cell, 0)));
    }

    /** Small numbers fit inside the instruction. Larger ones are placed in memory before the program starts. */
    void loadConstant(int register, int value) {
        if (value == (short) value) {
            emit(MachineInstruction.withValue(Opcode.LOADI, register, value));
        } else {
            emit(MachineInstruction.withValue(Opcode.LOAD, register, address("#" + value, value)));
        }
    }

    MachineProgram finish() {
        sourceLine = 0;
        irId = 0;
        emit(MachineInstruction.of(Opcode.HALT, 0));
        return new MachineProgram(List.copyOf(code), List.copyOf(memory));
    }

    static Opcode opcodeFor(Operator operator) {
        return switch (operator) {
            case ADD -> Opcode.ADD;
            case SUBTRACT -> Opcode.SUB;
            case MULTIPLY -> Opcode.MUL;
            case DIVIDE -> Opcode.DIV;
        };
    }

    private int address(String cell, int initialValue) {
        return addresses.computeIfAbsent(cell, name -> {
            memory.add(new Cell(name, initialValue));
            return memory.size() - 1;
        });
    }
}

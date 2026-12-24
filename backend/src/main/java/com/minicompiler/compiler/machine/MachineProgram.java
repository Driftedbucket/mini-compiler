package com.minicompiler.compiler.machine;

import java.util.List;

/** Machine code plus the memory it needs. */
public record MachineProgram(List<Line> code, List<Cell> memory) {

    /** {@code sourceLine} and {@code irId} are 0 for the final HALT. */
    public record Line(MachineInstruction instruction, int sourceLine, int irId) { }

    /** The list index is the address. */
    public record Cell(String name, int initialValue) { }

    public int[] words() {
        return code.stream().mapToInt(line -> line.instruction().encode()).toArray();
    }

    public String assembly(MachineInstruction i) {
        String target = "R" + i.register();
        return switch (i.opcode()) {
            case HALT -> "HALT";
            case LOAD, STORE -> i.opcode() + " " + target + ", [" + memory.get(i.value()).name() + "]";
            case LOADI -> "LOADI " + target + ", " + i.value();
            case MOVE -> "MOVE " + target + ", R" + i.left();
            case ADD, SUB, MUL, DIV -> i.opcode() + " " + target + ", R" + i.left() + ", R" + i.right();
            case IN, OUT -> i.opcode() + " " + target;
        };
    }
}

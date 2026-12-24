package com.minicompiler.compiler.machine;

/**
 * The instruction set. Cycle costs are a simple made-up model, not a real CPU:
 * they just make memory and division expensive, as they are on real hardware.
 */
public enum Opcode {
    HALT(1), LOAD(4), STORE(4), LOADI(1), MOVE(1), ADD(1), SUB(1), MUL(3), DIV(10), IN(1), OUT(1);

    private final int cycles;

    Opcode(int cycles) {
        this.cycles = cycles;
    }

    public int cycles() {
        return cycles;
    }

    public boolean isArithmetic() {
        return this == ADD || this == SUB || this == MUL || this == DIV;
    }
}

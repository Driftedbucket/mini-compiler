package com.minicompiler.compiler.machine;

/**
 * One 32-bit instruction. Two layouts share the same opcode and first register position:
 *
 * <pre>
 * arithmetic, MOVE:       opcode(8) register(4) left(4) right(4) unused(12)
 * everything else:        opcode(8) register(4) unused(4) value(16)
 * </pre>
 *
 * {@code value} is a memory address, or a signed number for LOADI.
 */
public record MachineInstruction(Opcode opcode, int register, int left, int right, int value) {

    public static final int REGISTERS = 8;

    public static MachineInstruction arithmetic(Opcode opcode, int target, int left, int right) {
        return new MachineInstruction(opcode, target, left, right, 0);
    }

    public static MachineInstruction withValue(Opcode opcode, int register, int value) {
        return new MachineInstruction(opcode, register, 0, 0, value);
    }

    public static MachineInstruction of(Opcode opcode, int register) {
        return withValue(opcode, register, 0);
    }

    public boolean usesRegisterLayout() {
        return opcode.isArithmetic() || opcode == Opcode.MOVE;
    }

    public int encode() {
        int word = opcode.ordinal() << 24 | register << 20;
        return usesRegisterLayout() ? word | left << 16 | right << 12 : word | value & 0xFFFF;
    }

    public static MachineInstruction decode(int word) {
        int code = word >>> 24;
        Opcode[] opcodes = Opcode.values();
        if (code >= opcodes.length) {
            throw new IllegalArgumentException("Unknown opcode " + code);
        }
        Opcode opcode = opcodes[code];
        int register = word >>> 20 & 0xF;
        if (opcode.isArithmetic() || opcode == Opcode.MOVE) {
            return arithmetic(opcode, register, word >>> 16 & 0xF, word >>> 12 & 0xF);
        }
        int value = opcode == Opcode.LOADI ? (short) word : word & 0xFFFF;
        return withValue(opcode, register, value);
    }
}

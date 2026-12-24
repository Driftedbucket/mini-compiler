package com.minicompiler.compiler.codegen;

import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.Operand;
import com.minicompiler.compiler.machine.MachineInstruction;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.Opcode;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Keeps values in registers. Memory is only for numbers too big for an instruction, and for when all
 * eight registers are full.
 * When one has to go, it evicts the value whose next use is furthest away (Belady's rule).
 * The compiler can see every future use because the code has no branches.
 */
public final class RegisterCodeGenerator implements CodeGenerator {

    private static final int NONE = -1;
    private static final int NEVER = Integer.MAX_VALUE;

    private final Operand[] registers = new Operand[MachineInstruction.REGISTERS];
    private final Set<Operand> inMemory = new HashSet<>();
    /** Every position where each value is read. */
    private final Map<Operand, TreeSet<Integer>> uses = new HashMap<>();
    private Assembler assembler;

    @Override
    public MachineProgram generate(List<Instruction> code) {
        assembler = new Assembler();
        Arrays.fill(registers, null);
        inMemory.clear();
        uses.clear();
        for (int i = 0; i < code.size(); i++) {
            for (Operand operand : code.get(i).operands()) {
                uses.computeIfAbsent(operand, key -> new TreeSet<>()).add(i);
            }
        }

        for (int i = 0; i < code.size(); i++) {
            assembler.startInstruction(code.get(i));
            switch (code.get(i)) {
                case Instruction.Read read -> {
                    int target = define(read.target(), i);
                    assembler.emit(MachineInstruction.of(Opcode.IN, target));
                }
                case Instruction.Copy copy -> {
                    int source = bring(copy.source(), i);
                    int target = define(copy.target(), i);
                    assembler.emit(MachineInstruction.arithmetic(Opcode.MOVE, target, source, 0));
                }
                case Instruction.Binary binary -> {
                    int left = bring(binary.left(), i);
                    int right = bring(binary.right(), i);
                    int target = define(binary.target(), i);
                    assembler.emit(MachineInstruction.arithmetic(
                            Assembler.opcodeFor(binary.operator()), target, left, right));
                }
                case Instruction.Write write ->
                        assembler.emit(MachineInstruction.of(Opcode.OUT, bring(write.source(), i)));
            }
            forgetUnneeded(i + 1);
        }
        return assembler.finish();
    }

    /**
     * Makes sure a value is in a register. This cannot evict the other operand of the same instruction,
     * because that one's next use is right now, which is never the furthest.
     */
    private int bring(Operand operand, int at) {
        for (int r = 0; r < registers.length; r++) {
            if (operand.equals(registers[r])) {
                return r;
            }
        }
        int register = freeRegister(at);
        if (operand instanceof Operand.Constant(int value)) {
            assembler.loadConstant(register, value);
        } else {
            assembler.load(register, operand.toString());
        }
        registers[register] = operand;
        return register;
    }

    /** Picks the register for a new result. It may reuse an operand's register if this was its last use. */
    private int define(Operand target, int at) {
        forgetUnneeded(at + 1);
        int register = freeRegister(at + 1);
        registers[register] = target;
        return register;
    }

    private int freeRegister(int from) {
        int furthest = NONE;
        int furthestUse = NONE;
        for (int r = 0; r < registers.length; r++) {
            if (registers[r] == null) {
                return r;
            }
            int use = nextUse(registers[r], from);
            if (use > furthestUse) {
                furthest = r;
                furthestUse = use;
            }
        }
        Operand evicted = registers[furthest];
        // Constants can be loaded again, and a value never changes, so one store is always enough.
        if (!(evicted instanceof Operand.Constant) && inMemory.add(evicted)) {
            assembler.store(furthest, evicted.toString());
        }
        return furthest;
    }

    private void forgetUnneeded(int from) {
        for (int r = 0; r < registers.length; r++) {
            if (registers[r] != null && nextUse(registers[r], from) == NEVER) {
                registers[r] = null;
            }
        }
    }

    private int nextUse(Operand operand, int from) {
        TreeSet<Integer> positions = uses.get(operand);
        Integer next = positions == null ? null : positions.ceiling(from);
        return next == null ? NEVER : next;
    }
}

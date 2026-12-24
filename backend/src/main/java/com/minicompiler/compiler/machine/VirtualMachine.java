package com.minicompiler.compiler.machine;

import com.minicompiler.compiler.machine.MachineProgram.Cell;

import java.util.ArrayList;
import java.util.List;

/**
 * Fetches, decodes and executes 32-bit words, and records every step.
 * Programs have no jumps, so they always finish and the recording is never longer than the program.
 */
public final class VirtualMachine {

    /**
     * What one instruction did. Fields that do not apply are null.
     * {@code register} is the one written, and {@code address} is the memory cell read or written.
     */
    public record Step(int pc, Integer register, Integer address, Integer value, Integer output, int cycles) { }

    /** {@code error} is null when the program ran to the end. */
    public record Run(List<Step> steps, List<Integer> output, int cycles, String error) { }

    public Run run(int[] words, List<Cell> cells, List<Integer> inputs) {
        int[] registers = new int[MachineInstruction.REGISTERS];
        int[] memory = cells.stream().mapToInt(Cell::initialValue).toArray();
        List<Step> steps = new ArrayList<>();
        List<Integer> output = new ArrayList<>();
        int cycles = 0;
        int nextInput = 0;

        for (int pc = 0; pc < words.length; pc++) {
            MachineInstruction i = MachineInstruction.decode(words[pc]);
            cycles += i.opcode().cycles();
            Integer target = i.register();
            Integer address = null;
            Integer value = null;
            Integer printed = null;

            switch (i.opcode()) {
                case HALT -> {
                    steps.add(new Step(pc, null, null, null, null, cycles));
                    return new Run(steps, output, cycles, null);
                }
                case LOAD -> {
                    address = i.value();
                    value = memory[address];
                }
                case STORE -> {
                    target = null;
                    address = i.value();
                    value = registers[i.register()];
                    memory[address] = value;
                }
                case LOADI -> value = i.value();
                case MOVE -> value = registers[i.left()];
                case ADD -> value = registers[i.left()] + registers[i.right()];
                case SUB -> value = registers[i.left()] - registers[i.right()];
                case MUL -> value = registers[i.left()] * registers[i.right()];
                case DIV -> {
                    if (registers[i.right()] == 0) {
                        return new Run(steps, output, cycles, failure(pc, "Division by zero", steps, cycles));
                    }
                    value = registers[i.left()] / registers[i.right()];
                }
                case IN -> {
                    if (nextInput == inputs.size()) {
                        return new Run(steps, output, cycles, failure(pc, "Not enough input values", steps, cycles));
                    }
                    value = inputs.get(nextInput++);
                }
                case OUT -> {
                    target = null;
                    printed = registers[i.register()];
                    output.add(printed);
                }
            }
            if (target != null) {
                registers[target] = value;
            }
            steps.add(new Step(pc, target, address, value, printed, cycles));
        }
        throw new IllegalStateException("Program has no HALT");
    }

    /** Records the instruction that failed, so the UI can stop on it. */
    private static String failure(int pc, String message, List<Step> steps, int cycles) {
        steps.add(new Step(pc, null, null, null, null, cycles));
        return message;
    }
}

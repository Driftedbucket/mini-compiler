package com.minicompiler.compiler.optimizer;

import com.minicompiler.compiler.ir.Instruction;

import java.util.ArrayList;
import java.util.List;

/** Repeats the passes until none of them changes anything, since each one can open the way for another. */
public final class Optimizer {

    private static final List<Pass> PASSES =
            List.of(new ConstantFolding(), new CopyPropagation(), new CommonSubexpressions(), new DeadCode());

    /** Keeps the recording small whatever the program. Later passes still run, but share one last step. */
    static final int MAX_STEPS = 40;

    /** The code after one pass that changed something. */
    public record Step(String title, String explanation, List<Instruction> code) { }

    public record Result(List<Instruction> code, List<Step> steps) { }

    public Result optimize(List<Instruction> code) {
        List<Step> steps = new ArrayList<>();
        List<Instruction> current = code;
        boolean changed;
        do {
            changed = false;
            for (Pass pass : PASSES) {
                List<Instruction> next = pass.run(current);
                if (!next.equals(current)) {
                    if (steps.size() < MAX_STEPS) {
                        steps.add(new Step(pass.title(), pass.explanation(), next));
                    } else {
                        steps.set(MAX_STEPS - 1, new Step("Remaining passes",
                                "Repeats the same passes until nothing changes.", next));
                    }
                    current = next;
                    changed = true;
                }
            }
        } while (changed);
        return new Result(current, steps);
    }
}

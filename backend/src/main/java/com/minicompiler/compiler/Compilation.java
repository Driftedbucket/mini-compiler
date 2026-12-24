package com.minicompiler.compiler;

import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.optimizer.Optimizer;
import com.minicompiler.compiler.semantic.Symbol;

import java.util.List;

/** The output of every stage. Stages that did not run because of an earlier error are null. */
public record Compilation(List<Diagnostic> diagnostics, List<Token> tokens, Program program, List<Symbol> symbols,
                          List<Instruction> ir, Optimizer.Result optimized,
                          MachineProgram baselineCode, MachineProgram optimizedCode) {

    public boolean succeeded() {
        return diagnostics.stream().noneMatch(Diagnostic::isError);
    }
}

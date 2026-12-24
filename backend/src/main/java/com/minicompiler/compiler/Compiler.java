package com.minicompiler.compiler;

import com.minicompiler.compiler.ast.Program;
import com.minicompiler.compiler.codegen.RegisterCodeGenerator;
import com.minicompiler.compiler.codegen.SimpleCodeGenerator;
import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.ir.IrGenerator;
import com.minicompiler.compiler.lexer.Lexer;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.optimizer.Optimizer;
import com.minicompiler.compiler.parser.Parser;
import com.minicompiler.compiler.semantic.SemanticAnalyzer;
import com.minicompiler.compiler.semantic.Symbol;

import java.util.ArrayList;
import java.util.List;

/** Runs the stages in order, stopping at the first one that finds an error. */
public final class Compiler {

    public Compilation compile(String source) {
        List<Diagnostic> diagnostics = new ArrayList<>();

        List<Token> tokens = new Lexer(source, diagnostics).tokenize();
        if (hasErrors(diagnostics)) {
            return new Compilation(diagnostics, tokens, null, null, null, null, null, null);
        }
        Program program = new Parser(tokens, diagnostics).parse();
        if (hasErrors(diagnostics)) {
            return new Compilation(diagnostics, tokens, null, null, null, null, null, null);
        }
        List<Symbol> symbols = new SemanticAnalyzer(diagnostics).analyze(program);
        if (hasErrors(diagnostics)) {
            return new Compilation(diagnostics, tokens, program, symbols, null, null, null, null);
        }

        List<Instruction> ir = new IrGenerator().generate(program);
        Optimizer.Result optimized = new Optimizer().optimize(ir);
        return new Compilation(diagnostics, tokens, program, symbols, ir, optimized,
                new SimpleCodeGenerator().generate(ir),
                new RegisterCodeGenerator().generate(optimized.code()));
    }

    private static boolean hasErrors(List<Diagnostic> diagnostics) {
        return diagnostics.stream().anyMatch(Diagnostic::isError);
    }
}

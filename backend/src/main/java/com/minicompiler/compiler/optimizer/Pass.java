package com.minicompiler.compiler.optimizer;

import com.minicompiler.compiler.ir.Instruction;

import java.util.List;

/** One rewrite of the program. It must not change what the program prints or whether it fails. */
interface Pass {

    String title();

    String explanation();

    List<Instruction> run(List<Instruction> code);
}

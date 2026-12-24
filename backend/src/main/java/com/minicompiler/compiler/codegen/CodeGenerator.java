package com.minicompiler.compiler.codegen;

import com.minicompiler.compiler.ir.Instruction;
import com.minicompiler.compiler.machine.MachineProgram;

import java.util.List;

public interface CodeGenerator {

    MachineProgram generate(List<Instruction> code);
}

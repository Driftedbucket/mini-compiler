package com.minicompiler.compiler.ir;

import com.minicompiler.compiler.ast.Operator;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Three-address code in single assignment form: every target is written exactly once.
 * The id stays the same through every optimizer pass, which lets the UI animate one instruction changing.
 */
public sealed interface Instruction {

    int id();

    /** Source line this came from. */
    int line();

    /** The value this defines, or null for Write. */
    Operand target();

    List<Operand> operands();

    Instruction mapOperands(UnaryOperator<Operand> change);

    record Binary(int id, int line, Operand target, Operator operator, Operand left, Operand right)
            implements Instruction {
        @Override
        public List<Operand> operands() {
            return List.of(left, right);
        }

        @Override
        public Instruction mapOperands(UnaryOperator<Operand> change) {
            return new Binary(id, line, target, operator, change.apply(left), change.apply(right));
        }

        @Override
        public String toString() {
            return target + " = " + left + " " + operator.symbol() + " " + right;
        }
    }

    record Copy(int id, int line, Operand target, Operand source) implements Instruction {
        @Override
        public List<Operand> operands() {
            return List.of(source);
        }

        @Override
        public Instruction mapOperands(UnaryOperator<Operand> change) {
            return new Copy(id, line, target, change.apply(source));
        }

        @Override
        public String toString() {
            return target + " = " + source;
        }
    }

    record Read(int id, int line, Operand target) implements Instruction {
        @Override
        public List<Operand> operands() {
            return List.of();
        }

        @Override
        public Instruction mapOperands(UnaryOperator<Operand> change) {
            return this;
        }

        @Override
        public String toString() {
            return target + " = input";
        }
    }

    record Write(int id, int line, Operand source) implements Instruction {
        @Override
        public Operand target() {
            return null;
        }

        @Override
        public List<Operand> operands() {
            return List.of(source);
        }

        @Override
        public Instruction mapOperands(UnaryOperator<Operand> change) {
            return new Write(id, line, change.apply(source));
        }

        @Override
        public String toString() {
            return "output " + source;
        }
    }
}

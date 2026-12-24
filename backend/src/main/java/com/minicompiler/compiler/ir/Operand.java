package com.minicompiler.compiler.ir;

public sealed interface Operand {

    record Constant(int value) implements Operand {
        @Override
        public String toString() {
            return String.valueOf(value);
        }
    }

    /** One version of a source variable. Each assignment makes a new version, so A.1 never changes. */
    record Variable(String name, int version) implements Operand {
        @Override
        public String toString() {
            return name + "." + version;
        }
    }

    record Temporary(int number) implements Operand {
        @Override
        public String toString() {
            return "t" + number;
        }
    }
}

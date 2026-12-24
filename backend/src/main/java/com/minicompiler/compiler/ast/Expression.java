package com.minicompiler.compiler.ast;

import com.minicompiler.compiler.lexer.Token;

/** The token on each node gives its position for error messages. */
public sealed interface Expression {

    Token token();

    record Number(Token token, int value) implements Expression { }

    record Variable(Token token) implements Expression {
        public String name() {
            return token.text();
        }
    }

    record Negate(Token token, Expression operand) implements Expression { }

    record Binary(Token token, Operator operator, Expression left, Expression right) implements Expression { }
}

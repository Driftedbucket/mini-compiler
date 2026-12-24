package com.minicompiler.compiler.ast;

import com.minicompiler.compiler.lexer.Token;

import java.util.List;

public sealed interface Statement {

    Token token();

    default int line() {
        return token().line();
    }

    record Declare(Token token, List<Token> names) implements Statement { }

    record Input(Token token, List<Token> names) implements Statement { }

    record Assign(Token token, Token target, Expression value) implements Statement { }

    record Write(Token token, List<Expression> values) implements Statement { }
}

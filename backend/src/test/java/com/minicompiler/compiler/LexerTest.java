package com.minicompiler.compiler;

import com.minicompiler.compiler.lexer.Lexer;
import com.minicompiler.compiler.lexer.Token;
import com.minicompiler.compiler.lexer.TokenType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LexerTest {

    private final List<Diagnostic> diagnostics = new ArrayList<>();

    private List<Token> lex(String source) {
        return new Lexer(source, diagnostics).tokenize();
    }

    @Test
    void splitsAnExpressionWithoutSpaces() {
        assertThat(lex("M = A/B+12")).extracting(Token::text)
                .containsExactly("M", "=", "A", "/", "B", "+", "12", "");
        assertThat(diagnostics).isEmpty();
    }

    @Test
    void tellsKeywordsFromNames() {
        assertThat(lex("WRITE WRITEE a")).extracting(Token::type)
                .containsExactly(TokenType.WRITE, TokenType.NAME, TokenType.NAME, TokenType.END_OF_FILE);
    }

    @Test
    void tracksLinesAndColumns() {
        Token b = lex("BEGIN\r\n  LET b = 1").get(3);
        assertThat(b).isEqualTo(new Token(TokenType.NAME, "b", 2, 7));
    }

    @Test
    void reportsEveryBadCharacterAndCarriesOn() {
        assertThat(lex("a % b ;")).hasSize(3);
        assertThat(diagnostics).extracting(Diagnostic::column).containsExactly(3, 7);
    }

    @Test
    void reportsAnEmojiOnceAndIgnoresPastedSpaces() {
        assertThat(lex("a\u00a0= \ud83d\ude00 1")).extracting(Token::text).containsExactly("a", "=", "1", "");
        assertThat(diagnostics).singleElement().matches(d -> d.message().contains("\ud83d\ude00") && d.length() == 2);
    }

    @Test
    void limitsTheLengthOfNames() {
        lex("a".repeat(32));
        assertThat(diagnostics).isEmpty();
        lex("a".repeat(33));
        assertThat(diagnostics).singleElement().extracting(Diagnostic::message).isEqualTo("This name is too long");
    }

    @Test
    void rejectsNumbersThatDoNotFit() {
        lex("2147483648");
        assertThat(diagnostics).singleElement().extracting(Diagnostic::message).asString().contains("too large");
    }
}

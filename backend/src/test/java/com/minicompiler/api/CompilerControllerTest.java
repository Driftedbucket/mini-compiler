package com.minicompiler.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CompilerController.class)
class CompilerControllerTest {

    private static final String PROGRAM = "BEGIN\\nINTEGER A, B\\nINPUT A, B\\nWRITE A*B + A*B\\nEND";

    @Autowired
    private MockMvc mvc;

    private ResultActions send(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void compileReturnsEveryStage() throws Exception {
        send("/api/compile", "{\"source\":\"" + PROGRAM + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.succeeded").value(true))
                .andExpect(jsonPath("$.tokens[0].kind").value("keyword"))
                .andExpect(jsonPath("$.inputs", contains("A", "B")))
                .andExpect(jsonPath("$.statements[2].tree.children[0].label").value("+"))
                .andExpect(jsonPath("$.passes[0].title").value("Common subexpressions"))
                .andExpect(jsonPath("$.optimized.instructions[0].text").value("IN R0"))
                .andExpect(jsonPath("$.optimized.instructions[0].bits[0].bits").value("00001001"))
                .andExpect(jsonPath("$.optimized.instructions[0].bits[3].kind").value("unused"))
                .andExpect(jsonPath("$.baseline.instructions[1].bits[3].kind").value("value"));
    }

    @Test
    void compileReportsMistakesWithTheirPosition() throws Exception {
        send("/api/compile", "{\"source\":\"BEGIN\\nWRITEE A\\nEND\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.succeeded").value(false))
                .andExpect(jsonPath("$.diagnostics[0].stage").value("PARSER"))
                .andExpect(jsonPath("$.diagnostics[0].line").value(2))
                .andExpect(jsonPath("$.ir").doesNotExist());
    }

    @Test
    void runComparesBothVersions() throws Exception {
        send("/api/run", "{\"source\":\"" + PROGRAM + "\",\"inputs\":[3,4]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseline.output", contains(24)))
                .andExpect(jsonPath("$.optimized.output", contains(24)));
    }

    @Test
    void rejectsBadRequests() throws Exception {
        send("/api/run", "{\"source\":\"nonsense\",\"inputs\":[]}").andExpect(status().isUnprocessableContent());
        send("/api/run", "{\"source\":\"" + PROGRAM + "\",\"inputs\":[2.9, 1]}").andExpect(status().isBadRequest());
        send("/api/compile", "{\"source\":\"\"}").andExpect(status().isBadRequest());
        send("/api/compile", "{\"source\":\"" + "A".repeat(5_001) + "\"}").andExpect(status().isContentTooLarge());
    }
}

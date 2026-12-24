package com.minicompiler.api;

import com.minicompiler.compiler.Compilation;
import com.minicompiler.compiler.Compiler;
import com.minicompiler.compiler.machine.MachineProgram;
import com.minicompiler.compiler.machine.VirtualMachine;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api")
class CompilerController {

    static final int MAX_SOURCE_LENGTH = 5_000;

    record CompileRequest(String source) { }

    record RunRequest(String source, List<Integer> inputs) { }

    /** Both versions run on the same inputs so the UI can compare them. */
    record RunResponse(VirtualMachine.Run baseline, VirtualMachine.Run optimized) { }

    /** Source with mistakes is a normal result, so it returns 200 with diagnostics. */
    @PostMapping("/compile")
    CompileResponse compile(@RequestBody CompileRequest request) {
        return CompileResponse.from(compileSource(request.source()));
    }

    @PostMapping("/run")
    RunResponse run(@RequestBody RunRequest request) {
        Compilation compilation = compileSource(request.source());
        if (!compilation.succeeded()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "The program has errors");
        }
        List<Integer> inputs = request.inputs() == null ? List.of() : request.inputs();
        if (inputs.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Inputs must be whole numbers");
        }
        return new RunResponse(execute(compilation.baselineCode(), inputs),
                execute(compilation.optimizedCode(), inputs));
    }

    private static Compilation compileSource(String source) {
        if (source == null || source.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Source is empty");
        }
        if (source.length() > MAX_SOURCE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE,
                    "Source is longer than " + MAX_SOURCE_LENGTH + " characters");
        }
        return new Compiler().compile(source);
    }

    private static VirtualMachine.Run execute(MachineProgram program, List<Integer> inputs) {
        return new VirtualMachine().run(program.words(), program.memory(), inputs);
    }
}

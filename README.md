# Mini Compiler

Type a small program, press Enter, and watch it become machine code and run.

![An expression passing through every compiler stage, then running on the CPU](docs/images/demo.gif)

The compiler is written in plain Java, with no parser generator or compiler library. It produces its own 32-bit machine code, which runs on a virtual machine that is part of the project. A React app animates every stage, and you can pause, step backwards or scrub through any of them.

## The language

```
BEGIN
INTEGER A, B, C, M
INPUT A, B, C
LET M = A/B + C
WRITE M
END
```

- `INTEGER` declares variables, `INPUT` reads values and `WRITE` prints them. `LET` is optional.
- Expressions use `+ - * /`, brackets, negative values and whole numbers.
- Numbers are 32-bit, and division drops the remainder. The largest number you can type is 2147483647.
- Results that don't fit wrap around, as they do in Java.
- Names can be up to 32 characters long, and a program up to 5,000.
- Keywords are uppercase, and each statement goes on its own line.
- There are no loops or conditions, so every program runs from top to bottom once.

## The stages

| Stage | What it does |
| --- | --- |
| Tokens | Splits the text into words, numbers and symbols |
| Tree | Works out the structure, so `*` happens before `+` |
| Names | Checks every variable is declared and has a value before it is read |
| Steps | Flattens the tree into three-address code, where each value is assigned once |
| Optimize | Removes work the program doesn't need |
| Machine code | Assigns registers and encodes each instruction in 32 bits |
| Run | Executes the machine code and shows every value moving |

### Tree

Each variable keeps the same colour from the source to the CPU.

![Syntax tree for AREA = W*H + W*H](docs/images/tree.png)

### Optimize

Four passes repeat until nothing changes: constant folding, copy propagation, common subexpressions and dead code removal. Here `W*H` is only worked out once. The leftover copies are deleted by the next pass.

![The optimizer replacing repeated multiplications](docs/images/optimize.png)

### Machine code

![Instructions shown as coloured groups of bits](docs/images/machine-code.png)

### Run

Switch between the two versions to see why the optimized one is faster. This is the slow one, which stores every result in memory.

![Registers, memory and output part way through a program](docs/images/run.png)

### Errors

Mistakes are underlined as you type. The compiler reports what is wrong, where, and often what you meant.

![An undeclared variable, with a suggestion for the right name](docs/images/error.png)

## How much faster is it?

These are the example programs in the app, with inputs 12, 4 and 3. The baseline loads and stores every value in memory, as the original version did. The figures are cycles.

| Program | Baseline | Four passes only | Registers only | Both | Saved |
| --- | --- | --- | --- | --- | --- |
| Coursework | 103 | 87 | 21 | 19 | 82% |
| Repeated work | 155 | 64 | 29 | 12 | 92% |
| Constants | 82 | 6 | 28 | 6 | 93% |

"Optimized" in the app means both: the four passes, then keeping values in registers. On ordinary code such as Coursework, registers make most of the difference. "Repeated work" and "Constants" were written to show the passes off.

Cycles come from a simple cost model, not a real processor: memory access costs 4, multiplication 3, division 10 and everything else 1.

## Run it

You need Java 21 or newer and Node 22.12+ or 24. Maven is downloaded for you.

```bash
git clone https://github.com/Driftedbucket/mini-compiler.git
cd mini-compiler/backend
./mvnw spring-boot:run
```

Then, in a second terminal:

```bash
cd mini-compiler/web
npm install
npm run dev
```

Open http://localhost:5173. In Windows PowerShell, use `.\mvnw.cmd` instead of `./mvnw`.

## Tests

In `backend/`:

```bash
./mvnw test
```

In `web/`:

```bash
npm test
```

The most useful test is [RandomProgramTest](backend/src/test/java/com/minicompiler/compiler/RandomProgramTest.java). It generates 5,000 programs and runs each one three ways: by walking the syntax tree, as baseline machine code and as optimized machine code. All three must print the same output and agree on whether the program fails. The variables are named `t0`, `t1` and so on, because a variable called `t1` once shared memory with the compiler's own temporary `t1`.

## How it is built

```
backend/   Java 21 and Spring Boot
  compiler/    the compiler and virtual machine, with no Spring code
  api/         two endpoints: POST /api/compile and POST /api/run
web/       React, TypeScript and Motion
  lib/         timeline, tree layout and machine replay, all plain functions
  scenes/      one component per stage
legacy/    the original coursework version
```

Some decisions worth knowing about:

- **Each value is assigned once.** `A = A + 1` creates `A.2` from `A.1`. This keeps every optimizer pass short, because a value can never change behind its back.
- **Errors are never optimized away.** An unused division still runs if it might divide by zero, so both versions behave the same.
- **Registers are freed by looking ahead.** When all eight are full, the value whose next use is furthest away moves to memory, or is dropped if it is a constant.
- **The animation is a recording.** The server returns every step, and the screen is worked out from a step number. That is why going backwards works.

## Where it came from

This began as a team project for the compiler course CTE711S. That version is in [legacy/](legacy), with a few bugs fixed. The rewrite in `backend/` and the app in `web/` came later.

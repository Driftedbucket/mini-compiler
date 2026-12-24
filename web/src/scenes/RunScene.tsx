import { motion } from 'motion/react';
import { useLayoutEffect, useMemo, useRef, useState } from 'react';
import { Code } from '../colors';
import { flightsFor, registerNames, stateAfter, type Flight } from '../lib/machine';
import type { IrLine, MachineCode, Run } from '../lib/types';
import { useFollow } from '../useFollow';

const SYMBOLS: Record<string, string> = { ADD: '+', SUB: '−', MUL: '×', DIV: '÷' };

interface Props {
  code: MachineCode;
  ir: IrLine[];
  run: Run;
  otherRun: Run;
  optimized: boolean;
  onSwitch: (optimized: boolean) => void;
  inputs: number[];
  step: number;
  /** Seconds a value takes to fly from one place to another. */
  flightTime: number;
}

export function RunScene({ code, ir, run, otherRun, optimized, onSwitch, inputs, step, flightTime }: Props) {
  const machine = useRef<HTMLDivElement>(null);
  const list = useFollow(`${optimized}-${step}`);
  const now = run.steps[step - 1];
  const instruction = now && code.instructions[now.pc];

  const state = useMemo(() => stateAfter(code, run.steps, step), [code, run, step]);
  const names = useMemo(() => registerNames(code, ir, run.steps, step), [code, ir, run, step]);
  const flights = useMemo(
    () => (now && instruction ? flightsFor(instruction, now, stateAfter(code, run.steps, step - 1)) : []),
    [code, run, step, now, instruction],
  );
  const arrival = flightTime * (flights.some((flight) => flight.leg === 1) ? 2 : 1);
  const finished = step === run.steps.length;
  const cycles = now?.cycles ?? 0;

  return (
    <>
      <div className="versions" role="group" aria-label="Version to run">
        <button aria-pressed={!optimized} onClick={() => onSwitch(false)}>
          Not optimized <span>{cycleText((optimized ? otherRun : run).cycles)}</span>
        </button>
        <button aria-pressed={optimized} onClick={() => onSwitch(true)}>
          Optimized <span>{cycleText((optimized ? run : otherRun).cycles)}</span>
        </button>
      </div>

      <div className="cpu" ref={machine}>
        <ol className="listing program" ref={list}>
          {code.instructions.map((line, row) => (
            <li key={row} data-current={row === now?.pc} data-place={row === now?.pc ? 'code' : undefined}>
              <Code syntax="asm" text={line.text} />
            </li>
          ))}
        </ol>

        <div className="hardware">
          <section>
            <h3>Input</h3>
            <div className="tape" data-place="in">
              {inputs.slice(state.inputsUsed).map((value, i) => (
                <motion.span layout key={state.inputsUsed + i}>{value}</motion.span>
              ))}
              {inputs.length === state.inputsUsed && <em>empty</em>}
            </div>
          </section>

          <section>
            <h3>Registers</h3>
            <div className="registers">
              {state.registers.map((value, i) => (
                <div key={i} className="cell" data-place={`r${i}`} data-lit={now?.register === i}>
                  <span className="cell-name">
                    R{i} {names[i] && names[i] !== 'number' && <Code syntax="value" text={names[i]} />}
                  </span>
                  <Value value={value} changed={now?.register === i ? step : 0} delay={arrival} />
                </div>
              ))}
            </div>
          </section>

          <div className="alu-row">
            <motion.div
              key={step}
              className="alu"
              data-place="alu"
              data-on={!!instruction && instruction.opcode in SYMBOLS}
              animate={instruction && instruction.opcode in SYMBOLS ? { scale: [1, 1, 1.25, 1], rotate: [0, 0, 8, 0] } : {}}
              transition={{ duration: flightTime * 1.5 }}
            >
              {(instruction && SYMBOLS[instruction.opcode]) ?? ''}
            </motion.div>
            <p>{instruction ? describe(instruction.opcode) : 'The program is loaded. Nothing has run yet.'}</p>
            <p className="cycles"><strong>{cycles}</strong> {cycles === 1 ? 'cycle' : 'cycles'}</p>
          </div>

          <section>
            <h3>Memory</h3>
            {code.memory.length === 0 ? (
              <p className="note">Not needed. Every value fits in a register.</p>
            ) : (
              <div className="memory">
                {code.memory.map((cell, i) => (
                  <div key={i} className="cell" data-place={`m${i}`} data-lit={now?.address === i}>
                    <span className="cell-name"><Code syntax="value" text={cell.name} /></span>
                    <Value
                      value={state.memory[i]!}
                      changed={now?.address === i && instruction?.opcode === 'STORE' ? step : 0}
                      delay={arrival}
                    />
                  </div>
                ))}
              </div>
            )}
          </section>

          <section>
            <h3>Output</h3>
            <div className="tape output" data-place="out">
              {state.output.map((value, i) => (
                <motion.span
                  key={i}
                  initial={{ scale: 0 }}
                  animate={{ scale: 1 }}
                  transition={{ delay: arrival, type: 'spring', stiffness: 400, damping: 15 }}
                >
                  {value}
                </motion.span>
              ))}
              {state.output.length === 0 && <em>nothing yet</em>}
            </div>
          </section>
        </div>

        <Flights key={`${optimized}-${step}`} flights={flights} machine={machine} time={flightTime} />
      </div>

      {finished && <Verdict run={run} otherRun={otherRun} optimized={optimized} />}
    </>
  );
}

function describe(opcode: string): string {
  switch (opcode) {
    case 'LOAD': return 'Copy a value from memory into a register.';
    case 'STORE': return 'Copy a register into memory.';
    case 'LOADI': return 'Put a number straight into a register.';
    case 'MOVE': return 'Copy one register into another.';
    case 'IN': return 'Take the next input value.';
    case 'OUT': return 'Print a register.';
    case 'HALT': return 'Stop.';
    default: return 'Two registers go in, and one result comes out.';
  }
}

const cycleText = (cycles: number) => `${cycles} ${cycles === 1 ? 'cycle' : 'cycles'}`;

/** Shows a new value only once the flying copy has landed. */
function Value({ value, changed, delay }: { value: number | null; changed: number; delay: number }) {
  return (
    <motion.span
      key={changed}
      className="cell-value"
      data-long={String(value ?? '').length > 7}
      initial={changed ? { opacity: 0, scale: 1.5 } : false}
      animate={{ opacity: 1, scale: 1 }}
      transition={{ delay: changed ? delay : 0, duration: 0.15 }}
    >
      {value ?? ''}
    </motion.span>
  );
}

function Verdict({ run, otherRun, optimized }: { run: Run; otherRun: Run; optimized: boolean }) {
  if (run.error) {
    return <p className="verdict verdict-error" role="status">Stopped: {run.error.toLowerCase()}.</p>;
  }
  const [slow, fast] = optimized ? [otherRun.cycles, run.cycles] : [run.cycles, otherRun.cycles];
  const saved = Math.round((1 - fast / slow) * 100);
  return (
    <motion.p className="verdict" role="status" initial={{ y: 20, opacity: 0 }} animate={{ y: 0, opacity: 1 }}>
      {fast === slow
        ? `Finished in ${cycleText(fast)}. There was nothing to optimize.`
        : optimized
        ? `Finished in ${fast} cycles instead of ${slow}. Optimizing saved ${saved}%.`
        : `Finished in ${slow} cycles. The optimized version needs ${fast}.`}
    </motion.p>
  );
}

interface Path extends Flight {
  start: { x: number; y: number };
  end: { x: number; y: number };
}

/** Measures where each place is on screen, then flies the values between them. */
function Flights({ flights, machine, time }: {
  flights: Flight[];
  machine: React.RefObject<HTMLDivElement | null>;
  time: number;
}) {
  const [paths, setPaths] = useState<Path[]>([]);

  useLayoutEffect(() => {
    const box = machine.current;
    if (!box) return;
    const origin = box.getBoundingClientRect();
    const find = (place: string) => {
      const rect = box.querySelector(`[data-place="${place}"]`)?.getBoundingClientRect();
      return rect && { x: rect.x + rect.width / 2 - origin.x, y: rect.y + rect.height / 2 - origin.y };
    };
    setPaths(
      flights.flatMap((flight) => {
        const start = find(flight.from);
        const end = find(flight.to);
        return start && end ? [{ ...flight, start, end }] : [];
      }),
    );
    // Each step mounts a fresh copy of this component, so measuring once is enough.
  }, []);

  return paths.map(({ start, end, value, leg }, i) => (
    <motion.span
      key={i}
      className="flight"
      aria-hidden="true"
      initial={{ x: start.x, y: start.y, opacity: 0, scale: 0.6 }}
      animate={{
        x: [start.x, (start.x + end.x) / 2, end.x],
        y: [start.y, Math.min(start.y, end.y) - 30, end.y],
        opacity: [1, 1, 0],
        scale: [1, 1.25, 0.9],
      }}
      transition={{ duration: time, delay: leg * time, ease: 'easeInOut', opacity: { duration: time, delay: leg * time, times: [0, 0.9, 1] } }}
    >
      <span>{value}</span>
    </motion.span>
  ));
}

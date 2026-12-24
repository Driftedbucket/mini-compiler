import type { AsmLine, IrLine, MachineCode, VmStep } from './types';

export const REGISTER_COUNT = 8;

export interface MachineState {
  registers: (number | null)[];
  memory: number[];
  output: number[];
  inputsUsed: number;
}

/** Rebuilds the machine after a number of steps. This is what makes stepping backwards work. */
export function stateAfter(code: MachineCode, steps: VmStep[], count: number): MachineState {
  const state: MachineState = {
    registers: Array<number | null>(REGISTER_COUNT).fill(null),
    memory: code.memory.map((cell) => cell.initialValue),
    output: [],
    inputsUsed: 0,
  };
  for (const step of steps.slice(0, count)) {
    const opcode = code.instructions[step.pc]?.opcode;
    if (step.register !== null) state.registers[step.register] = step.value;
    if (opcode === 'STORE' && step.address !== null) state.memory[step.address] = step.value!;
    if (opcode === 'IN' && step.value !== null) state.inputsUsed++;
    if (step.output !== null) state.output.push(step.output);
  }
  return state;
}

/** A value travelling between two parts of the machine. Places look like "r0", "m3", "alu", "in" and "out". */
export interface Flight {
  from: string;
  to: string;
  value: number;
  /** 0 leaves straight away. 1 waits for the first leg to land. */
  leg: 0 | 1;
}

export function flightsFor(instruction: AsmLine, step: VmStep, before: MachineState): Flight[] {
  const registers = [...instruction.text.matchAll(/\bR(\d)/g)].map((match) => Number(match[1]));
  const first = registers[0] ?? 0;
  switch (instruction.opcode) {
    case 'LOAD':
      return [{ from: `m${step.address}`, to: `r${first}`, value: step.value!, leg: 0 }];
    case 'STORE':
      return [{ from: `r${first}`, to: `m${step.address}`, value: step.value!, leg: 0 }];
    case 'LOADI':
      return [{ from: 'code', to: `r${first}`, value: step.value!, leg: 0 }];
    case 'MOVE':
      return [{ from: `r${registers[1]}`, to: `r${first}`, value: step.value!, leg: 0 }];
    case 'IN':
      return step.value === null ? [] : [{ from: 'in', to: `r${first}`, value: step.value, leg: 0 }];
    case 'OUT':
      return [{ from: `r${first}`, to: 'out', value: step.output!, leg: 0 }];
    case 'ADD':
    case 'SUB':
    case 'MUL':
    case 'DIV': {
      const flights: Flight[] = registers.slice(1).map((register) => ({
        from: `r${register}`,
        to: 'alu',
        value: before.registers[register] ?? 0,
        leg: 0,
      }));
      if (step.value !== null) flights.push({ from: 'alu', to: `r${first}`, value: step.value, leg: 1 });
      return flights;
    }
    default:
      return [];
  }
}

/** Which value each register holds, such as "A.1". Null while it has never been written. */
export function registerNames(code: MachineCode, ir: IrLine[], steps: VmStep[], count: number): (string | null)[] {
  const targets = new Map(ir.map((line) => [line.id, line.text.split(' = ')[0]!]));
  const names = Array<string | null>(REGISTER_COUNT).fill(null);
  for (const step of steps.slice(0, count)) {
    const instruction = code.instructions[step.pc];
    if (!instruction || step.register === null) continue;
    if (instruction.opcode === 'LOAD') names[step.register] = code.memory[step.address!]!.name;
    else if (instruction.opcode === 'LOADI') names[step.register] = 'number';
    else names[step.register] = targets.get(instruction.irId) ?? null;
  }
  return names;
}

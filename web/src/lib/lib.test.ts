import { describe, expect, it } from 'vitest';
import { flightsFor, stateAfter } from './machine';
import { comparePass } from './passes';
import { programFor } from './programs';
import { back, delay, forward } from './timeline';
import { layOut } from './tree';
import type { AsmLine, MachineCode, TreeNode, VmStep } from './types';

const leaf = (label: string): TreeNode => ({ kind: 'name', label, children: [] });
const asm = (text: string): AsmLine => ({ text, opcode: text.split(' ')[0]!, line: 1, irId: 1, bits: [] });

describe('programFor', () => {
  it('declares and asks for each variable once', () => {
    expect(programFor('A*A + b')).toBe('BEGIN\nINTEGER A, b, RESULT\nINPUT A, b\nLET RESULT = A*A + b\nWRITE RESULT\nEND');
  });

  it('skips INPUT when there are no variables, and avoids a name clash', () => {
    expect(programFor('1 + 2')).not.toContain('INPUT');
    expect(programFor('RESULT + 1')).toContain('LET RESULT_ = RESULT + 1');
  });
});

describe('timeline', () => {
  const lengths = [2, 0, 1];

  it('plays every scene and goes back the same way', () => {
    const seen = [{ scene: 0, step: 0 }];
    for (let next = forward(seen[0]!, lengths); next; next = forward(next, lengths)) seen.push(next);
    expect(seen.at(-1)).toEqual({ scene: 2, step: 1 });

    const reversed = [seen.at(-1)!];
    for (let next = back(reversed[0]!, lengths); next; next = back(next, lengths)) reversed.push(next);
    expect(reversed.reverse()).toEqual(seen);
  });

  it('runs long scenes faster and respects speed', () => {
    expect(delay({ scene: 0, step: 0 }, [1000], 1)).toBe(5);
    expect(delay({ scene: 0, step: 0 }, [10], 2)).toBe(55);
  });
});

describe('layOut', () => {
  it('centres parents and reveals children first', () => {
    const { nodes, width, height } = layOut({ kind: 'operator', label: '+', children: [leaf('A'), leaf('B')] });
    expect(nodes.map((n) => [n.node.label, n.x, n.y])).toEqual([['A', 0, 1], ['B', 1, 1], ['+', 0.5, 0]]);
    expect([width, height]).toEqual([2, 2]);
  });
});

describe('machine', () => {
  const code: MachineCode = {
    instructions: [asm('IN R0'), asm('STORE R0, [A]'), asm('ADD R1, R0, R0'), asm('OUT R1')],
    memory: [{ name: 'A', initialValue: 0 }],
  };
  const step = (pc: number, rest: Partial<VmStep>): VmStep =>
    ({ pc, register: null, address: null, value: null, output: null, cycles: 0, ...rest });
  const steps = [
    step(0, { register: 0, value: 7 }),
    step(1, { address: 0, value: 7 }),
    step(2, { register: 1, value: 14 }),
    step(3, { output: 14 }),
  ];

  it('rebuilds the state at any step', () => {
    expect(stateAfter(code, steps, 1)).toMatchObject({ memory: [0], output: [], inputsUsed: 1 });
    expect(stateAfter(code, steps, 4)).toMatchObject({ memory: [7], output: [14] });
  });

  it('sends operands through the ALU and the result to its register', () => {
    const flights = flightsFor(code.instructions[2]!, steps[2]!, stateAfter(code, steps, 2));
    expect(flights.map((f) => [f.from, f.to, f.value])).toEqual([['r0', 'alu', 7], ['r0', 'alu', 7], ['alu', 'r1', 14]]);
  });
});

describe('comparePass', () => {
  it('marks changed and removed lines', () => {
    const line = (id: number, text: string) => ({ id, line: 1, text });
    const result = comparePass([line(1, 'a'), line(2, 'b'), line(3, 'c')], [line(1, 'a'), line(3, 'd')]);
    expect(result.map((l) => l.change)).toEqual(['same', 'removed', 'changed']);
  });
});

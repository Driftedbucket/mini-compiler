import type { IrLine } from './types';

export interface PassLine extends IrLine {
  change: 'same' | 'changed' | 'removed';
  before: string;
}

/** Lines up the code before and after a pass. Instruction ids never change, so they are enough to match on. */
export function comparePass(before: IrLine[], after: IrLine[]): PassLine[] {
  const next = new Map(after.map((line) => [line.id, line]));
  return before.map((line) => {
    const updated = next.get(line.id);
    if (!updated) return { ...line, change: 'removed', before: line.text };
    return { ...updated, change: updated.text === line.text ? 'same' : 'changed', before: line.text };
  });
}

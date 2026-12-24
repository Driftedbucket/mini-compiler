import type { CompileResult, Run, TreeNode } from './types';

export const SCENES = ['tokens', 'tree', 'names', 'steps', 'optimize', 'machine', 'run'] as const;
export type SceneName = (typeof SCENES)[number];

/** Which scene is showing, and how much of it has played. */
export interface Position {
  scene: number;
  step: number;
}

/** Time per step, and the longest a whole scene may take, in milliseconds. */
const PACE: Record<SceneName, { step: number; longest: number }> = {
  tokens: { step: 110, longest: 5000 },
  tree: { step: 300, longest: 9000 },
  names: { step: 420, longest: 4000 },
  steps: { step: 420, longest: 6000 },
  optimize: { step: 2200, longest: 16000 },
  machine: { step: 260, longest: 6000 },
  run: { step: 1000, longest: 40000 },
};

const HOLD_AT_END = 1100;

const nodeCount = (node: TreeNode): number =>
  1 + node.children.reduce((sum, child) => sum + nodeCount(child), 0);

/** Steps in each scene. The list is shorter than SCENES when an error stops the compiler early. */
export function sceneLengths(result: CompileResult, run: Run | null): number[] {
  const failure = result.diagnostics.find((d) => d.severity === 'ERROR')?.stage;
  const lengths = [result.tokens.length];
  if (failure === 'LEXER') return lengths;
  lengths.push((result.statements ?? []).reduce((sum, s) => sum + nodeCount(s.tree), 0));
  if (failure === 'PARSER') return lengths;
  lengths.push(result.symbols?.length ?? 0);
  if (failure === 'SEMANTIC') return lengths;
  lengths.push(result.ir?.length ?? 0, result.passes?.length ?? 0, result.optimized?.instructions.length ?? 0);
  if (run) lengths.push(run.steps.length);
  return lengths;
}

/** The next position, or null at the very end. */
export function forward({ scene, step }: Position, lengths: number[]): Position | null {
  if (step < (lengths[scene] ?? 0)) return { scene, step: step + 1 };
  return scene + 1 < lengths.length ? { scene: scene + 1, step: 0 } : null;
}

/** The previous position, or null at the very start. */
export function back({ scene, step }: Position, lengths: number[]): Position | null {
  if (step > 0) return { scene, step: step - 1 };
  return scene > 0 ? { scene: scene - 1, step: lengths[scene - 1] ?? 0 } : null;
}

export function delay({ scene, step }: Position, lengths: number[], speed: number): number {
  const length = lengths[scene] ?? 0;
  const pace = PACE[SCENES[scene]!];
  const normal = step >= length ? HOLD_AT_END : Math.min(pace.step, pace.longest / length);
  return normal / speed;
}

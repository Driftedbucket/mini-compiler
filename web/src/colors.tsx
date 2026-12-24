import { createContext, useContext, type CSSProperties } from 'react';
import type { CompileResult, Kind } from './lib/types';

/** Each variable keeps one colour in every stage, and the colours repeat after twelve variables. All of these pass WCAG AA with white text and on white. */
const PALETTE = [
  '#2447d8', '#b8420a', '#0b7a4b', '#b4127f', '#6d28d9', '#0b6e88', '#8a5a00', '#c0183a',
  '#3f6212', '#475569', '#86198f', '#7c2d12',
];

export type Colors = Map<string, string>;

export function colorsFor(result: CompileResult | null): Colors {
  const names = new Set(result?.tokens.filter((token) => token.kind === 'name').map((token) => token.text));
  return new Map([...names].map((name, i) => [name, PALETTE[i % PALETTE.length]!]));
}

export const ColorContext = createContext<Colors>(new Map());

const style = (color: string | undefined) => (color ? ({ '--hue': color } as CSSProperties) : undefined);

/** A solid block for one token. The same block is used for tokens and for tree nodes. */
export function useTile(kind: Kind, text: string) {
  const colors = useContext(ColorContext);
  return { className: `tile tile-${kind}`, style: style(kind === 'name' ? colors.get(text) : undefined) };
}

const PATTERNS = {
  source: /[A-Za-z_]\w*/g,
  ir: /[A-Za-z_]\w*(?=\.\d)/g, // Variables have a version (A.1), which "input" and t1 do not.
  asm: /(?<=\[)[A-Za-z_]\w*/g, // Only memory cells are named after variables.
  value: /^[A-Za-z_]\w*/g, // The name of one stored value: A, A.1, or .t1 for a temporary.
};

/** Text with its variable names in colour. */
export function Code({ text, syntax }: { text: string; syntax: keyof typeof PATTERNS }) {
  const colors = useContext(ColorContext);
  const parts = [];
  let end = 0;
  for (const match of text.matchAll(PATTERNS[syntax])) {
    if (!colors.has(match[0])) continue;
    parts.push(text.slice(end, match.index));
    parts.push(
      <span key={match.index} className="name" style={style(colors.get(match[0]))}>
        {match[0]}
      </span>,
    );
    end = match.index + match[0].length;
  }
  parts.push(text.slice(end));
  return <>{parts}</>;
}

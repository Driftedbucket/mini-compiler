export const EXAMPLES = [
  {
    name: 'Coursework',
    source: `BEGIN
INTEGER A, B, C, M, N
INPUT A, B, C
LET M = A/B + C
N = A - B - C
WRITE M, N
END`,
  },
  {
    name: 'Repeated work',
    source: `BEGIN
INTEGER W, H, D, AREA, TOTAL
INPUT W, H, D
AREA = W*H + W*H
TOTAL = AREA*D + (W*H)*(2 + 3 - 5)
WRITE TOTAL
END`,
  },
  {
    name: 'Constants',
    source: `BEGIN
INTEGER HOURS, SECONDS, UNUSED
HOURS = 24 * 7
SECONDS = HOURS * 60 * 60
UNUSED = SECONDS / 2
WRITE SECONDS
END`,
  },
  {
    name: 'With a mistake',
    source: `BEGIN
INTEGER PRICE, TAX
INPUT PRICE
TAX = PRICE * 15 / 100
WRITE PRICE + TAKS
END`,
  },
];

const KEYWORDS = new Set(['BEGIN', 'END', 'INTEGER', 'INPUT', 'LET', 'WRITE']);

/** Wraps a bare expression in a full program that asks for each variable and prints the answer. */
export function programFor(expression: string): string {
  const names = [...new Set(expression.match(/[A-Za-z_]\w*/g) ?? [])].filter((name) => !KEYWORDS.has(name));
  let result = 'RESULT';
  while (names.includes(result)) result += '_';
  return [
    'BEGIN',
    `INTEGER ${[...names, result].join(', ')}`,
    ...(names.length > 0 ? [`INPUT ${names.join(', ')}`] : []),
    `LET ${result} = ${expression.trim()}`,
    `WRITE ${result}`,
    'END',
  ].join('\n');
}

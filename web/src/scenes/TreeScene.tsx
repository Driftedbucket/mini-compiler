import { AnimatePresence, motion } from 'motion/react';
import { useMemo } from 'react';
import { Code, useTile } from '../colors';
import { layOut, type PlacedNode } from '../lib/tree';
import type { Statement } from '../lib/types';

const COLUMN = 92;
const ROW = 84;

export function TreeScene({ source, statements, step }: { source: string; statements: Statement[]; step: number }) {
  const trees = useMemo(() => statements.map((statement) => layOut(statement.tree)), [statements]);

  // Find the statement being built, and how many of its nodes are showing.
  let index = 0;
  let shown = step;
  while (index < trees.length - 1 && shown > trees[index]!.nodes.length) shown -= trees[index++]!.nodes.length;
  const tree = trees[index];
  const statement = statements[index];
  if (!tree || !statement) return <p className="caption">There are no statements between BEGIN and END.</p>;

  const width = tree.width * COLUMN;
  const height = tree.height * ROW;
  const current = tree.nodes[shown - 1];
  return (
    <>
      <p className="caption">
        {current?.node.children.length ? (
          <>
            <strong>{current.node.label}</strong> joins the parts below it. Deeper parts run first.
          </>
        ) : (
          'The parser works out which parts belong together.'
        )}
      </p>
      <p className="tree-source">
        <span className="gutter">{statement.line}</span>
        <Code syntax="source" text={source.split('\n')[statement.line - 1] ?? ''} />
      </p>
      <AnimatePresence mode="popLayout" initial={false}>
        <motion.div
          key={index}
          className="tree"
          initial={{ opacity: 0, x: 60 }}
          animate={{ opacity: 1, x: 0 }}
          exit={{ opacity: 0, x: -60 }}
          transition={{ duration: 0.25 }}
        >
          <svg viewBox={`0 0 ${width} ${height}`} style={{ maxWidth: width * 1.25 }} role="img"
            aria-label={`Syntax tree for line ${statement.line}`}>
            {tree.nodes.map((placed) =>
              placed.parent && placed.parent.order < shown ? <Edge key={placed.order} child={placed} /> : null,
            )}
            {tree.nodes.map((placed) =>
              placed.order < shown ? <Node key={placed.order} placed={placed} /> : null,
            )}
          </svg>
        </motion.div>
      </AnimatePresence>
    </>
  );
}

const centre = ({ x, y }: PlacedNode) => ({ x: (x + 0.5) * COLUMN, y: (y + 0.5) * ROW });

function Edge({ child }: { child: PlacedNode }) {
  const from = centre(child);
  const to = centre(child.parent!);
  const middle = (from.y + to.y) / 2;
  return (
    <motion.path
      className="edge"
      d={`M${from.x},${from.y} C${from.x},${middle} ${to.x},${middle} ${to.x},${to.y}`}
      initial={{ pathLength: 0 }}
      animate={{ pathLength: 1 }}
      transition={{ duration: 0.35 }}
    />
  );
}

function Node({ placed }: { placed: PlacedNode }) {
  const { node } = placed;
  const { x, y } = centre(placed);
  const tile = useTile(node.kind, node.label);
  // Long names are cut to fit their column. The full name is in the tooltip and the line above.
  const label = node.label.length > 8 ? `${node.label.slice(0, 7)}…` : node.label;
  const width = Math.max(40, label.length * 10 + 20);
  return (
    <g transform={`translate(${x} ${y})`}>
      <title>{node.label}</title>
      <motion.g
        initial={{ scale: 0, y: -24 }}
        animate={{ scale: 1, y: 0 }}
        transition={{ type: 'spring', stiffness: 420, damping: 20 }}
      >
        <rect className={`node node-${node.kind}`} style={tile.style} x={-width / 2} y={-19} width={width} height={38} rx={10} />
        <text className={`node-label node-label-${node.kind}`} textAnchor="middle" dominantBaseline="central">
          {label}
        </text>
      </motion.g>
    </g>
  );
}

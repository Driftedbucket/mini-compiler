import { motion } from 'motion/react';
import { MarkedLine } from './Editor';
import type { Diagnostic } from './lib/types';

export function ErrorCard({ source, diagnostics }: { source: string; diagnostics: Diagnostic[] }) {
  const errors = diagnostics.filter((d) => d.severity === 'ERROR');
  const lines = source.split('\n');
  return (
    <motion.div
      className="errors"
      role="alert"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1, x: [0, -10, 9, -6, 4, 0] }}
      transition={{ duration: 0.45 }}
    >
      <h3>{errors.length === 1 ? 'The compiler stopped here' : `The compiler stopped here with ${errors.length} errors`}</h3>
      <ul>
        {errors.map((error, i) => (
          <li key={i}>
            <p className="tree-source">
              <span className="gutter">{error.line}</span>
              <MarkedLine text={lines[error.line - 1] ?? ''} problems={[error]} />
            </p>
            <p>
              <strong>{error.message}.</strong> {error.hint}
            </p>
          </li>
        ))}
      </ul>
    </motion.div>
  );
}

import { AnimatePresence, motion } from 'motion/react';
import { Code } from '../colors';
import { comparePass } from '../lib/passes';
import type { IrLine, Pass } from '../lib/types';

export function OptimizeScene({ ir, passes, step }: { ir: IrLine[]; passes: Pass[]; step: number }) {
  const pass = passes[step - 1];
  const before = passes[step - 2]?.code ?? ir;
  const lines = comparePass(before, pass?.code ?? ir);
  const remaining = pass?.code.length ?? ir.length;
  return (
    <>
      <div className="pass">
        <AnimatePresence mode="wait" initial={false}>
          <motion.div
            key={step}
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -12 }}
            transition={{ duration: 0.18 }}
          >
            <h3>{pass?.title ?? (passes.length > 0 ? 'Looking for savings' : 'Nothing to improve')}</h3>
            <p>
              {pass?.explanation ??
                (passes.length > 0
                  ? 'Each pass makes one kind of improvement. They repeat until nothing changes.'
                  : 'Every step in this program is already needed.')}
            </p>
          </motion.div>
        </AnimatePresence>
        <p className="count">
          <motion.strong key={remaining} initial={{ scale: 1.6 }} animate={{ scale: 1 }}>
            {remaining}
          </motion.strong>{' '}
          of {ir.length} steps left
        </p>
      </div>
      <ul className="listing passes">
        <AnimatePresence initial={false}>
          {lines.map((line) => (
            <motion.li
              key={line.id}
              layout
              data-change={line.change}
              exit={{ opacity: 0, x: 120, rotate: 4 }}
              transition={{ type: 'spring', stiffness: 300, damping: 28 }}
            >
              {line.change === 'changed' && (
                <>
                  <del><Code syntax="ir" text={line.before} /></del>{' '}
                </>
              )}
              {line.change === 'removed' ? (
                <del><Code syntax="ir" text={line.text} /></del>
              ) : (
                <motion.span key={line.text} initial={{ opacity: 0 }} animate={{ opacity: 1 }}>
                  <Code syntax="ir" text={line.text} />
                </motion.span>
              )}
            </motion.li>
          ))}
        </AnimatePresence>
      </ul>
    </>
  );
}

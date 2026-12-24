import { motion } from 'motion/react';
import { Code } from '../colors';
import type { IrLine } from '../lib/types';
import { useFollow } from '../useFollow';

export function StepsScene({ source, ir, step }: { source: string; ir: IrLine[]; step: number }) {
  const current = ir[step - 1];
  const sourceList = useFollow(step);
  const list = useFollow(step);
  return (
    <>
      <p className="caption">
        Each line is broken into steps that do one thing. A.1 is the first value of A, and t1 is a temporary result.
      </p>
      <div className="side-by-side">
        <ol className="listing" ref={sourceList}>
          {source.split('\n').map((text, i) => (
            <li key={i} data-current={current?.line === i + 1}>
              <Code syntax="source" text={text || ' '} />
            </li>
          ))}
        </ol>
        <ol className="listing" ref={list}>
          {ir.slice(0, step).map((line) => (
            <motion.li
              key={line.id}
              data-current={line === current}
              initial={{ opacity: 0, x: -90 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ type: 'spring', stiffness: 260, damping: 24 }}
            >
              <Code syntax="ir" text={line.text} />
            </motion.li>
          ))}
        </ol>
      </div>
    </>
  );
}

import { motion } from 'motion/react';
import { Code } from '../colors';
import type { MachineCode } from '../lib/types';
import { useFollow } from '../useFollow';

export function MachineScene({ code, step }: { code: MachineCode; step: number }) {
  const list = useFollow(step);
  return (
    <>
      <p className="caption">Every instruction becomes 32 bits. This is all the machine ever sees.</p>
      <ul className="bit-key">
        <li data-field="opcode">What to do</li>
        <li data-field="register">Which register</li>
        <li data-field="value">Number or address</li>
        <li data-field="unused">Unused</li>
      </ul>
      <ol className="listing machine" ref={list}>
        {code.instructions.map((instruction, row) => (
          <li key={row} data-current={row === step - 1}>
            <span className="asm"><Code syntax="asm" text={instruction.text} /></span>
            <span className="bits">
              {row < step &&
                instruction.bits.map((field, i) => (
                  <motion.span
                    key={i}
                    data-field={field.kind}
                    initial={{ rotateX: -90, opacity: 0 }}
                    animate={{ rotateX: 0, opacity: 1 }}
                    transition={{ delay: i * 0.05, duration: 0.25 }}
                  >
                    {field.bits}
                  </motion.span>
                ))}
            </span>
          </li>
        ))}
      </ol>
    </>
  );
}

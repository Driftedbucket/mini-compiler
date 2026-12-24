import { motion } from 'motion/react';
import { SCENES, type Position } from './lib/timeline';

const LABELS = ['Tokens', 'Tree', 'Names', 'Steps', 'Optimize', 'Machine code', 'Run'];

interface Props {
  position: Position;
  /** How many scenes can be shown. Fewer than all of them after an error. */
  available: number;
  failed: boolean;
  onPick: (scene: number) => void;
}

/** The route from source to result. A ball rolls along it, and stops where an error stopped the compiler. */
export function Track({ position, available, failed, onPick }: Props) {
  return (
    <nav className="track" aria-label="Compiler stages">
      {SCENES.map((scene, i) => {
        const broken = failed && i === available - 1;
        return (
          <button
            key={scene}
            disabled={i >= available}
            aria-current={i === position.scene ? 'step' : undefined}
            data-passed={i < position.scene}
            data-broken={broken}
            onClick={() => onPick(i)}
          >
            <span className="stop">
              {i === position.scene && (
                <motion.span
                  layoutId="ball"
                  className="ball"
                  transition={{ type: 'spring', stiffness: 170, damping: 20 }}
                />
              )}
            </span>
            {LABELS[i]}
          </button>
        );
      })}
    </nav>
  );
}

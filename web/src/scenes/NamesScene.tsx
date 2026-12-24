import { motion } from 'motion/react';
import { useTile } from '../colors';
import type { VariableInfo } from '../lib/types';

export function NamesScene({ symbols, step }: { symbols: VariableInfo[]; step: number }) {
  return (
    <>
      <p className="caption">
        {symbols.length === 0
          ? 'This program has no variables, so there is nothing to check.'
          : 'Each variable must be declared, and must hold a value before it is read.'}
      </p>
      {symbols.length > 0 && (
        <div className="scroller">
          <table className="names">
            <thead>
              <tr>
                <th>Variable</th>
                <th>Declared</th>
                <th>First value</th>
                <th>Times read</th>
              </tr>
            </thead>
            <tbody>
              {symbols.slice(0, step).map((symbol) => (
                <motion.tr
                  key={symbol.name}
                  initial={{ opacity: 0, x: -40 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ type: 'spring', stiffness: 300, damping: 26 }}
                >
                  <td><NameTile name={symbol.name} /></td>
                  <td>line {symbol.declaredLine}</td>
                  <td>{symbol.assignedLine > 0 ? `line ${symbol.assignedLine}` : 'never'}</td>
                  <td>{symbol.reads === 0 ? 'never used' : symbol.reads}</td>
                </motion.tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}

function NameTile({ name }: { name: string }) {
  return <span {...useTile('name', name)}>{name}</span>;
}

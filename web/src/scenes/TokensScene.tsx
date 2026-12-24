import { motion } from 'motion/react';
import { useTile } from '../colors';
import type { Token } from '../lib/types';
import { useFollow } from '../useFollow';

const MEANING = {
  keyword: 'a word the language reserves',
  name: 'a variable name',
  number: 'a number',
  operator: 'an operator',
  punctuation: 'punctuation',
};

export function TokensScene({ source, tokens, step }: { source: string; tokens: Token[]; step: number }) {
  const current = tokens[step - 1];
  const lines = useFollow<HTMLDivElement>(step);
  let index = 0;
  return (
    <>
      <p className="caption">
        {current ? (
          <>
            <strong>{current.text}</strong> is {MEANING[current.kind]}.
          </>
        ) : (
          'The lexer reads one character at a time and groups them into tokens.'
        )}
      </p>
      <div className="token-lines" ref={lines}>
        {source.split('\n').map((text, row) => {
          const parts = [];
          let end = 0;
          for (const token of tokens.filter((t) => t.line === row + 1)) {
            const order = index++;
            parts.push(<span key={`gap-${order}`}>{text.slice(end, token.column - 1)}</span>);
            parts.push(
              order < step ? <Tile key={order} token={token} current={order === step - 1} />
                : <span key={order} className="unread">{token.text}</span>,
            );
            end = token.column - 1 + token.text.length;
          }
          parts.push(<span key="rest">{text.slice(end)}</span>);
          return <div key={row}>{parts}</div>;
        })}
      </div>
    </>
  );
}

function Tile({ token, current }: { token: Token; current: boolean }) {
  return (
    <motion.span
      {...useTile(token.kind, token.text)}
      data-current={current}
      initial={{ y: -16, scale: 1.4, rotate: -6 }}
      animate={{ y: 0, scale: 1, rotate: 0 }}
      transition={{ type: 'spring', stiffness: 500, damping: 18 }}
    >
      {token.text}
    </motion.span>
  );
}

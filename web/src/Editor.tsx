import { useRef, type KeyboardEvent } from 'react';
import { Code } from './colors';
import type { Diagnostic } from './lib/types';

interface Props {
  source: string;
  diagnostics: Diagnostic[];
  onChange: (source: string) => void;
  onRun: () => void;
}

/** A plain textarea, with the coloured text drawn underneath it. */
export function Editor({ source, diagnostics, onChange, onRun }: Props) {
  const backdrop = useRef<HTMLDivElement>(null);
  const lines = source.split('\n');

  function onKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key !== 'Enter' || event.shiftKey) return;
    const { selectionStart, value } = event.currentTarget;
    const finished = /(^|\n)\s*END\s*$/.test(value) && value.slice(selectionStart).trim() === '';
    if (event.ctrlKey || event.metaKey || finished) {
      event.preventDefault();
      onRun();
    }
  }

  return (
    <div className="editor">
      <div className="editor-backdrop" ref={backdrop} aria-hidden="true">
        {lines.map((line, i) => (
          <div className="editor-line" key={i}>
            <span className="gutter">{i + 1}</span>
            <MarkedLine text={line} problems={diagnostics.filter((d) => d.line === i + 1)} />
          </div>
        ))}
      </div>
      <textarea
        aria-label="Program"
        value={source}
        maxLength={5000}
        spellCheck={false}
        autoCapitalize="off"
        wrap="off"
        onChange={(event) => onChange(event.target.value)}
        onKeyDown={onKeyDown}
        onScroll={(event) => {
          backdrop.current!.scrollTop = event.currentTarget.scrollTop;
          backdrop.current!.scrollLeft = event.currentTarget.scrollLeft;
        }}
      />
    </div>
  );
}

/** One source line, with a wavy underline under each problem. */
export function MarkedLine({ text, problems }: { text: string; problems: Diagnostic[] }) {
  const parts = [];
  let end = 0;
  for (const problem of [...problems].sort((a, b) => a.column - b.column)) {
    const start = Math.max(end, problem.column - 1);
    const stop = Math.max(start, problem.column - 1 + problem.length);
    parts.push(<Code key={`before-${start}`} syntax="source" text={text.slice(end, start)} />);
    parts.push(
      <span key={`mark-${start}`} className={problem.severity === 'ERROR' ? 'mark-error' : 'mark-warning'}>
        {/* A problem at the end of the line has no text of its own, so give it a space to underline. */}
        <Code syntax="source" text={text.slice(start, stop) || ' '} />
      </span>,
    );
    end = stop;
  }
  parts.push(<Code key="rest" syntax="source" text={text.slice(end)} />);
  return <span>{parts}</span>;
}

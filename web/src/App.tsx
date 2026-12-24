import { MotionConfig, useReducedMotion } from 'motion/react';
import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import { ColorContext, colorsFor } from './colors';
import { Editor } from './Editor';
import { ErrorCard } from './ErrorCard';
import * as api from './lib/api';
import { EXAMPLES, programFor } from './lib/programs';
import { sceneLengths, SCENES } from './lib/timeline';
import type { CompileResult, RunResult } from './lib/types';
import { MachineScene } from './scenes/MachineScene';
import { NamesScene } from './scenes/NamesScene';
import { OptimizeScene } from './scenes/OptimizeScene';
import { RunScene } from './scenes/RunScene';
import { StepsScene } from './scenes/StepsScene';
import { TokensScene } from './scenes/TokensScene';
import { TreeScene } from './scenes/TreeScene';
import { Track } from './Track';
import { usePlayer } from './usePlayer';

const SAMPLE_INPUTS = ['12', '4', '3', '20', '5', '7', '2', '9'];

/** One press of Run: the source as it was then, and everything the compiler said about it. */
interface Recording {
  source: string;
  result: CompileResult;
  run: RunResult | null;
  inputs: number[];
}

export function App() {
  const [source, setSource] = useState(EXAMPLES[0]!.source);
  const [expression, setExpression] = useState('');
  const [inputs, setInputs] = useState(SAMPLE_INPUTS);
  const [live, setLive] = useState<CompileResult | null>(null);
  const [recording, setRecording] = useState<Recording | null>(null);
  const [optimized, setOptimized] = useState(true);
  const [problem, setProblem] = useState<string | null>(null);
  const request = useRef<AbortController>(null);
  const reducedMotion = useReducedMotion();
  const stage = useRef<HTMLDivElement>(null);

  const lengths = useMemo(
    () => (recording ? sceneLengths(recording.result, recording.run?.[optimized ? 'optimized' : 'baseline'] ?? null) : [0]),
    [recording, optimized],
  );
  const player = usePlayer(lengths);
  const { scene, step } = player.position;

  // Compile quietly while typing, for the underlines and the list of input values.
  useEffect(() => {
    if (!source.trim()) return setLive(null);
    const request = new AbortController();
    const timer = setTimeout(() => {
      api.compile(source, request.signal).then(
        (result) => {
          setLive(result);
          setProblem(null);
        },
        (error: Error) => {
          if (!request.signal.aborted) setProblem(error.message);
        },
      );
    }, 250);
    return () => {
      clearTimeout(timer);
      request.abort();
    };
  }, [source]);

  async function play(program: string) {
    // The newest run wins, so pressing Enter again never plays the old program.
    request.current?.abort();
    const { signal } = (request.current = new AbortController());
    setProblem(null);
    try {
      const result = await api.compile(program, signal);
      setLive(result);
      const typed = (result.inputs ?? []).map((_, i) => (inputs[i] ?? SAMPLE_INPUTS[i % SAMPLE_INPUTS.length]!).trim());
      const values = typed.map(Number);
      const bad = typed.findIndex((text, i) => !/^-?\d+$/.test(text) || Math.abs(values[i]!) > 2147483647);
      if (result.succeeded && bad >= 0) {
        throw new Error(`The input for ${result.inputs![bad]} must be a whole number up to 2147483647.`);
      }
      const run = result.succeeded ? await api.run(program, values, signal) : null;
      setRecording({ source: program, result, run, inputs: values });
      setOptimized(true);
      player.start(!reducedMotion);
      // On a phone the stage is below the editor. On a wide screen it is already in view and nothing moves.
      stage.current?.scrollIntoView({ behavior: reducedMotion ? 'auto' : 'smooth', block: 'nearest' });
    } catch (error) {
      if (!signal.aborted) setProblem((error as Error).message);
    }
  }

  function playExpression(event: FormEvent) {
    event.preventDefault();
    if (!expression.trim()) return;
    const program = programFor(expression);
    setSource(program);
    void play(program);
  }

  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (!recording || (event.target as HTMLElement).closest('input, textarea, select')) return;
      if (event.key === 'ArrowRight') player.forward();
      if (event.key === 'ArrowLeft') player.back();
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  });

  const liveColors = useMemo(() => colorsFor(live), [live]);
  const stageColors = useMemo(() => colorsFor(recording?.result ?? null), [recording]);
  const failed = recording !== null && !recording.result.succeeded;
  const showErrors = failed && scene === lengths.length - 1 && step >= (lengths[scene] ?? 0);

  return (
    <MotionConfig reducedMotion="user">
      <main>
        <ColorContext value={liveColors}>
          <div className="desk">
            <h1>Mini Compiler</h1>
            <p className="intro">Watch your code become machine code, then watch it run.</p>

            <form onSubmit={playExpression}>
              <label htmlFor="expression">Try an expression and press Enter</label>
              <input
                id="expression"
                className="expression"
                placeholder="(A + B) * C - 2"
                value={expression}
                maxLength={300}
                autoComplete="off"
                spellCheck={false}
                onChange={(event) => setExpression(event.target.value)}
              />
            </form>

            <div className="program-head">
              <h2>Program</h2>
              <select
                aria-label="Load an example"
                value=""
                onChange={(event) => setSource(EXAMPLES.find((example) => example.name === event.target.value)!.source)}
              >
                <option value="" disabled>Load an example</option>
                {EXAMPLES.map((example) => <option key={example.name}>{example.name}</option>)}
              </select>
            </div>
            <Editor
              source={source}
              diagnostics={live?.diagnostics ?? []}
              onChange={setSource}
              onRun={() => void play(source)}
            />
            <Problems live={live} />

            <form
              className="run-form"
              onSubmit={(event) => {
                event.preventDefault();
                void play(source);
              }}
            >
              {live?.inputs?.map((name, i) => (
                <label key={i}>
                  {name}
                  <input
                    inputMode="numeric"
                    value={inputs[i] ?? SAMPLE_INPUTS[i % SAMPLE_INPUTS.length]}
                    onChange={(event) => {
                      const next = live.inputs!.map((_, j) => inputs[j] ?? SAMPLE_INPUTS[j % SAMPLE_INPUTS.length]!);
                      next[i] = event.target.value;
                      setInputs(next);
                    }}
                  />
                </label>
              ))}
              <button className="run" disabled={!source.trim()}>
                Run <kbd>Ctrl Enter</kbd>
              </button>
            </form>
            {problem && <p className="problem" role="alert">{problem}</p>}
          </div>
        </ColorContext>

        <ColorContext value={stageColors}>
          <div className="stage" ref={stage}>
            <Track
              position={player.position}
              available={recording ? lengths.length : 0}
              failed={failed}
              onPick={(picked) => player.jump({ scene: picked, step: lengths[picked] ?? 0 })}
            />
            <div className="scene" data-scene={SCENES[scene]}>
              {recording ? (
                <>
                  <Scene
                    recording={recording}
                    scene={scene}
                    step={step}
                    optimized={optimized}
                    flightTime={Math.min(0.42, (player.wait / 1000) * 0.42)}
                    onSwitch={(next) => {
                      setOptimized(next);
                      player.move({ scene, step: 0 });
                    }}
                  />
                  {showErrors && <ErrorCard source={recording.source} diagnostics={recording.result.diagnostics} />}
                </>
              ) : (
                <p className="empty">Press Run to send the program down the line.</p>
              )}
            </div>
            {recording && <Transport player={player} length={lengths[scene] ?? 0} />}
          </div>
        </ColorContext>
      </main>
    </MotionConfig>
  );
}

function Problems({ live }: { live: CompileResult | null }) {
  if (!live || live.diagnostics.length === 0) return null;
  return (
    <ul className="problems">
      {live.diagnostics.slice(0, 3).map((d, i) => (
        <li key={i} data-severity={d.severity}>
          Line {d.line}: {d.message}. {d.hint}
        </li>
      ))}
    </ul>
  );
}

function Scene({ recording, scene, step, optimized, flightTime, onSwitch }: {
  recording: Recording;
  scene: number;
  step: number;
  optimized: boolean;
  flightTime: number;
  onSwitch: (optimized: boolean) => void;
}) {
  const { source, result, run, inputs } = recording;
  switch (SCENES[scene]) {
    case 'tokens':
      return <TokensScene source={source} tokens={result.tokens} step={step} />;
    case 'tree':
      return result.statements && <TreeScene source={source} statements={result.statements} step={step} />;
    case 'names':
      return result.symbols && <NamesScene symbols={result.symbols} step={step} />;
    case 'steps':
      return result.ir && <StepsScene source={source} ir={result.ir} step={step} />;
    case 'optimize':
      return result.ir && <OptimizeScene ir={result.ir} passes={result.passes ?? []} step={step} />;
    case 'machine':
      return result.optimized && <MachineScene code={result.optimized} step={step} />;
    case 'run':
      return (
        run && (
          <RunScene
            code={optimized ? result.optimized! : result.baseline!}
            ir={optimized ? (result.passes!.at(-1)?.code ?? result.ir!) : result.ir!}
            run={optimized ? run.optimized : run.baseline}
            otherRun={optimized ? run.baseline : run.optimized}
            optimized={optimized}
            onSwitch={onSwitch}
            inputs={inputs}
            step={step}
            flightTime={flightTime}
          />
        )
      );
    default:
      return null;
  }
}

/** Back and Next use aria-disabled because a disabled button would lose keyboard focus. */
function Transport({ player, length }: { player: ReturnType<typeof usePlayer>; length: number }) {
  const { scene, step } = player.position;
  return (
    <div className="transport">
      <button onClick={player.back} aria-disabled={!player.canGoBack}>Back</button>
      <button className="play" onClick={player.togglePlay}>
        {player.playing ? 'Pause' : player.canGoForward ? 'Play' : 'Replay'}
      </button>
      <button onClick={player.forward} aria-disabled={!player.canGoForward}>Next</button>
      <input
        type="range"
        aria-label="Position in this stage"
        min={0}
        max={length}
        value={step}
        onChange={(event) => player.jump({ scene, step: Number(event.target.value) })}
      />
      <span className="position">{step} / {length}</span>
      <select aria-label="Speed" value={player.speed} onChange={(event) => player.setSpeed(Number(event.target.value))}>
        <option value={0.5}>Half speed</option>
        <option value={1}>Normal speed</option>
        <option value={2}>Double speed</option>
        <option value={4}>4x speed</option>
      </select>
    </div>
  );
}

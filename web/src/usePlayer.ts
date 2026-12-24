import { useEffect, useState } from 'react';
import { back, delay, forward, type Position } from './lib/timeline';

/** Moves through the scenes on a timer. Everything on screen follows from the position it returns. */
export function usePlayer(lengths: number[]) {
  const [position, setPosition] = useState<Position>({ scene: 0, step: 0 });
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const next = forward(position, lengths);
  const previous = back(position, lengths);
  const wait = delay(position, lengths, speed);

  useEffect(() => {
    if (!playing || !next) return;
    const timer = setTimeout(() => setPosition(next), wait);
    return () => clearTimeout(timer);
  });

  const go = (to: Position | null) => {
    setPlaying(false);
    if (to) setPosition(to);
  };

  return {
    position,
    speed,
    setSpeed,
    playing: playing && next !== null,
    wait,
    canGoBack: previous !== null,
    canGoForward: next !== null,
    /** Starts a new recording from the beginning. */
    start: (autoplay: boolean) => {
      setPosition({ scene: 0, step: 0 });
      setPlaying(autoplay);
    },
    togglePlay: () => {
      if (!next) setPosition({ scene: 0, step: 0 });
      setPlaying(!(playing && next));
    },
    forward: () => go(next),
    back: () => go(previous),
    jump: go,
    /** Moves without pausing. */
    move: setPosition,
  };
}

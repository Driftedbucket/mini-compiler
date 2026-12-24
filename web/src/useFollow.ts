import { useLayoutEffect, useRef } from 'react';

/** Keeps the current item of a scrolling box in view, without scrolling the page. */
export function useFollow<T extends HTMLElement = HTMLOListElement>(step: unknown) {
  const list = useRef<T>(null);
  useLayoutEffect(() => {
    const box = list.current;
    const row = box?.querySelector<HTMLElement>('[data-current="true"]');
    if (!box) return;
    box.scrollTop = row ? row.offsetTop - box.clientHeight / 2 : 0;
// Full-width rows start at the left edge, so only a token far along a wide line moves the box sideways.
    const right = row && row.offsetLeft > 0 ? row.offsetLeft + row.offsetWidth : 0;
    box.scrollLeft = right > box.clientWidth ? right - box.clientWidth * 0.75 : 0;
  }, [step]);
  return list;
}

import { useLayoutEffect, useRef } from 'react';

/** Keeps the current row of a scrolling list in view, without scrolling the page. */
export function useFollow(step: unknown) {
  const list = useRef<HTMLOListElement>(null);
  useLayoutEffect(() => {
    const box = list.current;
    const row = box?.querySelector<HTMLElement>('[data-current="true"]');
    if (box && row) box.scrollTop = row.offsetTop - box.clientHeight / 2;
  }, [step]);
  return list;
}

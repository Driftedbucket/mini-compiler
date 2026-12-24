import type { TreeNode } from './types';

export interface PlacedNode {
  node: TreeNode;
  x: number;
  y: number;
  /** Position in the reveal order: children first, so values appear before the operator that joins them. */
  order: number;
  parent: PlacedNode | null;
}

/** Leaves take the next free column and each parent sits midway between its first and last child. */
export function layOut(root: TreeNode): { nodes: PlacedNode[]; width: number; height: number } {
  const nodes: PlacedNode[] = [];
  let nextColumn = 0;
  let deepest = 0;

  function place(node: TreeNode, depth: number): PlacedNode {
    deepest = Math.max(deepest, depth);
    const children = node.children.map((child) => place(child, depth + 1));
    const first = children[0];
    const last = children.at(-1);
    const x = first && last ? (first.x + last.x) / 2 : nextColumn++;
    const placed: PlacedNode = { node, x, y: depth, order: nodes.length, parent: null };
    for (const child of children) child.parent = placed;
    nodes.push(placed);
    return placed;
  }

  place(root, 0);
  return { nodes, width: nextColumn, height: deepest + 1 };
}

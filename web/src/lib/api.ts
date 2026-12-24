import type { CompileResult, RunResult } from './types';

async function post<T>(path: string, body: unknown, signal?: AbortSignal): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
      signal,
    });
  } catch (error) {
    if (signal?.aborted) throw error;
    throw new Error('The compiler is not answering. Check that the backend is running on port 8080.');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    throw new Error(
      problem?.message ?? problem?.detail ?? 'The compiler is not answering. Check that the backend is running on port 8080.',
    );
  }
  return response.json();
}

export const compile = (source: string, signal?: AbortSignal) =>
  post<CompileResult>('/api/compile', { source }, signal);

export const run = (source: string, inputs: number[], signal?: AbortSignal) =>
  post<RunResult>('/api/run', { source, inputs }, signal);

// Mirrors the Java records in com.minicompiler.api.

export type Kind = 'keyword' | 'name' | 'number' | 'operator' | 'punctuation';

export interface Diagnostic {
  stage: 'LEXER' | 'PARSER' | 'SEMANTIC';
  severity: 'ERROR' | 'WARNING';
  line: number;
  column: number;
  length: number;
  message: string;
  hint: string | null;
}

export interface Token {
  kind: Kind;
  text: string;
  line: number;
  column: number;
}

export interface TreeNode {
  kind: Kind;
  label: string;
  children: TreeNode[];
}

export interface Statement {
  line: number;
  tree: TreeNode;
}

export interface VariableInfo {
  name: string;
  declaredLine: number;
  assignedLine: number;
  reads: number;
}

export interface IrLine {
  id: number;
  line: number;
  text: string;
}

export interface Pass {
  title: string;
  explanation: string;
  code: IrLine[];
}

export interface BitField {
  kind: 'opcode' | 'register' | 'value' | 'unused';
  bits: string;
}

export interface AsmLine {
  text: string;
  opcode: string;
  line: number;
  irId: number;
  bits: BitField[];
}

export interface MachineCode {
  instructions: AsmLine[];
  memory: { name: string; initialValue: number }[];
}

export interface CompileResult {
  succeeded: boolean;
  diagnostics: Diagnostic[];
  tokens: Token[];
  statements: Statement[] | null;
  symbols: VariableInfo[] | null;
  inputs: string[] | null;
  ir: IrLine[] | null;
  passes: Pass[] | null;
  baseline: MachineCode | null;
  optimized: MachineCode | null;
}

export interface VmStep {
  pc: number;
  register: number | null;
  address: number | null;
  value: number | null;
  output: number | null;
  cycles: number;
}

export interface Run {
  steps: VmStep[];
  output: number[];
  cycles: number;
  error: string | null;
}

export interface RunResult {
  baseline: Run;
  optimized: Run;
}

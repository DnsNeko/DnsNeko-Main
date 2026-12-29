/**
 * 类型声明：模拟终端组件
 * 详细实现见同目录 terminal.js
 */
export declare const terminalManager: {
  init(): void
  showTerminal(mode?: 'announcement' | 'help' | 'command', commandLine?: string): void
  hideTerminal(): void
  executeCommandLine(line: string): void
  runCommandWhenReady(commandLine: string): void
}

export declare function loadTerminalModal(
  mode?: 'help' | 'announcement' | 'command',
  commandLine?: string
): void

export default loadTerminalModal

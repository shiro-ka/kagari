import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import test from 'node:test';
import ts from 'typescript';

const source = await fs.readFile(new URL('../src/lib/shortcuts/keys.ts', import.meta.url), 'utf8');
const { outputText } = ts.transpileModule(source, { compilerOptions: { target: 'ES2022', module: 'ESNext' } });
const { shortcutKeyLabels, comboFromEvent } = await import(`data:text/javascript,${encodeURIComponent(outputText)}`);

test('labels skip removed number keys and never repeat a key', () => {
	assert.deepEqual(shortcutKeyLabels(['1', '2', '', '4']), ['1', '2', '4']);
	assert.deepEqual(shortcutKeyLabels(['ArrowDown', 'ArrowDown']), ['↓']);
	assert.deepEqual(shortcutKeyLabels(['1', '2', '3', '4', '5', '6', '7', '8', '9']), ['1–9']);
});

test('a slash typed on a digit key stays a slash', () => {
	const event = { key: '/', code: 'Digit7', shiftKey: true };
	assert.equal(comboFromEvent(event), '/');
	assert.equal(comboFromEvent({ key: '&', code: 'Digit7', shiftKey: true }), 'shift+7');
});

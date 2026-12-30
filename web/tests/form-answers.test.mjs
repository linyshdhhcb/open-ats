import assert from 'node:assert/strict';
import test from 'node:test';
import { answerText, currentAnswers, formChanges, visibleFields } from '../src/utils/form-answer-utils.ts';

const label = { zh_CN: '甲', zh_TW: '選項甲', en_US: 'Option A' };
const option = key => ({ key, label });
const child = { key: 'CHILD', type: 'SINGLE', options: [option('A')], when: { key: 'PARENT', is: 'A' } };
const parent = { key: 'PARENT', type: 'MULTI', options: [option('A'), option('B'), { ...option('C'), disabled: true }] };
const grandchild = { key: 'NOTE', type: 'SHORT', when: { key: 'CHILD', is: 'A' } };

test('T03 hidden and retired answers are removed independently of display order', () => {
  for (const fields of [[parent, child, grandchild], [grandchild, child, parent], [child, parent, grandchild]]) {
    const form = { fields };
    for (const value of [[], ['A'], ['B'], ['C'], ['C','B'], ['A','B']]) {
      const draft = { PARENT: value, CHILD: 'A', NOTE: 'retain only when shown', FORGED: 'discard' };
      const clean = currentAnswers(form, draft);
      assert.equal('NOTE' in clean, value.includes('A'));
      assert.equal('CHILD' in clean, value.includes('A'));
      assert.deepEqual(clean.PARENT ?? [], value.filter(item => item !== 'C'));
      assert.equal('FORGED' in clean, false);
      assert.deepEqual(currentAnswers(form, clean), clean);
      assert.equal(visibleFields(form, draft).length, value.includes('A') ? 3 : 1);
    }
  }
});

test('T03 history retains translated option labels while revisions highlight changes', () => {
  assert.equal(answerText(parent, ['A'], 'zh_TW'), '選項甲');
  const before = { fields: [parent, child] };
  const now = { fields: [{ ...parent, label }, grandchild] };
  assert.deepEqual(formChanges(now,before).map(change => [change.previous?.key,change.current?.key]),
    [['PARENT','PARENT'],[undefined,'NOTE'],['CHILD',undefined]]);
});

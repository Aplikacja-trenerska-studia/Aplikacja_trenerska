import assert from 'node:assert/strict'
import test from 'node:test'
import { assessmentGoal, assessmentPath, countLabel } from '../src/lib/assessment.ts'
import { loginReturnPath } from '../src/lib/return-path.ts'
import { formatTonnage } from '../src/lib/stats.ts'

test('new protected exercise and assessment links return to the requested screen after login', () => {
  assert.equal(loginReturnPath('/cwiczenia/12'), '/cwiczenia/12')
  assert.equal(loginReturnPath('/plany/7/ocena?cel=STRENGTH'), '/plany/7/ocena?cel=STRENGTH')
  for (const path of ['//evil.example/cwiczenia/1', '/cwiczenia/1/dowolna', '/plany/7/ocena/zewnatrz']) {
    assert.equal(loginReturnPath(path), '/profil')
  }
})

test('assessment goal URLs accept supported goals and keep the plan ID inside its path segment', () => {
  assert.equal(assessmentGoal('HYPERTROPHY'), 'HYPERTROPHY')
  assert.equal(assessmentGoal('STRENGTH'), 'STRENGTH')
  assert.equal(assessmentGoal('unknown'), 'GENERAL_FITNESS')
  assert.equal(assessmentGoal(null), 'GENERAL_FITNESS')
  assert.equal(assessmentPath('4/assessment?x=1', 'STRENGTH'), '/api/plans/4%2Fassessment%3Fx%3D1/assessment?goal=STRENGTH')
})

test('unrecordable plans never present unsafe integer totals as exact counts', () => {
  assert.match(countLabel(72), /72/)
  assert.equal(countLabel(Number.MAX_SAFE_INTEGER + 1), 'Poza zakresem zapisu')
})

test('dashboard tonnage changes display units without changing stored kilograms', () => {
  assert.equal(formatTonnage(27657.5).replace(/\s/g, ''), '27,66t')
  assert.equal(formatTonnage(1000).replace(/\s/g, ''), '1t')
  assert.equal(formatTonnage(500).replace(/\s/g, ''), '500kg')
  assert.equal(formatTonnage(0).replace(/\s/g, ''), '0kg')
})

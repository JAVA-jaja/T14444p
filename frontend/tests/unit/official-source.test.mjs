// node --test (Node's own test runner, no extra packages)
import test from 'node:test'
import assert from 'node:assert/strict'
import { hostOf, isOfficialText, currentEffectiveOn, byEffectiveDesc } from '../../src/subsystems/law-repository/lib/officialSource.js'

const OCS = 'https://searchlaw.ocs.go.th/council-of-state/#/public/doc/abc'

test('official text needs a source and a government link', () => {
  assert.equal(hostOf('https://www.ocs.go.th/searchlaw'), 'ocs.go.th')
  assert.equal(hostOf('not a url'), '')
  assert.equal(isOfficialText({ source: 'สำนักงานคณะกรรมการกฤษฎีกา (searchlaw.ocs.go.th)', sourceUrl: OCS }), true)
  assert.equal(isOfficialText({ source: 'สำนักงานคณะกรรมการกฤษฎีกา', sourceUrl: '' }), false)
  assert.equal(isOfficialText({ source: 'บล็อก', sourceUrl: 'https://example.com/?x=go.th' }), false)
  assert.equal(isOfficialText({ source: '', sourceUrl: OCS }), false)
  assert.equal(isOfficialText(undefined), false)
})

test('effective date of the current version and ordering', () => {
  const a = { id: 'L9', versions: [{ no: 1, effectiveOn: '2017-02-12' }] }
  const b = { id: 'L10', versions: [{ no: 1, effectiveOn: '1975-02-19' }, { no: 2, effectiveOn: '2023-06-22' }] }
  const c = { id: 'L99', versions: [] }
  assert.equal(currentEffectiveOn(b), '2023-06-22')
  assert.equal(currentEffectiveOn(c), '')
  assert.deepEqual(byEffectiveDesc([a, c, b]).map(l => l.id), ['L10', 'L9', 'L99'])
})

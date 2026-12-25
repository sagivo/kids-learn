import test from 'node:test'
import assert from 'node:assert/strict'
import { fileURLToPath } from 'node:url'
import { nextPatch, releaseVersion, replacement } from './version.mjs'
import { publish, universalApk } from './play.mjs'

const bundle = fileURLToPath(import.meta.url)
test('release tags are ordered, deterministic, and distinct from store build 8', () => {
  assert.deepEqual(releaseVersion('v1.5.2'), { version: '1.5.2', build: 1005002 })
  assert.ok(releaseVersion('v2.0.0').build > releaseVersion('v1.999.999').build)
  for (const tag of ['v1.5.1', 'v1.6.0-preview', 'v01.5.2', 'v1.5.1000', 'v2101.0.0', 'v2.0.0; echo']) {
    assert.throws(() => releaseVersion(tag))
  }
})

function fake(releases = [], bundles = [], versionCode = 1005002) {
  const calls = []
  const call = async (method, path, body) => {
    calls.push({ method, path, body })
    if (path === '/edits') return { id: 'test' }
    if (path.endsWith('/production')) return { releases }
    if (path.endsWith('/bundles')) return { bundles }
    if (path.endsWith('uploadType=media')) return { versionCode }
    return {}
  }
  return { calls, run: () => publish(call, '1.5.2', '1005002', 'New lessons', bundle) }
}

test('Play commits a completed production release with notes', async () => {
  const { calls, run } = fake()
  await run()
  assert.deepEqual(calls.at(-2).body, { track: 'production', releases: [{ name: '1.5.2', status: 'completed', versionCodes: ['1005002'], releaseNotes: [{ language: 'en-US', text: 'New lessons' }] }] })
  assert.equal(calls.at(-1).path, '/edits/test:commit')
})

test('reruns skip completed releases and reuse an uploaded bundle', async () => {
  const done = fake([{ status: 'completed', versionCodes: ['1005002'] }])
  await done.run()
  assert.deepEqual(done.calls.map(c => c.method), ['POST', 'GET', 'DELETE'])
  const retry = fake([], [{ versionCode: 1005002 }])
  await retry.run()
  assert.deepEqual(retry.calls.map(c => c.method), ['POST', 'GET', 'GET', 'PUT', 'POST'])
})

test('never commit a mismatched bundle or replace an ongoing or newer release', async () => {
  for (const { calls, run } of [fake([], [], 8), fake([{status:'inProgress'}]), fake([{status:'completed', versionCodes:['2000000']}])]) {
    await assert.rejects(run)
    assert.equal(calls.at(-1).method, 'DELETE')
    assert.ok(!calls.some(c => c.method === 'PUT'))
  }
})


test('download only the universal APK for the requested Play build', async () => {
  const apk = Buffer.from('apk')
  const paths = []
  const call = async (method, path) => {
    assert.equal(method, 'GET')
    paths.push(path)
    return paths.length === 1 ? { generatedApks: [{ generatedUniversalApk: { downloadId: 'a/b' } }] } : apk
  }
  assert.equal(await universalApk(call, '1005002'), apk)
  assert.deepEqual(paths, ['/generatedApks/1005002', '/generatedApks/1005002/downloads/a%2Fb:download?alt=media'])
  await assert.rejects(universalApk(async () => ({ generatedApks: [{}] }), '1005002'), /No universal APK/)
})


test('one-command release increments patch and scopes replacement to its predecessor', () => {
  assert.equal(nextPatch('v1.5.3'), 'v1.5.4')
  assert.equal(nextPatch('v1.5.999'), 'v1.6.0')
  assert.equal(replacement('Normal release', 'v1.5.4'), '')
  const body = 'New stories\n<!-- replace-pending: v1.5.3 -->'
  assert.equal(replacement(body, 'v1.5.4'), '1.5.3')
  assert.throws(() => replacement(body, 'v1.5.5'), /previous patch/)
})

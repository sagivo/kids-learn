import { sign } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'

const host = 'https://androidpublisher.googleapis.com'
const app = '/androidpublisher/v3/applications/dev.littlegrove'

async function login() {
  const account = JSON.parse(process.env.PLAY_SERVICE_ACCOUNT_JSON)
  const aud = 'https://oauth2.googleapis.com/token'
  const iat = Math.floor(Date.now() / 1000)
  const encode = obj => Buffer.from(JSON.stringify(obj)).toString('base64url')
  const claims = { iss: account.client_email, aud, iat, exp: iat + 3600, scope: 'https://www.googleapis.com/auth/androidpublisher' }
  const unsigned = `${encode({ alg: 'RS256', typ: 'JWT' })}.${encode(claims)}`
  const assertion = `${unsigned}.${sign('sha256', Buffer.from(unsigned), account.private_key).toString('base64url')}`
  const response = await fetch(aud, { method: 'POST', body: new URLSearchParams({ assertion, grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer' }) })
  const { access_token } = await response.json()
  if (!access_token) throw Error(`Google service account login failed: ${response.status}`)
  return async (method, path, data) => {
    const binary = Buffer.isBuffer(data)
    const headers = { Authorization: `Bearer ${access_token}`, 'Content-Type': binary ? 'application/octet-stream' : 'application/json' }
    const r = await fetch(host + (binary ? '/upload' : '') + app + path, { method, headers, body: binary ? data : JSON.stringify(data) })
    if (r.ok && path.endsWith('?alt=media')) return Buffer.from(await r.arrayBuffer())
    const json = await r.json().catch(() => ({}))
    if (!r.ok) throw Error(`Google Play ${method} ${path} (${r.status}): ${json.error?.message || r.statusText}`)
    return json
  }
}

export async function universalApk(call, code) {
  if (!/^\d+$/.test(code)) throw Error('Expected a Play version code')
  const path = `/generatedApks/${code}`
  const { generatedApks = [] } = await call('GET', path)
  const id = generatedApks.find(a => a.generatedUniversalApk)?.generatedUniversalApk.downloadId
  if (!id) throw Error(`No universal APK available for ${code}`)
  return call('GET', `${path}/downloads/${encodeURIComponent(id)}:download?alt=media`)
}

export async function publish(call, version, code, notes, bundle) {
  const { id } = await call('POST', '/edits', {})
  if (!id) throw Error('No Play edit ID')
  const edit = `/edits/${id}`
  let committed = false
  try {
    const track = await call('GET', `${edit}/tracks/production`)
    const releases = track.releases || []
    if (releases.some(r => r.status === 'completed' && r.versionCodes?.includes(code))) {
      console.log(`Production already contains ${code}`)
      return
    }
    if (releases.some(r => r.status !== 'completed' || r.versionCodes?.some(c => Number(c) > Number(code)))) {
      throw Error('Resolve the existing draft, staged rollout or newer production release first.')
    }
    const { bundles = [] } = await call('GET', `${edit}/bundles`)
    if (!bundles.some(b => String(b.versionCode) === code)) {
      const upload = await call('POST', `${edit}/bundles?uploadType=media`, readFileSync(bundle))
      if (String(upload.versionCode) !== code) throw Error('Unexpected version code from Play')
    }
    const release = { name: version, versionCodes: [code], status: 'completed', releaseNotes: [{ language: 'en-US', text: notes }] }
    await call('PUT', `${edit}/tracks/production`, { track: 'production', releases: [release] })
    await call('POST', `${edit}:commit`)
    committed = true
    console.log(`Submitted Google Play production ${version} (${code})`)
  } finally {
    if (!committed) await call('DELETE', edit).catch(() => {})
  }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const call = await login()
  if (process.argv[2] === '--apk') {
    writeFileSync(process.argv[3], await universalApk(call, process.env.BUILD))
  } else if (process.argv[2] === '--check') {
    const { id } = await call('POST', '/edits', {})
    try {
      const track = await call('GET', `/edits/${id}/tracks/production`)
      console.log('Play production track readable:', track.releases?.map(r => r.versionCodes))
    } finally {
      await call('DELETE', `/edits/${id}`)
    }
  } else {
    const { VERSION, BUILD, NOTES_FILE } = process.env
    await publish(call, VERSION, BUILD, readFileSync(NOTES_FILE, 'utf8'), process.argv[2])
  }
}

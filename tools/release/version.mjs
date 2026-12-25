import { readFileSync, writeFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'
import { storeNotes } from './release-notes.mjs'

export function releaseVersion(tag) {
  const match = /^v(0|[1-9]\d{0,3})\.(0|[1-9]\d{0,2})\.(0|[1-9]\d{0,2})$/.exec(tag)
  if (!match) throw Error('Publish a stable release named vMAJOR.MINOR.PATCH (minor and patch below 1000).')
  const [, major, minor, patch] = match
  const build = Number(major) * 1_000_000 + Number(minor) * 1000 + Number(patch)
  if (build <= 1005001 || build > 2100000000) throw Error('Use a version newer than 1.5.1 within the Play versionCode limit.')
  return { version: tag.slice(1), build }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const { release } = JSON.parse(readFileSync(process.env.GITHUB_EVENT_PATH))
  if (!release || release.draft || release.prerelease || release.tag_name !== process.env.GITHUB_REF_NAME) {
    throw Error('Expected a published stable release matching the checked-out tag.')
  }
  const { version, build } = releaseVersion(release.tag_name)
  const notes = storeNotes(release.body || '') || `Pip and Maple ${version}`
  const path = `${process.env.RUNNER_TEMP}/notes.txt`
  writeFileSync(path, notes)
  writeFileSync('ios/Version.xcconfig', `MARKETING_VERSION = ${version}\nCURRENT_PROJECT_VERSION = ${build}\n`)
  writeFileSync(process.env.GITHUB_ENV, `VERSION=${version}\nBUILD=${build}\nNOTES_FILE=${path}\n`, { flag: 'a' })
  console.log(`Pip and Maple ${version} (${build})`)
}

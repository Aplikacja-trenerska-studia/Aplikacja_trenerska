import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { readFileSync, readdirSync, statSync } from 'node:fs'
import test from 'node:test'
import { exerciseGuideKey, exerciseIllustration, exerciseIllustrationPath, movementPatternLabels } from '../src/lib/exercise-guides.ts'

const guides = JSON.parse(readFileSync(new URL('../../backend/src/main/resources/exercise-guides.json', import.meta.url), 'utf8'))
const sql = readFileSync(new URL('../../backend/src/main/resources/db/migration/V4__seed_exercise_catalog.sql', import.meta.url), 'utf8')
const manifest = JSON.parse(readFileSync(new URL('../../tools/exercise-media.manifest.json', import.meta.url), 'utf8'))
const illustrations = manifest.assets.filter((asset) => asset.kind === 'exercise-illustration')

test('one authored guide covers every canonical exercise, independent of generated database IDs', () => {
  const canonical = [...sql.matchAll(/\('([^']+)', '([^']+)', '([^']+)',/g)].map(([, name, muscleGroup, type]) => ({ name, muscleGroup, type }))
  assert.equal(canonical.length, 48)
  assert.equal(guides.length, 48)
  assert.equal(new Set(guides.map((guide) => guide.key)).size, 48)
  for (const exercise of canonical) {
    const guide = guides.find((item) => item.name === exercise.name && item.type === exercise.type && item.muscleGroup === exercise.muscleGroup)
    assert.ok(guide, exercise.name)
    assert.equal(exerciseGuideKey({ ...exercise, id: 987654 }, guide), guide.key)
    assert.equal(guide.instructions.length, 3)
    assert.equal(guide.tips.length, 2)
    assert.ok(movementPatternLabels[guide.movementPattern])
    assert.ok(Array.isArray(guide.equipment))
  }
})

test('similar names, mismatched exercise identities and unknown keys never receive an illustration', () => {
  const first = guides[0]
  assert.equal(exerciseGuideKey({ ...first, name: first.name + ' zmodyfikowane' }), null)
  assert.equal(exerciseGuideKey({ ...first, type: 'HOME' }), null)
  assert.equal(exerciseGuideKey({ ...first, muscleGroup: 'BACK' }), null)
  assert.equal(exerciseGuideKey(first, { ...first, key: 'other' }), null)
  assert.equal(exerciseGuideKey({ ...first, name: 'Ćwiczenie własne' }, first), null)
  for (const key of ['../file', 'unknown', '', 'classic-push-up.gif', 'classic-push-up.webp']) {
    assert.equal(exerciseIllustrationPath(key), null)
    assert.equal(exerciseIllustrationPath(key, 'thumbnail'), null)
    assert.equal(exerciseIllustration(key), null)
  }
})

test('every illustration exposes its authored phases and anatomical muscle groups', () => {
  assert.equal(illustrations.length, 48)
  assert.equal(new Set(illustrations.map((asset) => asset.key)).size, 48)
  for (const guide of guides) {
    const asset = illustrations.find((item) => item.key === guide.key)
    assert.ok(asset, guide.key)
    assert.equal(asset.name, guide.name)
    const metadata = exerciseIllustration(guide.key)
    assert.ok(metadata, guide.key)
    const expectedPhases = guide.key === 'burpee-without-push-up' ? 5 : 2
    assert.equal(metadata.phaseLabels.length, expectedPhases, `${guide.key}: complete authored movement sequence`)
    assert.ok(metadata.primaryMuscles.length > 0, `${guide.key}: primary muscles`)
    assert.ok(Array.isArray(metadata.secondaryMuscles), `${guide.key}: authored assisting or stabilizing muscles, including an empty list for isolation`)
    for (const field of ['phaseLabels', 'primaryMuscles', 'secondaryMuscles']) {
      assert.deepEqual(metadata[field], asset[field], `${guide.key}: ${field} matches authored manifest`)
      for (const value of metadata[field]) assert.ok(typeof value === 'string' && value.trim() && !value.includes('\ufffd'), `${guide.key}: valid UTF-8 ${field}`)
    }
  }
})

function staticWebp(data, label) {
  assert.equal(data.subarray(0, 4).toString('ascii'), 'RIFF', `${label}: RIFF header`)
  assert.equal(data.subarray(8, 12).toString('ascii'), 'WEBP', `${label}: WEBP format`)
  assert.equal(data.readUInt32LE(4) + 8, data.length, `${label}: complete RIFF container`)
  let dimensions
  let bitstream = false
  let lossless = false
  for (let offset = 12; offset + 8 <= data.length;) {
    const type = data.subarray(offset, offset + 4).toString('ascii')
    const length = data.readUInt32LE(offset + 4)
    const start = offset + 8
    assert.ok(start + length <= data.length, `${label}: complete ${type} chunk`)
    assert.ok(!['ANIM', 'ANMF'].includes(type), `${label}: static illustration has no animation chunks`)
    if (type === 'VP8X') {
      assert.equal(data[start] & 0x02, 0, `${label}: animation flag is absent`)
      dimensions = [data.readUIntLE(start + 4, 3) + 1, data.readUIntLE(start + 7, 3) + 1]
    } else if (type === 'VP8 ') {
      assert.equal(data.subarray(start + 3, start + 6).toString('hex'), '9d012a', `${label}: VP8 key frame`)
      dimensions = [data.readUInt16LE(start + 6) & 0x3fff, data.readUInt16LE(start + 8) & 0x3fff]
      bitstream = true
    } else if (type === 'VP8L') {
      assert.equal(data[start], 0x2f, `${label}: lossless signature`)
      const packed = data.readUInt32LE(start + 1)
      dimensions = [(packed & 0x3fff) + 1, ((packed >>> 14) & 0x3fff) + 1]
      bitstream = true
      lossless = true
    }
    offset = start + length + (length % 2)
  }
  assert.ok(bitstream, `${label}: actual image bitstream`)
  return { dimensions, lossless }
}

test('all 48 guides ship with lossless full illustrations and static WebP thumbnails', () => {
  const expectedFiles = []
  for (const guide of guides) {
    const asset = illustrations.find((item) => item.key === guide.key)
    for (const [size, suffix, dimensions] of [['detail', '', [1536, 1024]], ['thumbnail', '-thumb', [640, 427]]]) {
      const path = exerciseIllustrationPath(guide.key, size)
      assert.equal(path, `/exercise-illustrations/${guide.key}${suffix}.webp`)
      expectedFiles.push(`${guide.key}${suffix}.webp`)
      const file = new URL(`../public${path}`, import.meta.url)
      assert.ok(statSync(file).size > 1000, `${guide.key} ${size}: nonempty illustration`)
      const data = readFileSync(file)
      const decoded = staticWebp(data, `${guide.key} ${size}`)
      assert.deepEqual(decoded.dimensions, dimensions)
      if (size === 'detail') assert.equal(decoded.lossless, true, `${guide.key}: full illustration is lossless WebP`)
      assert.equal(asset[size === 'detail' ? 'file' : 'thumbnail'], `frontend/public${path}`)
      assert.equal(createHash('sha256').update(data).digest('hex'), asset[size === 'detail' ? 'sha256' : 'thumbnailSha256'])
    }
  }
  const mediaFiles = readdirSync(new URL('../public/exercise-illustrations/', import.meta.url)).filter((name) => /\.(webp|gif)$/i.test(name))
  assert.deepEqual(mediaFiles.sort(), expectedFiles.sort(), 'Exactly 48 illustration/thumbnail pairs and no GIF files')
})

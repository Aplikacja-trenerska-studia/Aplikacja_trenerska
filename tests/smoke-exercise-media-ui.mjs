import assert from 'node:assert/strict'
import { mkdir, readFile } from 'node:fs/promises'
import { createRequire } from 'node:module'
import { resolve } from 'node:path'

const require = createRequire(import.meta.url)
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'playwright')
const app = new URL(process.env.APP_URL || 'http://127.0.0.1:3000')
assert.ok(app.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(app.hostname), 'Use a local frontend only')
const output = resolve('backend/target/exercise-media-review')
await mkdir(output, { recursive: true })
const guides = JSON.parse(await readFile(new URL('../backend/src/main/resources/exercise-guides.json', import.meta.url), 'utf8'))
const manifest = JSON.parse(await readFile(new URL('../tools/exercise-media.manifest.json', import.meta.url), 'utf8'))
const illustrations = manifest.assets.filter((asset) => asset.kind === 'exercise-illustration')
assert.equal(illustrations.length, 48, 'One authored illustration per canonical exercise')
const illustrationByKey = new Map(illustrations.map((asset) => [asset.key, asset]))
const exercises = guides.map(({ name, muscleGroup, type, ...guide }, index) => ({ id: index + 100, name, muscleGroup, type, description: guide.instructions[0], guide }))
const custom = { id: 999, name: 'Ćwiczenie własne', muscleGroup: 'BACK', type: 'HOME', description: 'Indywidualny opis ruchu.', guide: null }
const selected = exercises.find((exercise) => exercise.guide.key === 'classic-push-up')
const user = { id: 1, email: 'media@example.test', displayName: 'Anna', role: 'USER' }
const token = `test.${Buffer.from(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + 3600 })).toString('base64url')}.signature`
const plan = { id: 10, name: 'Plan techniki', description: null, createdAt: '2026-12-14T10:00:00Z', shared: false, shareToken: null, days: [{ id: 20, dayIndex: 0, name: 'Dzień A', exercises: [{ id: 30, orderIndex: 0, exercise: selected, sets: 2, reps: 8, weight: 0 }] }] }
const errors = [], gifRequests = [], oldPhotoRequests = []
const illustrationResponses = []
let browser

async function setup(context, { expectedMissingIllustrations = [] } = {}) {
  await context.addInitScript(({ user, token }) => {
    if (!/^https?:$/.test(location.protocol)) return
    localStorage.setItem('aplikacja_trenerska_access_token', token)
    localStorage.setItem('aplikacja_trenerska_user', JSON.stringify(user))
  }, { user, token })
  await context.route('**/api/**', (route) => {
    const url = new URL(route.request().url())
    if (route.request().method() !== 'GET') {
      errors.push(`Unexpected mock API mutation: ${route.request().method()} ${url.pathname}`)
      return route.fulfill({ status: 405, json: { message: 'Read-only UI smoke fixture' } })
    }
    let value
    if (url.pathname === '/api/users/me') value = user
    else if (url.pathname === '/api/exercises') {
      value = exercises.filter((exercise) => (!url.searchParams.get('q') || exercise.name.toLocaleLowerCase('pl').includes(url.searchParams.get('q').toLocaleLowerCase('pl'))) && (!url.searchParams.get('muscleGroup') || url.searchParams.get('muscleGroup') === exercise.muscleGroup) && (!url.searchParams.get('type') || url.searchParams.get('type') === exercise.type))
    } else if (url.pathname.startsWith('/api/exercises/')) value = [...exercises, custom].find((exercise) => String(exercise.id) === url.pathname.split('/').at(-1))
    else if (url.pathname === '/api/plans/10') value = plan
    else if (url.pathname === '/api/plans') value = [plan]
    else { errors.push(`Unexpected mock API: ${url.pathname}`); return route.fulfill({ status: 500, json: { message: 'Unexpected mock endpoint' } }) }
    return route.fulfill({ status: value ? 200 : 404, json: value || { message: 'Ćwiczenie nie istnieje.' } })
  })
  context.on('request', (request) => {
    if (/\.gif(?:[?#]|$)/i.test(request.url())) gifRequests.push(request.url())
    if (new URL(request.url()).pathname.startsWith('/exercise-photos/')) oldPhotoRequests.push(request.url())
  })
  context.on('response', (response) => {
    const path = new URL(response.url()).pathname
    if (path.startsWith('/exercise-illustrations/')) illustrationResponses.push({ url: response.url(), status: response.status(), expectedMissing: expectedMissingIllustrations.includes(path) })
  })
  context.on('page', (page) => page.on('pageerror', (error) => errors.push(error.message)))
}

async function noOverflow(page) {
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1), `Horizontal overflow at ${page.viewportSize().width}px`)
}

async function loadedIllustration(image, path, width, height) {
  await image.waitFor()
  assert.equal(new URL(await image.getAttribute('src'), app).pathname, path)
  await image.scrollIntoViewIfNeeded()
  const element = await image.elementHandle()
  await element.waitForElementState('visible')
  await element.evaluate((illustration) => illustration.decode())
  assert.deepEqual(await image.evaluate((illustration) => [illustration.complete, illustration.naturalWidth, illustration.naturalHeight]), [true, width, height], `${path}: decoded illustration`)
}

async function staticInterface(page) {
  assert.equal(await page.getByRole('button', { name: /(?:odtwórz|zatrzymaj).*animacj/i }).count(), 0, 'No animation controls')
  assert.equal(await page.locator('main img[src*=".gif"], main video').count(), 0, 'No animated exercise media')
  assert.equal(gifRequests.length, 0, 'Static exercise interface must never request GIFs')
  assert.equal(oldPhotoRequests.length, 0, 'Exercise guides must never request the replaced photographs')
}

async function exactWrittenGuide(page, exercise) {
  const { guide } = exercise
  const instructions = page.getByRole('region', { name: `Wykonanie ćwiczenia: ${exercise.name}`, exact: true })
  assert.deepEqual(await instructions.locator('ol > li').allTextContents(), guide.instructions, `${guide.key}: exact instructions`)
  assert.deepEqual(await page.locator('main aside ul > li').allTextContents(), guide.tips, `${guide.key}: exact tips`)
  const equipment = page.locator('main dl > div').filter({ has: page.getByText('Sprzęt', { exact: true }) }).locator('dd')
  assert.equal(await equipment.textContent(), guide.equipment.length ? guide.equipment.join(', ') : 'Bez dodatkowego sprzętu')
}

async function exactGuide(page, exercise) {
  const { guide } = exercise
  const metadata = illustrationByKey.get(guide.key)
  assert.ok(metadata, `${guide.key}: authored illustration metadata`)
  const image = page.getByRole('img', { name: `Ilustracja ćwiczenia: ${exercise.name}. Kolejne fazy ruchu z zaznaczonymi mięśniami.`, exact: true })
  assert.equal(await page.locator('main img').count(), 1)
  await loadedIllustration(image, `/exercise-illustrations/${guide.key}.webp`, 1536, 1024)
  const phases = page.getByRole('list', { name: `Fazy ruchu: ${exercise.name}`, exact: true })
  const phaseLabels = (await phases.locator('li').allTextContents()).map((label) => label.replace(/^\d+\.\s*/, '').trim())
  assert.deepEqual(phaseLabels, metadata.phaseLabels, `${guide.key}: exact ordered movement phases`)
  const muscles = page.locator('main dl[aria-label="Zaangażowane mięśnie"]')
  for (const [label, expected] of [['Mięśnie główne', metadata.primaryMuscles], ['Pomocniczo i stabilizacja', metadata.secondaryMuscles]]) {
    const definition = muscles.locator('div').filter({ has: page.getByText(label, { exact: true }) }).locator('dd')
    if (expected.length) assert.equal(await definition.textContent(), expected.join(', '), `${guide.key}: ${label}`)
    else assert.equal(await definition.count(), 0, `${guide.key}: no fabricated assisting muscles`)
  }
  const enlarge = page.getByRole('link', { name: /^Powiększ ilustrację/ })
  assert.equal(new URL(await enlarge.getAttribute('href'), app).pathname, `/exercise-illustrations/${guide.key}.webp`)
  assert.equal(await enlarge.getAttribute('target'), '_blank')
  await exactWrittenGuide(page, exercise)
  await staticInterface(page)
}

try {
  browser = await chromium.launch({ headless: true, ...(process.env.UI_CHROME_PATH ? { executablePath: process.env.UI_CHROME_PATH } : {}) })
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 }, serviceWorkers: 'block' })
  await setup(context)
  const page = await context.newPage()
  page.setDefaultTimeout(15_000)
  await page.goto(new URL('/cwiczenia', app).href)
  await page.getByRole('heading', { name: 'Baza ćwiczeń', exact: true }).waitFor()
  await page.getByRole('status').filter({ hasText: 'Liczba wyników: 48' }).waitFor()
  assert.equal(await page.locator('main img').count(), 48)
  for (const exercise of exercises) {
    const card = page.getByRole('link', { name: exercise.name, exact: true })
    await loadedIllustration(card.locator('img'), `/exercise-illustrations/${exercise.guide.key}-thumb.webp`, 640, 427)
  }
  await staticInterface(page)
  await noOverflow(page)
  await page.evaluate(() => window.scrollTo(0, 0))
  await page.screenshot({ path: resolve(output, 'catalog-desktop.png'), fullPage: true })

  await page.getByLabel('Partia mięśniowa', { exact: true }).selectOption('CHEST')
  await page.getByRole('button', { name: 'Filtruj', exact: true }).click()
  await page.getByRole('status').filter({ hasText: 'Liczba wyników: 4' }).waitFor()
  await page.getByRole('link', { name: selected.name, exact: true }).click()
  await page.getByRole('heading', { name: selected.name, level: 1, exact: true }).waitFor()
  await exactGuide(page, selected)
  const popupPromise = context.waitForEvent('page')
  await page.getByRole('link', { name: /^Powiększ ilustrację/ }).click()
  const enlarged = await popupPromise
  await enlarged.waitForURL(new URL(`/exercise-illustrations/${selected.guide.key}.webp`, app).href)
  await enlarged.waitForLoadState('domcontentloaded')
  assert.equal(new URL(enlarged.url()).pathname, `/exercise-illustrations/${selected.guide.key}.webp`, 'Enlargement opens the original illustration in a new tab')
  await enlarged.close()
  for (const exercise of exercises.filter((exercise) => exercise !== selected)) {
    await page.goto(new URL(`/cwiczenia/${exercise.id}`, app).href)
    await page.getByRole('heading', { name: exercise.name, level: 1, exact: true }).waitFor()
    await exactGuide(page, exercise)
  }
  await page.goto(new URL(`/cwiczenia/${selected.id}`, app).href)
  await page.getByRole('heading', { name: selected.name, level: 1, exact: true }).waitFor()
  await page.setViewportSize({ width: 375, height: 812 })
  await exactGuide(page, selected)
  await noOverflow(page)
  await page.screenshot({ path: resolve(output, 'guide-mobile.png'), fullPage: true })

  // The compact guide in an existing plan opens with Enter and unloads on close.
  await page.goto(new URL('/plany/10', app).href)
  await page.getByRole('heading', { name: plan.name, exact: true }).waitFor()
  const summary = page.locator('summary').filter({ hasText: /^Ilustracja i instrukcja$/ })
  assert.equal(await page.locator('main img').count(), 0, 'Closed compact guide does not mount its illustration')
  await summary.focus()
  await page.keyboard.press('Enter')
  await exactGuide(page, selected)
  await noOverflow(page)
  await page.screenshot({ path: resolve(output, 'guide-plan-mobile.png'), fullPage: true })
  await summary.focus()
  await page.keyboard.press('Enter')
  // Closing details removes descendants from the accessibility tree before its
  // native toggle event reaches React. Wait for actual DOM unmount as well.
  await page.locator('main img').waitFor({ state: 'detached' })
  assert.equal(await page.locator('main img').count(), 0, 'Closing the guide unmounts its illustration')
  assert.equal(await page.locator('main section[aria-label^="Wykonanie ćwiczenia:"]').count(), 0, 'Closing the guide unmounts its instructions from the DOM')
  await staticInterface(page)
  await noOverflow(page)

  await page.goto(new URL('/cwiczenia/999', app).href)
  await page.getByRole('heading', { name: custom.name, exact: true }).waitFor()
  assert.equal(await page.locator('main img').count(), 0)
  await staticInterface(page)
  await page.getByText(custom.description, { exact: true }).first().waitFor()
  await noOverflow(page)

  await page.goto(new URL('/cwiczenia', app).href)
  await page.getByRole('status').filter({ hasText: 'Liczba wyników: 48' }).waitFor()
  await noOverflow(page)
  await staticInterface(page)
  await page.screenshot({ path: resolve(output, 'catalog-mobile.png'), fullPage: true })

  const reducedContext = await browser.newContext({ viewport: { width: 375, height: 812 }, reducedMotion: 'reduce', serviceWorkers: 'block' })
  await setup(reducedContext)
  const reduced = await reducedContext.newPage()
  reduced.setDefaultTimeout(15_000)
  await reduced.goto(new URL(`/cwiczenia/${selected.id}`, app).href)
  await reduced.getByRole('heading', { name: selected.name, level: 1, exact: true }).waitFor()
  await exactGuide(reduced, selected)
  await noOverflow(reduced)
  await reduced.screenshot({ path: resolve(output, 'guide-reduced-motion.png'), fullPage: true })

  // A failed asset must preserve the complete written guide, independently of
  // browser cache in the contexts that already loaded all illustrations above.
  const missingPath = `/exercise-illustrations/${selected.guide.key}.webp`
  const failureContext = await browser.newContext({ viewport: { width: 375, height: 812 }, serviceWorkers: 'block' })
  await setup(failureContext, { expectedMissingIllustrations: [missingPath] })
  await failureContext.route(`**${missingPath}`, (route) => route.fulfill({ status: 404, contentType: 'text/plain', body: 'Missing illustration fixture' }))
  const failed = await failureContext.newPage()
  failed.setDefaultTimeout(15_000)
  await failed.goto(new URL(`/cwiczenia/${selected.id}`, app).href)
  await failed.getByRole('heading', { name: selected.name, level: 1, exact: true }).waitFor()
  await failed.locator('main figure').scrollIntoViewIfNeeded()
  await failed.getByText('Ilustracja nie została wczytana. Instrukcja jest dostępna poniżej.', { exact: true }).waitFor()
  await failed.locator('main img').waitFor({ state: 'detached' })
  await exactWrittenGuide(failed, selected)
  await staticInterface(failed)
  await noOverflow(failed)
  await failed.screenshot({ path: resolve(output, 'guide-image-fallback-mobile.png'), fullPage: true })
  assert.ok(illustrationResponses.some(({ status, expectedMissing }) => status === 404 && expectedMissing), 'Missing illustration scenario actually reaches the asset error handler')
  assert.equal(gifRequests.length, 0, 'No GIF requests in catalog, details, plan, custom fallback or reduced motion')
  assert.equal(oldPhotoRequests.length, 0, 'No replaced exercise photograph requests')
  assert.deepEqual(illustrationResponses.filter(({ status, expectedMissing }) => status !== 200 && !expectedMissing), [], 'Every requested illustration responds successfully except the explicit failure fixture')
  assert.deepEqual(errors, [], 'Browser errors or unexpected API requests')
  console.log('PASS: 48 decoded WebP thumbnails and full illustrations, exact phases/muscles/instructions, enlargement, filter, keyboard disclosure and DOM unmount, unknown and failed-image fallbacks, reduced motion, 375px layout, no GIF/old-photo requests or animation controls, no browser errors.')
} finally {
  await browser?.close()
}

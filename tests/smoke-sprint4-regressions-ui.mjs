import assert from 'node:assert/strict'
import { mkdir } from 'node:fs/promises'
import { createRequire } from 'node:module'
import { resolve } from 'node:path'

// Requires a running local frontend and Playwright installed locally or exposed through NODE_PATH.
// All API requests are mocked; no backend, database or real accounts are used.
const { chromium } = createRequire(import.meta.url)('playwright')
const app = new URL(process.env.APP_URL || 'http://localhost:5173')
assert.ok(app.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(app.hostname), 'Use a local frontend only')
const output = resolve('backend/target/sprint4-ui-regressions')
await mkdir(output, { recursive: true })

function deferred() {
  let resolve
  const promise = new Promise((done) => { resolve = done })
  return { promise, resolve }
}
async function settled(promise, message) {
  let timer
  try {
    return await Promise.race([promise, new Promise((_, reject) => { timer = setTimeout(() => reject(new Error(message)), 15_000) })])
  } finally { clearTimeout(timer) }
}

const users = {
  A: { id: 1, email: 'alice@example.test', displayName: 'Alice', role: 'USER' },
  B: { id: 2, email: 'bob@example.test', displayName: 'Bob', role: 'USER' },
}
const tokens = Object.fromEntries(Object.entries(users).map(([key, user]) => [key,
  `test.${Buffer.from(JSON.stringify({ sub: user.email, exp: Math.floor(Date.now() / 1000) + 3600 })).toString('base64url')}.signature-${key}`,
]))
const date = '2026-12-05'
const exercise = { id: 50, name: 'Wyciskanie', muscleGroup: 'CHEST', type: 'STRENGTH', description: null }
const plan = {
  id: 10, name: 'Plan kalendarza', description: null, createdAt: `${date}T10:00:00Z`, shared: false, shareToken: null,
  days: [
    { id: 101, name: 'Dzień A zaplanowany', dayIndex: 0, exercises: [{ id: 201, orderIndex: 0, exercise, sets: 1, reps: 5, weight: 40 }] },
    { id: 102, name: 'Dzień B wykonany', dayIndex: 1, exercises: [{ id: 202, orderIndex: 0, exercise, sets: 1, reps: 6, weight: 45 }] },
  ],
}
const scheduled = { id: 900, date, planId: plan.id, planDayId: 101, planName: plan.name, dayName: plan.days[0].name, note: null, completed: false, completedAt: null }
const requests = [], errors = []
const bobLoginStarted = deferred(), bobLoginReleased = deferred(), bobDataReleased = deferred()
const oldAgendaStarted = deferred(), oldAgendaReleased = deferred(), oldAgendaAborted = deferred()
const dashboardPaths = ['/api/schedule/agenda', '/api/stats/summary', '/api/stats/sessions']
const bobDataStarted = new Map(dashboardPaths.map((path) => [path, deferred()]))
let holdOldAgenda = false, oldAgendaRequest, failResult = false, failCompletion = false, completionConflicts = 0, browser, page
let stage = 'concurrent logins'

function agenda(account, date) {
  return { date, today: [{ ...scheduled, id: account === 'A' ? 1001 : 1002, planName: `PRYWATNY PLAN ${account}`, dayName: `PRYWATNY DZIEŃ ${account}` }], overdue: [], upcoming: [] }
}
function sessions(account) {
  return [1, 2].map((index) => ({ sessionId: `00000000-0000-4000-8000-00000000000${index}`, time: `${date}T12:00:00Z`, planName: `PRYWATNA HISTORIA ${account} ${index}`, dayName: `DZIEŃ HISTORII ${account} ${index}`, exercises: 1, sets: 1, reps: 5, volume: 100 }))
}
const completions = () => requests.filter((request) => request.path === '/api/schedule/900/complete' && request.method === 'POST')
const results = () => requests.filter((request) => request.path === '/api/results' && request.method === 'POST')

try {
  browser = await chromium.launch({ headless: true, ...(process.env.UI_CHROME_PATH ? { executablePath: process.env.UI_CHROME_PATH } : {}) })
  const context = await browser.newContext({ timezoneId: 'Europe/Warsaw', viewport: { width: 1100, height: 1000 }, serviceWorkers: 'block' })
  context.on('requestfailed', (request) => { if (request === oldAgendaRequest) oldAgendaAborted.resolve() })
  context.on('page', (tab) => {
    tab.setDefaultTimeout(15_000)
    tab.on('pageerror', (error) => errors.push(error.message))
    tab.on('console', (message) => { if (/same key|unique.*key/i.test(message.text())) errors.push(message.text()) })
  })
  await context.route('**/api/**', async (route) => {
    const request = route.request(), url = new URL(request.url())
    const account = request.headers().authorization === `Bearer ${tokens.B}` ? 'B' : 'A'
    const body = request.postData() ? request.postDataJSON() : null
    requests.push({ path: url.pathname, method: request.method(), account, body })
    const json = (value, status = 200) => route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(value) })
    if (url.pathname === '/api/auth/login') {
      const login = body.email === users.B.email ? 'B' : 'A'
      if (login === 'B') { bobLoginStarted.resolve(); await bobLoginReleased.promise }
      return json({ accessToken: tokens[login], user: users[login], tokenType: 'Bearer', expiresInMs: 3600000 })
    }
    if (url.pathname === '/api/users/me') return json(users[account])
    if (account === 'B' && dashboardPaths.includes(url.pathname)) {
      bobDataStarted.get(url.pathname).resolve()
      await bobDataReleased.promise
    }
    if (url.pathname === '/api/schedule/agenda') {
      if (account === 'A' && holdOldAgenda) {
        oldAgendaRequest = request
        oldAgendaStarted.resolve()
        await oldAgendaReleased.promise
      }
      return json(agenda(account, url.searchParams.get('date'))).catch((error) => { if (!request.failure()) throw error })
    }
    if (url.pathname === '/api/stats/summary') return json({ from: date, to: date, zone: 'Europe/Warsaw', summary: { sessions: 2, sets: 2, reps: 10, volume: account === 'A' ? 123 : 456, activeWeeks: 1, averageSessionsPerWeek: 1 }, weeks: [{ weekStart: '2026-11-30', sessions: 2, sets: 2, reps: 10, volume: account === 'A' ? 123 : 456 }], records: [] })
    if (url.pathname === '/api/stats/sessions') return json(sessions(account))
    if (url.pathname === '/api/schedule/1001/complete') return json({ ...agenda('A', date).today[0], completed: true })
    if (url.pathname === '/api/plans') return json([plan])
    if (url.pathname === '/api/plans/10') return json(plan)
    if (url.pathname === '/api/schedule' && request.method() === 'GET') return json([scheduled])
    if (url.pathname === '/api/schedule/900' && request.method() === 'PUT') {
      const day = plan.days.find((day) => day.id === body.planDayId)
      Object.assign(scheduled, { date: body.date, planId: body.planId, planDayId: day.id, dayName: day.name, note: body.note })
      return json(scheduled)
    }
    if (url.pathname === '/api/results' && request.method() === 'POST') {
      if (failResult) { failResult = false; return json({ message: 'Test błędu zapisu wyników' }, 503) }
      return json([], 201)
    }
    if (url.pathname === '/api/schedule/900/complete' && request.method() === 'POST') {
      if (body && (body.expectedPlanId !== scheduled.planId || body.expectedPlanDayId !== scheduled.planDayId)) {
        completionConflicts++
        return json({ message: 'Wpis w kalendarzu został zmieniony' }, 409)
      }
      if (failCompletion) { failCompletion = false; return json({ message: 'Test błędu oznaczenia' }, 503) }
      scheduled.completed = true
      scheduled.completedAt = `${date}T12:30:00Z`
      return json(scheduled)
    }
    errors.push(`Unexpected API request: ${request.method()} ${url.pathname}`)
    return json({ message: 'Unexpected mock endpoint' }, 500)
  })
  page = await context.newPage()
  const other = await context.newPage()
  await page.goto(new URL('/logowanie', app).href)
  await other.goto(new URL('/logowanie', app).href)
  async function submitLogin(tab, account) {
    await tab.getByLabel('E-mail', { exact: true }).fill(users[account].email)
    await tab.getByLabel('Hasło', { exact: true }).fill('MockPassword123!')
    await tab.getByRole('button', { name: 'Zaloguj się', exact: true }).click()
  }
  await submitLogin(other, 'B')
  await settled(bobLoginStarted.promise, 'Pending login B was not started')
  await submitLogin(page, 'A')
  await page.getByRole('heading', { name: 'Mój profil', exact: true }).waitFor()
  await page.getByRole('link', { name: 'Aplikacja trenerska', exact: true }).click()
  await page.getByRole('heading', { name: 'Witaj, Alice!', exact: true }).waitFor()
  await page.getByText('PRYWATNY PLAN A', { exact: true }).waitFor()
  await page.getByText('PRYWATNA HISTORIA A 2', { exact: false }).waitFor()
  await other.getByRole('heading', { name: 'Mój profil', exact: true }).waitFor()
  // Keep an A request in flight as well as cached A stats/history when the valid session changes.
  holdOldAgenda = true
  await page.getByRole('button', { name: 'Wykonany', exact: true }).click()
  await settled(oldAgendaStarted.promise, 'Pending agenda A was not started')
  bobLoginReleased.resolve()
  await page.getByRole('heading', { name: 'Witaj, Bob!', exact: true }).waitFor()
  assert.doesNotMatch(await page.locator('main').innerText(), /PRYWATN[AY] (?:PLAN|HISTORIA) A|123 kg/, 'Previous account data must disappear before B responses arrive')
  await settled(Promise.all([...bobDataStarted.values()].map((request) => request.promise)), 'Dashboard did not request fresh data for B')
  await settled(oldAgendaAborted.promise, 'Previous account request was not aborted')
  oldAgendaReleased.resolve()
  bobDataReleased.resolve()
  await page.getByText('PRYWATNY PLAN B', { exact: true }).waitFor()
  await page.getByText('PRYWATNA HISTORIA B 2', { exact: false }).waitFor()
  assert.doesNotMatch(await page.locator('main').innerText(), /PRYWATN[AY] (?:PLAN|HISTORIA) A|123 kg/)
  await page.screenshot({ path: resolve(output, 'dashboard-account-b.png'), fullPage: true })
  await other.close()

  async function openScheduledWorkout() {
    await page.goto(new URL(`/kalendarz?miesiac=2026-12&dzien=${date}`, app).href)
    await page.getByRole('link', { name: 'Rozpocznij', exact: true }).click()
    await page.locator('#session-day').waitFor()
    assert.equal(await page.locator('#session-day').inputValue(), '101')
  }
  let minute = 30
  async function saveWorkout() {
    await page.locator('#session-time').fill(`${date}T12:${minute++}`)
    await page.getByRole('button', { name: 'Zapisz trening', exact: true }).click()
  }
  async function savedWorkout() { await page.getByRole('heading', { name: 'Trening zapisany', exact: true }).waitFor() }

  stage = 'different day and independent next workout'
  await openScheduledWorkout()
  await page.locator('#session-day').selectOption('102')
  await saveWorkout()
  await savedWorkout()
  assert.equal(results().at(-1).body.planDayId, 102)
  assert.equal(completions().length, 0, 'Saving a different day must not complete the calendar entry')
  await page.getByRole('button', { name: 'Zapisz kolejny trening', exact: true }).click()
  await page.locator('#session-day').selectOption('101')
  await saveWorkout()
  await savedWorkout()
  assert.equal(completions().length, 0, 'An independent next workout must not reuse the calendar association')
  assert.equal(scheduled.completed, false)

  stage = 'return to scheduled day, failed save and retry'
  await openScheduledWorkout()
  await page.locator('#session-day').selectOption('102')
  await page.locator('#session-day').selectOption('101')
  failResult = true
  await saveWorkout()
  await page.getByRole('alert').filter({ hasText: 'Test błędu zapisu wyników' }).waitFor()
  assert.equal(completions().length, 0, 'A failed result save must not complete the calendar entry')
  await saveWorkout()
  await savedWorkout()
  assert.equal(results().at(-1).body.planDayId, 101)
  assert.equal(completions().length, 1, 'Returning to the original day must preserve the calendar association until a successful save')
  assert.deepEqual(completions()[0].body, { expectedPlanId: 10, expectedPlanDayId: 101 }, 'Auto-completion must identify the plan/day actually saved')
  assert.equal(scheduled.completed, true)
  await page.getByRole('button', { name: 'Zapisz kolejny trening', exact: true }).click()
  await saveWorkout()
  await savedWorkout()
  assert.equal(completions().length, 1, 'The same original day in a next workout must not complete the old entry again')

  stage = 'completion failure does not leak into next workout'
  scheduled.completed = false
  scheduled.completedAt = null
  await openScheduledWorkout()
  failCompletion = true
  await saveWorkout()
  await savedWorkout()
  await page.getByText('Wyniki zapisano, ale nie udało się oznaczyć treningu w kalendarzu. Możesz zrobić to ręcznie w kalendarzu.', { exact: true }).waitFor()
  assert.equal(completions().length, 2)
  await page.getByRole('button', { name: 'Zapisz kolejny trening', exact: true }).click()
  await saveWorkout()
  await savedWorkout()
  assert.equal(completions().length, 2, 'The next workout must not retry a calendar mutation from the previous save')
  assert.equal(scheduled.completed, false)

  stage = 'calendar entry edited in another tab before result save'
  await openScheduledWorkout()
  const editor = await context.newPage()
  await editor.goto(new URL(`/kalendarz?miesiac=2026-12&dzien=${date}`, app).href)
  await editor.getByRole('button', { name: 'Edytuj', exact: true }).click()
  await editor.locator('#schedule-edit-900-day').selectOption('102')
  await editor.getByRole('button', { name: 'Zapisz zmiany', exact: true }).click()
  await editor.getByText('Zmiany zapisane.', { exact: true }).waitFor()
  assert.equal(scheduled.planDayId, 102)
  const beforeConflictResults = results().length
  await saveWorkout()
  await savedWorkout()
  assert.equal(results().length, beforeConflictResults + 1, 'Calendar conflict must not discard the successful result save')
  assert.equal(results().at(-1).body.planDayId, 101)
  assert.deepEqual(completions().at(-1).body, { expectedPlanId: 10, expectedPlanDayId: 101 })
  assert.equal(completionConflicts, 1, 'The changed calendar binding must reject auto-completion with 409')
  assert.equal(scheduled.completed, false)
  await page.getByText('Wyniki zapisano, ale nie udało się oznaczyć treningu w kalendarzu. Możesz zrobić to ręcznie w kalendarzu.', { exact: true }).waitFor()
  const beforeNextCompletion = completions().length
  await page.getByRole('button', { name: 'Zapisz kolejny trening', exact: true }).click()
  await saveWorkout()
  await savedWorkout()
  assert.equal(completions().length, beforeNextCompletion, 'The next workout must not retry the previous conflicting association')
  await editor.reload()
  await editor.locator('article').getByRole('heading', { name: 'Dzień B wykonany', exact: true }).waitFor()
  await editor.locator('article').getByText('Zaplanowany', { exact: true }).waitFor()
  await editor.close()
  await page.setViewportSize({ width: 375, height: 812 })
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), 'Mobile overflow')
  await page.screenshot({ path: resolve(output, 'saved-workout-mobile.png'), fullPage: true })
  assert.deepEqual(errors, [], 'Browser errors, duplicate session keys or unexpected API requests')
  console.log('PASS: concurrent login A→B clears cached data and aborts old requests; distinct sessions at the same time; different/restored plan day; save retry; independent next workout; completion failure; conflicting calendar edit (409); mobile layout.')
} catch (error) {
  await page?.screenshot({ path: resolve(output, 'failure.png'), fullPage: true }).catch(() => {})
  console.error(`FAIL: ${stage}: ${error.message}`)
  throw error
} finally {
  for (const wait of [bobLoginReleased, bobDataReleased, oldAgendaReleased]) wait.resolve()
  await browser?.close()
}

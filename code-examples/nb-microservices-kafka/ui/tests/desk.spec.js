import { test, expect } from '@playwright/test'

test('新契約會審、補件、禁止自行覆核與模擬出單', async ({browser,request}) => {
  const origin = 'http://127.0.0.1:8181'
  const {mode} = await (await request.get('/mode')).json()
  expect(['demo','keycloak']).toContain(mode)
  console.log('執行模式', mode)
  const no = 'NB-' + Date.now()
  const sessions = []
  const checks = []
  const sensitive = /access_token|refresh_token|id_token|client_secret|eyJ[\w-]+\.eyJ[\w-]+\./i
  async function login(name) {
    // 每人各一個瀏覽器環境，避免沿用別人的單一登入狀態。
    const page = await browser.newPage()
    sessions.push(page)
    if (mode === 'keycloak') {
      page.on('request', r => {
        const u = new URL(r.url())
        checks.push(!u.pathname.endsWith('/token') && !sensitive.test(r.url())
          && !sensitive.test(r.postData() || '') && !r.headers().authorization)
      })
      page.on('response', r => {
        if (r.url().startsWith(origin + '/api/') && r.status() === 200)
          checks.push(r.text().then(t => !sensitive.test(t)))
      })
    }
    await page.goto(origin+'/')
    if (mode === 'keycloak') {
      await page.locator('#username').waitFor()
      const auth = new URL(page.url())
      expect(auth.origin).toBe('http://localhost:8280')
      expect(auth.searchParams.get('client_id')).toBe('nb-bff')
      expect(auth.searchParams.get('code_challenge_method')).toBe('S256')
      expect(auth.searchParams.get('response_type')).toBe('code')
      await page.locator('#username').fill(name)
      await page.locator('#password').fill('Local-NB-25!')
      await page.locator('#kc-login').click()
    } else if (name !== 'amy') {
      await page.getByLabel('切換模擬帳號').selectOption(name)
    }
    await expect(page.getByTestId('user')).toHaveText(name)
    await expect(page.getByRole('button',{name:'重新整理'})).toBeEnabled()
    // 只用這個本機教學帳號的身分，重送畫面隱藏的操作。不得輸出權杖。
    const client = page.request
    const headers = mode === 'keycloak'
      ? { 'X-CSRF-TOKEN': (await (await client.get(origin+'/api/csrf')).json()).value }
      : { 'X-Demo-User': name }
    if (mode === 'keycloak') {
      const cookies = await page.context().cookies(origin)
      const session = cookies.find(c => c.name === 'NBSESSION')
      expect(session?.httpOnly && session.sameSite === 'Lax').toBe(true)
      expect(sensitive.test(JSON.stringify(cookies))).toBe(false)
      const storage = await page.evaluate(() => JSON.stringify([localStorage,sessionStorage,document.cookie]))
      expect(sensitive.test(storage) || storage.includes('NBSESSION')).toBe(false)
    }
    const forbidden = async (path,data) => {
      const r = await client.post(origin+'/api/'+path,{headers,data})
      expect(r.status()).toBe(403)
    }
    const work = page.getByTestId('work').filter({hasText:no})
    const refresh = async () => {
      await page.getByRole('button',{name:'重新整理'}).click()
      await expect(page.getByRole('button',{name:'重新整理'})).toBeEnabled()
    }
    const finish = async label => {
      await work.getByRole('button',{name:label,exact:true}).click()
      await expect(page.getByRole('status')).toContainText('已送出')
      await expect(page.getByRole('button',{name:'重新整理'})).toBeEnabled()
    }
    const task = async () => (await (await client.get(origin+'/api/tasks',{headers})).json()).find(t=>t.no===no)
    return {page,work,refresh,finish,task,forbidden}
  }
  const ben = await login('ben')
  await ben.forbidden('cases',{no,amount:20000000,disclosureFlag:true})
  const amy = await login('amy')
  if (mode === 'keycloak') {
    const client = amy.page.request
    const data = {no,amount:20000000,disclosureFlag:true}
    for (const headers of [{},{'X-CSRF-TOKEN':'invalid'}])
      expect((await client.post(origin+'/api/cases',{headers,data})).status()).toBe(403)
    expect((await client.post(origin+'/logout')).status()).toBe(403)
    if (process.env.CHECK_RENEWAL === '1') {
      test.setTimeout(180000)
      // 超過教學用 60 秒存取權杖的有效期。直接呼叫 API，禁止重新導向登入。
      await new Promise(resolve => setTimeout(resolve, 63000))
      const r = await client.get(origin+'/api/me',{maxRedirects:0})
      expect(r.status()).toBe(200)
      expect((await r.json()).name).toBe('amy')
      console.log('BFF 超過存取權杖期限後仍可辨識原使用者')
    }
  }
  await amy.page.getByLabel('要保書編號').fill(no)
  await amy.page.getByRole('button',{name:'啟動流程'}).click()
  await expect(amy.page.getByTestId('case').filter({hasText:no})).toBeVisible()
  const eve = await login('eve')
  await eve.finish('無疑慮')
  await ben.refresh()
  await expect(ben.work).toHaveCount(0)
  const finn = await login('finn')
  await finn.finish('有疑慮')
  const dan = await login('dan')
  await expect(dan.work).toHaveCount(0)
  const review = await ben.task()
  const path = t => 'cases/'+t.id+'/tasks/'+t.taskId+'/decisions'
  await dan.forbidden(path(review),{choice:'APPROVED'})
  await ben.refresh()
  await ben.finish('要求補件')
  await amy.refresh()
  await amy.finish('確認收訖')
  await ben.refresh()
  await ben.finish('核准')
  await expect(ben.work).toHaveCount(0)
  const cara = await login('cara')
  const chief = await cara.task()
  await ben.forbidden(path(chief),{choice:'APPROVED'})
  await cara.finish('核准')
  await expect(async () => {
    await amy.refresh()
    await expect(amy.page.getByTestId('case').filter({hasText:no})).toContainText('LAB-',{timeout:1000})
  }).toPass({timeout:60000})
  const helen = await login('helen')
  await helen.page.getByLabel('流程實例 ID').fill(chief.id)
  await helen.page.getByRole('button',{name:'查詢'}).click()
  const rows = JSON.parse(await helen.page.locator('pre').innerText()).decisions
  expect(rows).toHaveLength(6)
  expect(rows.find(r=>r.STEP==='chief').ACTOR).not.toBe(rows.find(r=>r.STEP==='review').ACTOR)
  if (mode==='keycloak') {
    const before = await helen.page.context().cookies(origin)
    await helen.page.getByRole('button',{name:'登出'}).click()
    await helen.page.locator('#kc-logout').click()
    const old = await browser.newContext()
    await old.addCookies(before)
    expect((await old.request.get(origin+'/api/me')).status()).toBe(401)
    await old.close()
    await expect(helen.page.locator('#username')).toBeVisible()
  }
  expect((await Promise.all(checks)).every(Boolean)).toBe(true)
  await Promise.all(sessions.map(p=>p.close()))
})

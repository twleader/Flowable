import { test, expect } from '@playwright/test'

test('新契約會審、補件、禁止自行覆核與模擬出單', async ({browser,request}) => {
  const origin = 'http://127.0.0.1:8181'
  const {mode} = await (await request.get('/mode')).json()
  expect(['demo','keycloak']).toContain(mode)
  console.log('執行模式', mode)
  const no = 'NB-' + Date.now()
  const sessions = []
  async function login(name) {
    // 每人各一個瀏覽器環境，避免沿用別人的單一登入狀態。
    const page = await browser.newPage()
    sessions.push(page)
    const me = page.waitForRequest(r => r.url() === origin+'/api/me' &&
      (mode === 'keycloak' || r.headers()['x-demo-user'] === name))
    await page.goto(origin+'/')
    if (mode === 'keycloak') {
      await page.locator('#username').fill(name)
      await page.locator('#password').fill('Local-NB-25!')
      await page.locator('#kc-login').click()
    } else if (name !== 'amy') {
      await page.getByLabel('切換模擬帳號').selectOption(name)
    }
    await expect(page.getByTestId('user')).toHaveText(name)
    await expect(page.getByRole('button',{name:'重新整理'})).toBeEnabled()
    // 只用這個本機教學帳號的身分，重送畫面隱藏的操作。不得輸出權杖。
    const headers = mode==='keycloak' ? { Authorization:await (await me).headerValue('authorization') }
                                         : { 'X-Demo-User': name }
    const forbidden = async (path,data) => {
      const r = await request.post('/api/'+path,{headers,data})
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
    const task = async () => (await (await request.get('/api/tasks',{headers})).json()).find(t=>t.no===no)
    return {page,work,refresh,finish,task,forbidden}
  }
  const ben = await login('ben')
  await ben.forbidden('cases',{no,amount:20000000,disclosureFlag:true})
  const amy = await login('amy')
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
  }).toPass({timeout:20000})
  const helen = await login('helen')
  await helen.page.getByLabel('流程實例 ID').fill(chief.id)
  await helen.page.getByRole('button',{name:'查詢'}).click()
  const rows = JSON.parse(await helen.page.locator('pre').innerText()).decisions
  expect(rows).toHaveLength(6)
  expect(rows.find(r=>r.STEP==='chief').ACTOR).not.toBe(rows.find(r=>r.STEP==='review').ACTOR)
  if (mode==='keycloak') {
    await helen.page.getByRole('button',{name:'登出'}).click()
    await expect(helen.page.locator('#username')).toBeVisible()
  }
  await Promise.all(sessions.map(p=>p.close()))
})

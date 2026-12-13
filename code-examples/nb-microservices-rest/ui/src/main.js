import { createApp } from 'vue'
import Keycloak from 'keycloak-js'
import App from './App.vue'
import './style.css'

async function start() {
  const { mode } = await (await fetch('/mode', { cache: 'no-store' })).json()
  let kc
  const redirectUri = location.origin + '/'
  if (mode === 'keycloak') {
    kc = new Keycloak({ url: 'http://127.0.0.1:8180', realm: 'nb', clientId: 'nb-desk' })
    const signedIn = await kc.init({
      onLoad: 'login-required', flow: 'standard', pkceMethod: 'S256',
      checkLoginIframe: false, redirectUri
    })
    if (!signedIn) throw new Error('尚未登入')
  } else if (mode !== 'demo') {
    throw new Error('未知的模式')
  }

  async function api(path, demoName, body) {
    const headers = {}
    if (mode === 'keycloak') {
      try { await kc.updateToken(30) }
      catch { throw new Error('登入已失效，請重新登入。') }
      headers.Authorization = 'Bearer ' + kc.token
    } else headers['X-Demo-User'] = demoName
    if (body) headers['Content-Type'] = 'application/json'
    const response = await fetch('/api/' + path, {
      headers, method: body ? 'POST' : 'GET', body: body ? JSON.stringify(body) : undefined,
      credentials: 'omit', redirect: 'error'
    })
    if (!response.ok) {
      const hints = { 400: '請檢查輸入資料。', 401: '請重新登入。', 403: '沒有執行權限。',
        409: '編號重複或工作已變更，請重新整理。' }
      throw new Error(response.status + '　' + (hints[response.status] || '請確認服務狀態。'))
    }
    if (response.status !== 204) return response.json()
  }
  createApp(App, { mode, api, logout: () => kc.logout({ redirectUri }) }).mount('#app')
}

start().catch(() => {
  document.getElementById('app').textContent = '無法啟動工作台。請確認後端及登入服務，使用 http://127.0.0.1:8181/ 重新開啟。'
})

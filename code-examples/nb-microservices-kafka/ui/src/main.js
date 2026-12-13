import { createApp } from 'vue'
import App from './App.vue'
import './style.css'

async function start() {
  const { mode } = await (await fetch('/mode', { cache: 'no-store', credentials: 'omit' })).json()
  let csrf
  const login = () => location.replace('/oauth2/authorization/keycloak')
  if (mode === 'keycloak') {
    const response = await fetch('/api/csrf', {
      credentials: 'same-origin', cache: 'no-store', redirect: 'error'
    })
    // 若登入後無法驗證權杖，停止自動導向，避免在兩站間反覆登入。
    if (response.headers.has('X-Session-Expired')) throw new Error('登入驗證失敗')
    if (response.status === 401) return login()
    if (!response.ok) throw new Error('無法建立工作階段')
    csrf = (await response.json()).value
    if (!csrf) throw new Error('缺少 CSRF 防護值')
  } else if (mode !== 'demo') throw new Error('未知的模式')

  async function api(path, demoName, body) {
    const headers = {}
    if (mode === 'demo') headers['X-Demo-User'] = demoName
    if (body) {
      headers['Content-Type'] = 'application/json'
      if (mode === 'keycloak') headers['X-CSRF-TOKEN'] = csrf
    }
    const response = await fetch('/api/' + path, {
      headers, method: body ? 'POST' : 'GET', body: body ? JSON.stringify(body) : undefined,
      credentials: mode === 'keycloak' ? 'same-origin' : 'omit', redirect: 'error', cache: 'no-store'
    })
    if (!response.ok) {
      // 重新登入後由使用者先查案件狀態，避免自動重送核決。
      if (response.status === 401 && mode === 'keycloak') login()
      const hints = { 400: '請檢查輸入資料。', 401: '請重新登入。',
        403: '權限不足或工作階段已變更，請重新載入確認。', 409: '編號重複或工作已變更，請重新整理。' }
      throw new Error(response.status + '　' + (hints[response.status] || '請確認服務狀態。'))
    }
    if (response.status !== 204) return response.json()
  }

  function logout() {
    // 交由瀏覽器進行頂層導向，讓使用者在 Keycloak 確認登出。
    const form = document.createElement('form')
    form.method = 'post'
    form.action = '/logout'
    const field = document.createElement('input')
    field.type = 'hidden'
    field.name = '_csrf'
    field.value = csrf
    form.append(field)
    document.body.append(form)
    form.submit()
  }
  createApp(App, { mode, api, logout }).mount('#app')
}
start().catch(() => {
  document.getElementById('app').textContent = '無法啟動工作台。請確認後端及登入服務，使用 http://127.0.0.1:8181/ 重新開啟。'
})

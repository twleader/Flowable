// 從後端環境模擬第 7 章文件平台。只供隨書的本機 Realm 使用。
import { readFileSync } from 'node:fs'
import { homedir } from 'node:os'
import assert from 'node:assert/strict'
const base = 'http://127.0.0.1:8181'
const { mode } = await (await fetch(base + '/mode')).json()
const headers = { 'Content-Type':'application/json' }
if (mode === 'keycloak') {
  const client = 'docs-service'
  const secret = process.env.DOCS_SECRET || readFileSync(
    homedir() + '/.config/nb-book-bff/docs.properties', 'utf8'
  ).trim().match(/^DOCS_SECRET=([a-f0-9]{64})$/)?.[1]
  assert.ok(secret, '缺少文件平台機密')
  const token = await fetch('http://localhost:8280/realms/nb/protocol/openid-connect/token', {
    method: 'POST', redirect:'error',
    headers: { Authorization:'Basic ' + Buffer.from(client+':'+secret).toString('base64') },
    body: new URLSearchParams({ grant_type: 'client_credentials' })
  })
  assert.equal(token.status,200,'文件平台無法取得權杖')
  headers.Authorization = 'Bearer ' + (await token.json()).access_token
} else if (mode === 'demo') {
  headers['X-Demo-User'] = 'docs-service'
} else throw new Error('未知的執行模式')

const event = 'DOC-' + Date.now()
async function call(path, data, status) {
  const reply = await fetch(base+'/api/'+path, {
    method:'POST', headers, body:JSON.stringify(data), redirect:'error'
  })
  assert.equal(reply.status,status)
  const state = status===202 ? (await reply.json()).state : ''
  if (status===202) assert.equal(state,'PENDING')
  console.log(mode, path, status, state)
}
await call('receipts',{event,ref:'REF-7'},202)
await call('receipts',{event,ref:'REF-7'},202)
await call('receipts',{event,ref:'REF-8'},409)
await call('cases',{no:'DENIED',amount:100,disclosureFlag:true},403)

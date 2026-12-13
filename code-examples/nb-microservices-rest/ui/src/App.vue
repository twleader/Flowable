<script setup>
import { ref, onMounted } from 'vue'
const { mode, api, logout } = defineProps({mode: String, api: Function, logout: Function})
const account = ref('amy'), me = ref(null), mine = ref([]), inbox = ref([])
const busy = ref(false), message = ref(''), failed = ref(false)
const no = ref('NB-800'), amount = ref(20000000), disclosureFlag = ref(true)
const auditId = ref(''), audit = ref(null)
const roles = { submit:'受理',ops:'內勤',med:'醫務',fin:'財務',uw:'核保',chief:'主管',audit:'稽核' }
const accounts = { amy:'北區受理與內勤',ben:'北區核保兼主管',cara:'北區主管',dan:'南區核保',
                   eve:'北區醫務',finn:'北區財務',gina:'北區核保',helen:'北區稽核' }
const labels = { APPROVED:'核准', REJECTED:'拒保', CLEAR:'無疑慮', CONCERN:'有疑慮',
  ESCALATE:'送主管覆核', NEED_DOCS:'要求補件', RECEIVED:'確認收訖', CONFIRMED_NO_POLICY:'確認未出單' }
const can = role => me.value?.actor.groups.includes(role)

async function run(action) {
  if (busy.value) return
  busy.value = true
  failed.value = false
  message.value = ''
  try { await action() }
  catch (e) { failed.value = true; message.value = e.message }
  finally { busy.value = false }
}
async function load() {
  me.value = null
  mine.value = []
  inbox.value = []
  audit.value = null
  me.value = await api('me',account.value)
  inbox.value = await api('tasks',account.value)
  if (can('submit')) mine.value = await api('cases',account.value)
}
async function submit() {
  const result = await api('cases',account.value,{ no:no.value,amount:amount.value,disclosureFlag:disclosureFlag.value })
  message.value = '已啟動流程　' + result.id
  await load()
}
async function finish(item, choice) {
  await api('cases/'+item.id+'/tasks/'+item.taskId+'/decisions',account.value,{choice})
  message.value = item.no + '　已送出「' + labels[choice] + '」'
  await load()
}
async function inspect() {
  audit.value = null
  audit.value = await api('cases/'+encodeURIComponent(auditId.value)+'/audit',account.value)
}
onMounted(() => run(load))
</script>

<template>
<header><div class="bar"><b>新契約工作台</b><span class="mark">Flowable 8　/　教學環境</span>
  <div class="spacer"></div><span>{{ mode === 'demo' ? '本機模擬' : 'Keycloak' }}</span>
  <select v-if="mode==='demo'" aria-label="切換模擬帳號" :disabled="busy" v-model="account" @change="run(load)">
    <option v-for="(desc,key) in accounts" :key="key" :value="key">{{key}}　{{desc}}</option>
  </select>
  <button v-else class="outline" @click="logout" :disabled="busy">登出</button>
</div></header>
<main>
  <div class="identity">
    <div v-if="me"><small>{{ me.branch==='/north' ? '北區' : '南區' }}　/　{{me.actor.groups.map(g=>roles[g]).join('、')}}</small>
      <h1 data-testid="user">{{me.name}}</h1></div>
    <button :disabled="busy" @click="run(load)">重新整理</button>
  </div>
  <p v-if="message" role="status" :class="{failed}">{{message}}</p>
  <section v-if="can('submit')">
    <h2>受理新契約</h2>
    <form @submit.prevent="run(submit)">
      <label>要保書編號<input required maxlength="40" pattern="[A-Z0-9\-]+" v-model.trim="no"></label>
      <label>保額（新臺幣元）<input type="number" required min="1" max="9007199254740991" v-model.number="amount"></label>
      <label><input type="checkbox" v-model="disclosureFlag"> 告知需人工檢視</label>
      <button :disabled="busy">啟動流程</button>
    </form>
    <h3>我的送件</h3>
    <div class="row" v-for="item in mine" :key="item.id" data-testid="case">
      <div><strong>{{item.no}}</strong>　{{item.route}}<small>{{item.id}}</small></div>
      <strong>{{item.policyNo || '尚無模擬保單號碼'}}</strong>
    </div>
    <small v-if="!mine.length">還沒有送件紀錄。</small>
  </section>
  <section v-if="me">
    <h2>可處理的待辦 <span>{{inbox.length}}</span></h2>
    <div class="row" v-for="item in inbox" :key="item.taskId" data-testid="work">
      <div><strong>{{item.title}}　{{item.no}}</strong><small>保額 {{item.amount.toLocaleString('zh-TW')}} 元</small>
        <small v-if="item.step==='review' && item.amount>=20000000">雙軌件核准後仍須另一位主管覆核。</small>
        <small v-else-if="item.step==='review' && item.amount>10000000">超過核決額度，擬核准請送主管覆核。</small>
      </div>
      <div class="actions"><button v-for="choice in item.choices" :key="choice" :disabled="busy"
        :class="{danger:choice==='REJECTED'}" @click="run(()=>finish(item,choice))">{{labels[choice]}}</button></div>
    </div>
    <small v-if="!inbox.length">目前沒有可處理的待辦。請確認登入帳號或重新整理。</small>
  </section>
  <section v-if="can('audit')">
    <h2>查核決策紀錄</h2><form @submit.prevent="run(inspect)">
      <label>流程實例 ID<input required v-model.trim="auditId"></label><button :disabled="busy">查詢</button>
    </form>
    <pre v-if="audit">{{JSON.stringify(audit,null,2)}}</pre>
  </section>
  <footer>僅供本機教學使用，請勿輸入真實保戶資料。本機資料會保留，請為每次演練換一個要保書編號。</footer>
</main>
</template>

"""從專案根目錄執行。只管理本次啟動的子程序。"""
from pathlib import Path
import os, sys, time, socket, subprocess as sp, secrets, tempfile, json
from urllib.request import Request, urlopen
from urllib.error import HTTPError

ROOT = Path(__file__).resolve().parent
os.chdir(ROOT)
PORT = dict(workflow=8181, application=8182, underwriting=8183, policy=8184)
processes = {}
token = secrets.token_hex(24)
mode = sys.argv[1] if len(sys.argv) == 2 else ''
if mode not in ('demo','keycloak','lesson','verify','browser-demo','browser-keycloak'):
    sys.exit('python3 lab.py demo | keycloak | lesson | verify | browser-demo | browser-keycloak')
verify = mode == 'verify'
if verify and not __debug__:
    sys.exit('請不要停用 Python assert')
profile = 'keycloak' if mode.endswith('keycloak') else 'demo'
folder = ROOT/'.lab'/mode
if verify or mode=="lesson":
    folder = Path(tempfile.mkdtemp(prefix='nb-test-'))
folder.mkdir(parents=True, exist_ok=True)
lab = 'nb' + secrets.token_hex(5)
if not (folder/'namespace').exists():
    (folder/'namespace').write_text(lab)
lab = (folder/'namespace').read_text().strip()
env = dict(os.environ, LAB_KEY=token, LAB_ID=lab)
broker = 29092 if verify else 19092
env['KAFKA_PORT'] = str(broker)
if verify:
    env['LAB_TIMEOUT']='6'
    env['LAB_FAULTS']='yes'

def compose(*args, **kw):
    return sp.run(['docker','compose','-f','kafka.yml','-p',lab if verify else 'nb-study',
                   *args], env=env, check=True, timeout=180, **kw)

def up(port):
    try:
        with socket.create_connection(('127.0.0.1',port), timeout=.4): return True
    except OSError: return False

def wait(check, description, timeout=65):
    end = time.monotonic()+timeout
    while time.monotonic()<end:
        for name, proc in processes.items():
            if proc.poll() is not None:
                raise RuntimeError(name+' 已停止，請查 '+str(folder/name/'app.log'))
        value=check()
        if value: return value
        time.sleep(.35)
    raise TimeoutError(description+'，查看 '+str(folder))

def start(name):
    path=folder/name
    path.mkdir(exist_ok=True)
    jar=ROOT/(name+'-service')/'build/libs/app.jar'
    if not jar.exists(): sys.exit('請先 ./gradlew bootJar')
    with (path/'app.log').open('a') as log:
        processes[name]=sp.Popen(['java','-Xmx384m','-jar',str(jar),
            '--spring.profiles.active='+profile],cwd=path,env=env,stdout=log,stderr=sp.STDOUT)

def stop(name, crash=False):
    proc=processes.pop(name)
    if crash: proc.kill()
    else: proc.terminate()
    try: proc.wait(20)
    except sp.TimeoutExpired:
        proc.kill()
        proc.wait()

def http(path, data=None, user='amy', service='workflow', status=200, headers=None):
    h={'X-Demo-User':user} if service=='workflow' else {'X-Lab-Key':token}
    h.update(headers or {})
    if data is not None: h['Content-Type']='application/json'
    req=Request('http://127.0.0.1:'+str(PORT[service])+path,
                json.dumps(data).encode() if data is not None else None,h)
    try: resp=urlopen(req,timeout=8)
    except HTTPError as e: resp=e
    with resp:
        body=resp.read()
        if resp.status!=status: raise AssertionError((path,resp.status,status,body[:300]))
        if body and status<400: return json.loads(body)

def ready(name):
    def ping():
        if not up(PORT[name]): return False
        try:
            if name=='workflow': return http('/mode')['mode']==profile
            return http('/inspect/READY',service=name)
        except (OSError,AssertionError): return False
    wait(ping, name+' 啟動')

def run():
    print('資料與紀錄', folder, '識別碼',lab,flush=True)
    for port in [*PORT.values(), *([broker] if verify else [])]:
        if up(port): sys.exit(f'本機連接埠 {port} 已有人使用，請先停止上一套範例')
    if not verify and not up(broker): sys.exit('請先 docker compose -f kafka.yml up -d broker')
    try:
        if verify:
            compose('up','-d','broker')
            wait(lambda: up(broker),'Kafka 啟動')
            time.sleep(4)
        if mode=='lesson':
            env['LAB_LESSON']='true'
            start('workflow')
            log=folder/'workflow/app.log'
            print(wait(lambda: next((line for line in log.read_text().splitlines()
                                     if line.startswith('LESSON_OK')),None),'第一筆訊息'))
            return
        for name in PORT: start(name)
        for name in PORT: ready(name)
        print('READY', profile, 'http://127.0.0.1:8181/',flush=True)
        if verify:
            import scenarios
            scenarios.run(sys.modules[__name__])
        elif mode.startswith('browser-'):
            sp.run(['npm','run','test:e2e'],cwd=ROOT/'ui',check=True,env=env)
        else:
            while True:
                time.sleep(2)
                if any(p.poll() is not None for p in processes.values()):
                    raise RuntimeError('服務異常，請查紀錄')
    except KeyboardInterrupt:
        print('停止本次練習')
    finally:
        for name in list(processes): stop(name)
        if verify: compose('down','-v') # 只移除這次測試隨機命名的 broker 和測試卷

if __name__=='__main__': run()

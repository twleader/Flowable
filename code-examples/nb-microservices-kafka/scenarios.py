"""端對端測試。由 lab.py verify 呼叫。"""
import json, time

def run(s):
    def begin(no):
        return s.http('/api/cases',dict(no=no,amount=3000000,disclosureFlag=False),status=201)['id']
    def audit(pid):
        rows=s.http('/api/cases/'+pid+'/audit',user='helen')['dispatch']
        return {r['OP_ID'].split(':')[1]:r['OUTCOME'] for r in rows}
    def mine(no):
        return next(r['policyNo'] for r in s.http('/api/cases') if r['no']==no)
    def inspect(no,service='policy'):
        return s.http('/inspect/'+no,service=service)
    def done(no):
        s.wait(lambda:mine(no)=='LAB-'+no,'等出單 '+no)
        assert inspect(no)['policies']==1
    def passed(n,what): print(f'PASS {n:02} {what}',flush=True)

    pid=begin('NORMAL')
    done('NORMAL')
    assert audit(pid)['ISSUE']=='LAB-NORMAL'
    passed(1,'出單完成，保單資料庫只有一張')
    # 只對 lab.py 建立的臨時 broker 執行故障測試。
    def logs(service):
        return (s.folder/service/'app.log').read_text()
    def post(topic, payload):
        s.compose('exec','-T','broker','/opt/kafka/bin/kafka-console-producer.sh',
                  '--bootstrap-server','127.0.0.1:29092','--topic',s.lab+'.'+topic,
                  '--reader-property','parse.key=true','--reader-property','key.separator=|',
                  input='NORMAL|'+payload+'\n',text=True)

    s.compose('stop','broker')
    pid=begin('BROKER')
    s.wait(lambda:'PUBLISH_PENDING BROKER:CHECK:1' in logs('workflow'),'確認發送失敗')
    assert audit(pid)=={'CHECK':'WAIT'}
    s.compose('start','broker')
    done('BROKER')
    passed(2,'Kafka 停機後，自動重送未發布命令')

    s.stop('policy')
    pid=begin('OFFLINE')
    s.wait(lambda: audit(pid).get('ISSUE')=='WAIT','等保單命令')
    assert mine('OFFLINE') is None
    s.start('policy')
    s.ready('policy')
    done('OFFLINE')
    passed(3,'保單服務離線，恢復後接續處理')

    result=json.loads(inspect('NORMAL')['results'][0])
    cmd=dict(result,id='NORMAL:ISSUE:1',result='REQUEST')
    post('policy',json.dumps(cmd))
    s.wait(lambda:'DUPLICATE NORMAL:ISSUE:1' in logs('policy'),'確認重複命令已收到')
    assert inspect('NORMAL')['policies']==1
    passed(4,'相同命令再投遞，保單數仍為一')

    pause=s.folder/'policy/pause-publisher'
    pause.touch()
    time.sleep(.8)
    pid=begin('CRASH')
    s.wait(lambda:inspect('CRASH')['policies']==1,'保單已提交')
    assert audit(pid)['ISSUE']=='WAIT'
    s.stop('policy',crash=True)
    pause.unlink()
    s.start('policy')
    s.ready('policy')
    done('CRASH')
    passed(5,'保單已提交、回覆尚未發布就終止 JVM，重啟後補送')

    pid=begin('ROLLBACK')
    done('ROLLBACK')
    assert 'ROLLBACK_PROBE' in logs('workflow')
    assert audit(pid)['ISSUE']=='LAB-ROLLBACK'
    passed(6,'喚醒後觸發唯一鍵錯誤，交易回滾後重試成功')

    post('workflow',json.dumps(result))
    s.wait(lambda:'DUPLICATE NORMAL:ISSUE:1:RESULT' in logs('workflow'),'結果去重')
    assert mine('NORMAL')=='LAB-NORMAL'
    passed(7,'重複成功事件未再次喚醒流程')

    s.stop('policy')
    pid=begin('TIMER')
    s.wait(lambda: audit(pid).get('QUERY')=='WAIT','非中斷計時器')
    assert audit(pid)['ISSUE']=='WAIT' and not mine('TIMER')
    s.start('policy')
    s.ready('policy')
    done('TIMER')
    s.wait(lambda:audit(pid)['QUERY']=='LAB-TIMER','獨立查詢結果')
    passed(8,'等候逾時另查狀態，正式回覆仍能推進流程')

    post('policy','not-json')
    post('policy',json.dumps(dict(cmd,amount=999)))
    dlt=s.compose('exec','-T','broker','/opt/kafka/bin/kafka-console-consumer.sh',
            '--bootstrap-server','127.0.0.1:29092','--topic',s.lab+'.dlt',
            '--from-beginning','--max-messages','2','--timeout-ms','18000',capture_output=True,text=True)
    assert 'not-json' in dlt.stdout and '"amount": 999' in dlt.stdout, dlt.stdout
    assert inspect('NORMAL')['policies']==1
    passed(9,'無效 JSON 和同 ID 不同內容均送到 DLT')
    no='REFUSE-TEST'
    pid=begin(no)
    task=s.wait(lambda:next((t for t in s.http('/api/tasks') if t['no']==no),None),'補償與人工查核')
    assert task['step']=='reconcile' and not mine(no)
    assert inspect(no)['policies']==0
    assert inspect(no,'application')['states']==['RELEASED']
    assert audit(pid)['RELEASE']=='RELEASED'
    s.http('/api/cases/'+pid+'/tasks/'+task['taskId']+'/decisions',
           {'choice':'CONFIRMED_NO_POLICY'},status=204)
    assert not any(t['no']==no for t in s.http('/api/tasks'))
    passed(10,'拒絕出單，釋回保留額度，內勤確認未出單')
    s.stop('policy')
    pid=begin('RESTART')
    s.wait(lambda: audit(pid).get('ISSUE')=='WAIT','等待中')
    s.stop('workflow')
    s.start('workflow')
    s.ready('workflow')
    assert audit(pid)['ISSUE']=='WAIT'
    s.start('policy')
    s.ready('policy')
    done('RESTART')
    passed(11,'流程服務重啟，原訂閱仍能接收保單回覆')
    s.http('/api/cases',dict(no='ILLEGAL',amount=20000000,disclosureFlag=True),user='ben',status=403)
    s.http('/api/cases/'+pid+'/audit',user='amy',status=403)
    assert all(r['no']!='ILLEGAL' for r in s.http('/api/cases'))
    assert 'ACCESS_DENIED actor=ben' in (s.folder/'workflow/app.log').read_text()
    passed(12,'越權送件與稽核要求都被拒絕')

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

    pid=begin('SLOW-2')
    s.wait(lambda: inspect('SLOW-2')['policies']==1,'遠端提交')
    time.sleep(2.2)
    assert not mine('SLOW-2') and not audit(pid)
    done('SLOW-2')
    passed(2,'首次回覆逾時，流程本地異動回滾，重試沿用原保單')

    c=dict(id='NORMAL:ISSUE:1',no='NORMAL',op='ISSUE',amount=3000000,
           route='STP',chief='PENDING',result='REQUEST')
    def retry(status):
        return s.http('/commands',c,service='policy',status=status,headers={'Idempotency-Key':c['id']})
    assert retry(200)['result']=='LAB-NORMAL'
    c['amount']+=1
    retry(409)
    assert inspect('NORMAL')['policies']==1
    passed(3,'同鍵同內容回原結果，改金額回 409')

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
    passed(4,'拒絕出單，釋回保留額度，內勤確認未出單')

    s.http('/api/cases',dict(no='ILLEGAL',amount=20000000,disclosureFlag=True),user='ben',status=403)
    s.http('/api/cases/'+pid+'/audit',user='amy',status=403)
    assert all(r['no']!='ILLEGAL' for r in s.http('/api/cases'))
    assert 'ACCESS_DENIED actor=ben' in (s.folder/'workflow/app.log').read_text()
    passed(5,'越權送件與稽核要求都被拒絕')

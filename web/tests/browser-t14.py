"""Offline checks for the Vue components in build-recruiting-panel.mjs. Requires Playwright Python and Chrome."""
import json
import math
import tempfile
from pathlib import Path
from playwright.sync_api import sync_playwright

panel = Path(__file__).resolve().parents[2] / '.runtime' / 'panel'
fixtures = """
const actions = ['OPENING_READ','OPENING_CREATE','OPENING_CLOSE','OPENING_REOPEN','OPENING_RESOLVE_DISPOSITION'];
const companies = [1,2].map(id => ({
  companyId:id, companyName:'演示公司'+id, departmentIds:[10], assignments:[
    {companyId:id,assignmentId:9,employeeId:8,roleCode:'R04',status:'ACTIVE',actions,fields:[]}
  ]
}));
const jobs = companies.map(c => ({
  openingId:c.companyId*100, title:'测试职位'+c.companyId, departmentId:10, companyId:c.companyId, version:5,
  ownerEmployeeId:8,ownerAssignmentId:9,intakeStatus:'ACCEPTING',allowedActions:actions,periodId:4,
  flowVersion:1,flowName:'初始流程',openedAt:'2025-01-01T02:03:00Z',
  effectiveCount:1, seatCount:1, frozenCount:0, idleCount:1, waitingResponseCount:0, pendingArrivalCount:0,
  pendingReleaseCount:0, arrivedCount:0, availableCount:1, seats:[], timeline:[]
}));
window.sample={operation:'openingList',actor:8,companies,jobs,permissions:['opening:query','opening:create','opening:close']};
"""
route = 'http://localhost/test-ats'
errors = []


def load(page, extra=''):
    page.goto(route)
    page.evaluate('()=>{' + fixtures + extra + '}')
    page.add_style_tag(path=panel / 'panel.css')
    page.add_script_tag(path=panel / 'panel.js')


def page_for(browser):
    page = browser.new_page()
    page.set_default_timeout(9000)
    page.on('pageerror', lambda err: errors.append(str(err)))
    return page


def measure(page):
    page.get_by_text('测试职位1', exact=True).wait_for()
    page.evaluate('document.fonts.ready.then(()=>true)')
    return page.evaluate("""()=>{
      const box = node=> node.getBoundingClientRect();
      const toolbar = box(document.querySelector('.ats-list-toolbar'));
      const table = box(document.querySelector('.ant-table-thead'));
      const bottom = Math.max(...[...document.querySelectorAll('.ats-list-toolbar > *')].map(el=>box(el).bottom));
      const button = [...document.querySelectorAll('button')].find(el=>el.innerText.trim()==='新建职位');
      const rect = box(button);
      return [innerWidth,devicePixelRatio,document.documentElement.scrollWidth-innerWidth,
        Math.round(table.top-Math.max(bottom,toolbar.bottom)),
        button.contains(document.elementFromPoint(rect.x+rect.width/2, rect.y+rect.height/2))];
    }""")


def dialog(page, zoom, width):
    page.set_viewport_size({'width':width,'height':900})
    load(page, """
      window.sample.operation='caseDecision';
      actions.push('APPLICATION_READ','APPLICATION_CASE_READ','APPLICATION_CASE_DECISION','APPLICATION_REGISTER');
      Object.assign(window.sample,{company:companies[0],target:jobs[0],side:'TARGET',
        permissions:['application:board','application:caseRead','application:caseDecision','application:register'],
        detail:{caseType:'TRANSFER',caseId:88,targetOpeningId:100,version:2,sourceVersion:3,targetOpeningVersion:4,
          status:'VERIFIED',createdAt:'2025-01-01T01:10:00Z',allowedDecisions:['ACCEPT_NEW','ACCEPT_EXISTING'],
          existing:[{applicationId:50,version:3,stage:'INTERVIEW',appliedDate:'2025-02-02'}]}});
    """)
    picker=page.get_by_label('办理方式',exact=True)
    picker.click()
    page.keyboard.press('Enter')
    name=page.get_by_label('候选人姓名',exact=True)
    name.fill('测'*81)
    assert len(name.input_value())==80
    name.fill('虚构姓名')
    page.get_by_label('简历正文').fill('临时正文')
    page.get_by_label('依据编号',exact=True).fill('D-1')
    confirm=page.get_by_role('button',name='确认办理')
    confirm.focus()
    page.keyboard.press('Enter')
    page.wait_for_function("document.activeElement.getAttribute('aria-label')==='电话'")
    page.wait_for_timeout(250)
    bounds=page.evaluate("""()=>{
      const modal=document.querySelector('.ant-modal-wrap');
      const err=document.activeElement.getBoundingClientRect();
      return [modal.scrollWidth-modal.clientWidth,err.top,err.bottom-innerHeight];
    }""")
    print('dialog',zoom,width,bounds,flush=True)
    if bounds[0]>1 or bounds[1]<-1 or bounds[2]>1:
        errors.append(('dialog',zoom,width,bounds))
    picker.click()
    page.keyboard.press('ArrowDown')
    page.keyboard.press('Enter')
    page.get_by_label('已有应聘',exact=True).click()
    page.keyboard.press('Enter')
    assert name.count()==0
    proof=page.get_by_label('依据编号',exact=True)
    page.wait_for_function("document.querySelector('input[aria-label=依据编号]').value===''")
    proof.fill('R'*121)
    assert len(proof.input_value())==120
    proof.fill('D-2')
    confirm.click()
    request=page.evaluate('window.submitted')
    assert request['targetApplicationId']==50 and 'material' not in request and request['evidenceRef']=='D-2'


def precision_check(page):
    load(page, """
      window.sample.operation='caseDecision';
      actions.push('APPLICATION_READ','APPLICATION_CASE_READ','APPLICATION_CASE_DECISION');
      Object.assign(window.sample,{company:companies[0],target:jobs[0],side:'TARGET',
        permissions:['application:board','application:caseRead','application:caseDecision'],
        detail:{caseType:'TRANSFER',caseId:88,targetOpeningId:100,version:2,sourceVersion:3,targetOpeningVersion:4,
          status:'PENDING',createdAt:'2025-01-01T01:10:00Z',allowedDecisions:['VERIFY']}});
    """)
    page.get_by_label('办理方式',exact=True).click()
    page.keyboard.press('Enter')
    page.get_by_text('仅本岗应聘',exact=True).click()
    date=page.get_by_label('意向日期')
    date.click()
    date.fill('2025-01-02')
    date.press('Enter')
    page.get_by_text('准确时间',exact=True).click()
    time=page.get_by_label('意向时刻')
    time.click()
    time.fill('14:00:00')
    time.press('Enter')
    page.get_by_text('仅日期',exact=True).click()
    assert time.count()==0
    page.get_by_label('依据编号',exact=True).fill('D-3')
    page.get_by_role('button',name='确认办理').click()
    request=page.evaluate('window.submitted')
    assert request['precision']=='DATE' and 'intentAt' not in request
    print('precision passed',flush=True)


def history_checks(page, zoom, width):
    page.set_viewport_size({'width':width,'height':900})
    load(page, """
      const at='2025-01-01T00:00:00Z', end='2025-02-02T03:04:05Z';
      actions.push('OPENING_UNFREEZE_SEAT'); window.sample.permissions.push('opening:unfreezeSeat');
      Object.assign(jobs[0],{periodNo:2, periods:[{periodNo:1,periodId:31,openedAt:at,closedAt:end,closedBy:83},
        {periodNo:2,periodId:51,openedAt:end}],periodId:51,
        seats:[{seatNo:1,seatId:19,groupCode:'IDLE',available:true,openedAt:at,
          freezes:[{freezeId:46,startedAt:at,endedAt:end,endedBy:84,freezeReason:'核实',unfreezeReason:'恢复'}]}]});
    """)
    page.get_by_text('测试职位1',exact=True).click()
    page.get_by_text('关岗人 #83',exact=False).wait_for()
    page.get_by_text('第 2 轮 · #51',exact=False).first.wait_for()
    page.get_by_text('冻结记录',exact=False).click()
    page.get_by_text('解冻人 #84',exact=False).wait_for()
    verify_width(page,'.ant-drawer-body',width,zoom)
    page.evaluate("window.sample.permissions=['opening:query']")
    page.get_by_text('解冻人 #84',exact=False).wait_for(state='detached')
    page.get_by_text('关岗人 #83',exact=False).wait_for(state='detached')
    load(page, """
      const at='2025-01-01T00:00:00Z', end='2025-02-02T03:04:05Z', record='2025-02-02T05:30:00Z';
      window.sample.operation='resumeDetail'; window.sample.permissions.push('application:resume');
      window.sample.detail={applicationId:7,openingId:100,name:'边界样本',stage:'WITHDRAWN',flowVersion:1,
        appliedDate:'2025-01-01',acceptedAt:at,createdAt:at,terminalAt:end,terminalRecordedAt:record,
        history:[{visitId:41,stage:'SCREENING',flowVersion:1,enteredAt:at,exitedAt:end,exitRecordedAt:record,
          exitAction:'WITHDRAW',durationSeconds:60,exitReason:'受限说明',
          pauses:[{pauseId:42,startedAt:at,endedAt:end,endedBy:87,endKind:'RESUME',endRecordedAt:record,reviewDate:'2025-01-02',
           reasonCode:'PRIVATE',reasonNote:'受限备注'}]}]};
    """)
    page.get_by_text('结束经办人 #87').wait_for()
    for text in ['暂停结束登记','退出登记']:
        assert '13:30:00' in page.get_by_text(text,exact=False).first.inner_text()
    page.get_by_text('终结登记时间（北京）').wait_for()
    assert page.get_by_text('受限说明',exact=False).count()==0 and page.get_by_text('受限备注',exact=False).count()==0
    verify_width(page,'.ant-drawer-body',width,zoom)
    load(page, """
      actions.push('APPLICATION_READ','APPLICATION_CASE_READ','APPLICATION_CASE_DECISION');
      Object.assign(window.sample,{operation:'caseDecision',company:companies[0],target:jobs[0],side:'TARGET',
        permissions:['application:board','application:caseRead','application:caseDecision'],
        detail:{caseType:'TRANSFER',caseId:88,targetOpeningId:100,version:3,sourceVersion:3,targetOpeningVersion:4,
          status:'ACCEPTED',createdAt:'2025-01-01T01:10:00Z',allowedDecisions:[],decidedBy:86,effectiveAt:'2025-02-01T01:10:00Z',
          events:[{decisionVersion:1,decision:'CREATE',occurredAt:'2025-01-01T00:00:00Z',recordedAt:'2025-01-01T00:01:00Z'},{decisionVersion:3,decision:'ACCEPT_NEW',occurredAt:'2025-02-01T00:30:00Z',recordedAt:'2025-02-01T01:10:00Z'}]}});
    """)
    page.get_by_text('决定人 #86').wait_for()
    assert '09:10:00' in page.get_by_text('决定生效',exact=False).inner_text()
    page.get_by_text('办理历史',exact=False).click()
    assert page.get_by_text('v1 · 提出事项',exact=False).count()==0
    detail=page.get_by_text('v3 · 独立受理',exact=False).inner_text()
    assert '08:30:00' in detail and '09:10:00' in detail
    verify_width(page,'.ant-modal-wrap',width,zoom)
    print('history',zoom,width,'passed',flush=True)


def verify_width(page,selector,width,zoom):
    overflow=page.locator(selector).first.evaluate('el=>el.scrollWidth-el.clientWidth')
    if overflow>1:
        errors.append(('horizontal overflow',selector,width,zoom,overflow))


def test(browser, zoom):
    browser.route('**/*', lambda r: r.fulfill(status=200,content_type='text/html',
        body='<html><body style="margin:0"><div id="app"></div></body></html>') if r.request.url == route else r.abort())
    page = page_for(browser)
    load(page)
    for width in [1280,768,375]:
        page.set_viewport_size({'width':width,'height':900})
        page.wait_for_timeout(300)
        result = measure(page)
        print('list',zoom,width,result,flush=True)
        if result[2] > 1 or result[3] < 0 or not result[4] or abs(result[1]-zoom) > .01:
            errors.append(str((zoom,width,result)))
    if zoom == 1:
        page.set_viewport_size({'width':1280,'height':900})
        second = page_for(browser)
        load(second,'window.sample.delay=1;')
        second.wait_for_function("typeof window.release==='function'")
        second.get_by_label('选择公司',exact=True).click()
        second.keyboard.press('ArrowDown')
        second.keyboard.press('Enter')
        second.get_by_text('测试职位2',exact=True).wait_for()
        second.evaluate('window.release()')
        second.wait_for_timeout(300)
        assert second.get_by_text('测试职位1',exact=True).count()==0
        assert page.get_by_text('测试职位1',exact=True).count()==1
        second.get_by_text('测试职位2',exact=True).click()
        second.get_by_text('关岗预览',exact=True).wait_for()
        second.evaluate('window.sample.permissions=[]')
        second.get_by_text('无权管理招聘职位').wait_for()
        second.get_by_text('关岗预览',exact=True).wait_for(state='detached')
        assert second.get_by_text('测试职位2',exact=True).count()==0
        second.close()
        print('two pages + delayed reply + revocation passed',flush=True)
    for width in [1280,768,375]:
        dialog(page, zoom, width)
        history_checks(page,zoom,width)
    precision_check(page)
    page.close()


with sync_playwright() as driver:
    for factor in (1,1.25):
        with tempfile.TemporaryDirectory() as directory:
            default = Path(directory)/'Default'
            default.mkdir()
            prefs = {'partition':{'default_zoom_level':{'x':math.log(factor,1.2)}}}
            (default/'Preferences').write_text(json.dumps(prefs), encoding='utf-8')
            browser = driver.chromium.launch_persistent_context(directory, channel='chrome', headless=True, timeout=120000)
            try:
                test(browser, factor)
            finally:
                browser.close()
assert not errors, errors

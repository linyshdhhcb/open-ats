// Opt-in browser fixture. Keep the real Vue dialog, staff picker and API request builder.
import { build } from 'vite';
import vue from '@vitejs/plugin-vue';
import { fileURLToPath } from 'node:url';
import { mkdirSync, writeFileSync } from 'node:fs';
const src = fileURLToPath(new URL('../src/', import.meta.url)).replaceAll('\\', '/');
const out = fileURLToPath(new URL(process.argv.includes('--talent') ? '../../.runtime/talent-panel/' : process.argv.includes('--data') ? '../../.runtime/data-panel/' : process.argv.includes('--privacy') ? '../../.runtime/privacy-panel/' : '../../.runtime/panel/', import.meta.url));
const modules = {
  'virtual:grant-test': `
    import { createApp, h, reactive, ref } from 'vue';
    import Ant from 'ant-design-vue';
    import { installUiLanguage } from '/@/i18n/ui';
    import { createI18n } from 'vue-i18n';
    import BrandDialog from '/@/views/system/config/components/brand-dialog.vue';
    import TransferPanel from '/@/views/recruiting/components/transfer-panel.vue';
    import FormFields from '/@/components/application/form-fields.vue';
    import TalentPool from '/@/views/candidate/components/talent-pool.vue';
    import PrivacyDrawer from '/@/views/workspace/components/privacy-drawer.vue';
    import Dispatch from '/@/views/offer/components/dispatch-actions.vue';
    import Joining from '/@/views/offer/components/joining-panel.vue';
    import Handoff from '/@/views/offer/components/handoff-panel.vue';
    import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue';
    import '/@/styles/application.less';
    import ResumeDetail from '/@/views/candidate/components/resume-detail.vue';
    import OpeningList from '/@/views/opening/opening-list.vue';
    import Dialog from '/@/views/recruiting/components/assignment-dialog.vue';
    import LifecycleDialog from '/@/views/opening/components/lifecycle-dialog.vue';
    import CapacityDialog from '/@/views/opening/components/capacity-dialog.vue';
    import OpeningDialog from '/@/views/opening/components/opening-dialog.vue';
    import Schedule from '/@/views/interview/components/schedule-dialog.vue';
    import { interviewAccess } from '/@/views/interview/interview-policy';
    import CaseDialog from '/@/views/application/components/case-dialog.vue';
    import StageAction from '/@/views/application/components/stage-action-dialog.vue';
    import AdvanceDialog from '/@/views/application/components/advance-dialog.vue';
    import { ownerBoard } from '/@/views/application/board-policy';
    import FlowBinding from '/@/views/opening/components/flow-binding.vue';
    import FlowMigration from '/@/views/opening/components/flow-migration.vue';
    import JdEditor from '/@/views/opening/components/jd-editor.vue';
    import { copyBody, revisionBody } from '/@/views/opening/jd-policy';
    import { openingApi } from '/@/api/opening/opening-api';
    if (['openingList','privacy','brand','transfer','fields'].includes(window.sample.operation)) window.sample = reactive(window.sample);
    if (window.sample.operation === 'privacy') window.sample.user = reactive({ employeeId: window.sample.actor, token: 'fixture',
      isCurrentSession: token => token === undefined || window.sample.user.token === token });
    const sample = window.sample;
    const body = ref(copyBody());
    const submitJD = () => openingApi.reviseJD(revisionBody(sample.target, body.value, undefined, 'panel-revision'));
    const app = createApp({render: () => sample.operation === 'joining'
      ? h('main', { style:'padding:16px;max-width:680px' }, [
          h(Joining,{plan:sample.row.joining,reasonText:sample.row.delayReason}), h(Handoff,{row:sample.row,company:1})
        ])
      : sample.operation === 'brand' ? h(BrandDialog, {companyId:1})
      : sample.operation === 'transfer' ? h(TransferPanel, {grant:sample.grant})
      : sample.operation === 'fields' ? h(FormFields, {definition:sample.definition, modelValue:sample.answers,
          language:sample.language, 'onUpdate:modelValue': answers => { sample.answers = answers; }})
      : sample.operation === 'talent' ? h(TalentPool, {company:sample.company.companyId, target:sample.target})
      : sample.operation === 'privacy' ? (sample.closed ? null : h(PrivacyDrawer, {companies:[sample.company],
          onClose: () => { sample.closed = true; }, onSaved: () => { sample.saved = true; }}))
      : sample.operation === 'dispatch' ? h(Dispatch,{row:sample.row,company:1})
      : sample.operation === 'openingList' ? h(OpeningList)
      : sample.operation === 'flowMigration' ? h(FlowMigration, { opening: sample.target, capture: () => () => true })
      : sample.operation === 'resumeDetail' ? h(ResumeDetail, {applicationId: sample.detail.applicationId,
          openingId:sample.detail.openingId,contact:!!sample.contact})
      : ['returnStage','eliminate','reactivate','withdraw','pause','resume'].includes(sample.operation)
      ? h(StageAction, {row: sample.card, action: sample.action || 'RETURN',
          access: ownerBoard(sample.company, sample.actor, sample.target, true, true, true, true, true, true, true, true)})
      : ['caseCreate','caseDecision'].includes(sample.operation)
      ? h(CaseDialog, {access:ownerBoard(sample.company,sample.actor,sample.target,true,false),
          card:sample.operation === 'caseCreate' ? sample.card : undefined, side: sample.side || 'SOURCE', caseType:sample.caseType, detail:sample.detail})
      : ['close','reopen','resolveDisposition','reassignDisposition'].includes(sample.operation)
      ? h(LifecycleDialog, { opening: sample.target, company: sample.company, action: sample.operation, disposition: sample.disposition, current: () => true })
      : ['freezeSeat','unfreezeSeat','ackFullNotice'].includes(sample.operation)
      ? h(CapacityDialog, { opening: sample.target, company: sample.company, action: sample.operation, seatId: sample.seatId, current: () => true })
      : sample.operation === 'schedule'
      ? h(Schedule, {companyId: sample.company.companyId, access: interviewAccess(sample.company, sample.actor)})
      : sample.operation === 'advance'
      ? h(AdvanceDialog, {row: sample.card, access: ownerBoard(sample.company, sample.actor, sample.target, true, true)})
      : sample.operation === 'bindFlow'
      ? h(FlowBinding, {opening: sample.target, current: () => true})
      : sample.operation === 'reviseJD'
      ? h('section', [h(JdEditor, { modelValue: body.value, 'onUpdate:modelValue': value => body.value = value }),
          h('button', { onClick: submitJD }, 'Submit JD')])
      : sample.target
      ? h(OpeningDialog, {company: sample.company, departments: sample.company.departmentIds,
          target: sample.target, command: sample.operation, canSubmit:()=>true})
      : h(Dialog, {mode:'grant', company:sample.company,
      receipt:null, canSubmit:()=>true})}).use(Ant).component('PlusOutlined', PlusOutlined).component('ReloadOutlined', ReloadOutlined);
    const locale = ref(sample.language || 'zh_CN');
    app.use(createI18n({ legacy:false, locale:locale.value, messages:{} }));
    installUiLanguage(app, locale);
    window.switchPanelLanguage = language => locale.value = language;
    app.mount('#app');
  `,
  '/@/directives/permission-directive': 'export const hasWebPermission = key => window.sample.permissions?.includes(key);',
  '/@/store/auth/user-store': 'export const useUserStore = () => window.sample.user || ({ employeeId: window.sample.actor, token: true, isCurrentSession: () => true });',
  '/@/api/http-client': `
    export async function getRequest(path, q) {
      if (window.sample.operation === 'resumeDetail' && path === '/application/detail/' + window.sample.detail.applicationId)
        return { data: window.sample.detail };
      if (window.sample.operation === 'openingList') {
        if (path === '/recruiting/context') return { data: { companies: window.sample.companies } };
        const opening = window.sample.jobs.find(row => path === '/opening/detail/' + row.openingId);
        if (opening) return { data: opening };
      }
      if (path !== '/recruiting/choices' || q.companyId !== window.sample.company.companyId)
        throw Error('Unexpected selection');
      return window.sample.roles[q.purpose];
    }
    export async function postDownload(path, data) { return window.dataHttp(path,data); }
    export async function postRequest(path, data) {
      if (['brand','transfer'].includes(window.sample.operation)) {
        const reply = await window.dataHttp(path,data);
        if (reply.code !== 0) throw {data:reply};
        return reply;
      }
      if (['privacy','talent'].includes(window.sample.operation)) {
        const reply = await window.privacyHttp(path,data);
        if (reply.code !== 0) throw {data: reply};
        return reply;
      }
      if (window.sample.operation === 'flowMigration') {
        const sample = window.sample;
        if (sample.target.openingId !== data.openingId) throw Error('Unexpected opening');
        if (path === '/application/migration/' + (sample.undo ? 'revertPreview' : 'preview')) {
          const rows = sample.rows.filter(row => !data.ids || data.ids.includes(row.applicationId));
          return {data:{rows, stageLabels:sample.stageLabels, allowed:!!data.ids && rows.every(row => !row.blocker), digest:'b'.repeat(64)}};
        }
        if (path !== '/application/migration/' + (sample.undo ? 'revert' : 'execute')) throw Error('Unexpected migration');
        window.submitted = data;
        return {data:[{batchId:'fixture'}]};
      }
      if (window.sample.operation === 'openingList' && path === '/opening/queryPage') {
        const list = window.sample.jobs.filter(row => row.companyId === data.companyId);
        if (window.sample.delay === data.companyId) await new Promise(resolve => { window.release = resolve; });
        return { data: { list, total: list.length } };
      }
      if (['caseCreate','caseDecision'].includes(window.sample.operation)) {
        if (path === '/application/caseTargets') return window.sample.choices;
        if (path === '/application/upload' && data.openingId === window.sample.target.openingId) {
          window.uploaded = data;
          return window.sample.upload;
        }
        if (path === '/application/correctionMetrics') {
          window.metricRequest = data;
          return window.sample.metrics;
        }
        if (path === '/application/correctionPreview') {
          window.previewRequest = data;
          return window.sample.preview;
        }
        const endpoint = data.previewDigest ? 'correct' : window.sample.operation;
        if (path !== '/application/' + endpoint || !data.evidenceRef) throw Error('Unexpected case command');
        window.submitted = data;
        return new Promise(() => {});
      }
      if (path === '/opening/closePreview' && window.sample.operation === 'close') {
        window.previewRequest = data;
        return window.sample.preview;
      }
      if (path === '/application/flow/queryPage' && data.openingId === window.sample.target.openingId)
        return window.sample.choices;
      if (path === '/opening/changePreview' && data.flowRevisionId === window.sample.flowRevisionId
          && data.expectedVersion === window.sample.target.version && data.openingId === window.sample.target.openingId)
        return window.sample.preview;
      if (window.sample.operation === 'schedule') {
        if (path === '/opening/queryPage') return window.sample.jobs;
        if (path === '/application/queryPage' && data.capability === 'SCHEDULE') return window.sample.cards;
        if (path !== '/interview/schedule') throw Error('Unexpected scheduling route');
        window.submitted = data;
        return new Promise(() => {});
      }
      if (['returnStage','eliminate','reactivate','withdraw','pause','resume'].includes(window.sample.operation)) {
        if (path === '/application/actionPreview' && data.action === (window.sample.action || 'RETURN') && data.visitId === (window.sample.card.visitId || window.sample.card.terminalVisitId))
          return window.sample.preview;
        if (path !== '/application/' + window.sample.operation) throw Error('Unexpected application route');
        if (['reactivate','withdraw'].includes(window.sample.operation) &&
            (!data.evidenceRef?.trim() || !Number.isFinite(Date.parse(data.verifiedAt)))) throw Error('Missing verified evidence');
        window.submitted = data;
        return new Promise(() => {});
      }
      const expected = window.sample.operation === 'advance' ? '/application/advance' : window.sample.target ? '/opening/' + window.sample.operation : '/recruiting/grant';
      if (path !== expected) throw Error('Unexpected command');
      window.submitted = data;
      return new Promise(() => {});
    }
  `,
};
const result = await build({
  configFile: false, envFile: false, define: { 'process.env.NODE_ENV': JSON.stringify('production') }, logLevel: 'error',
  plugins: [{
    name: 'panel-test', enforce: 'pre',
    resolveId(id) {
      if (id.endsWith('virtual:grant-test')) id = 'virtual:grant-test';
      if (Object.hasOwn(modules, id)) return '\0' + id;
      if (id.startsWith('/@/')) return this.resolve(src + id.slice(3), undefined, { skipSelf: true });
    },
    load(id) { if (id.startsWith('\0')) return modules[id.slice(1)]; },
  }, vue()],
  build: { write: false, minify: false, lib: { entry: 'virtual:grant-test', formats: ['iife'], name: 'Panel' } },
});
const { output } = Array.isArray(result) ? result[0] : result;
mkdirSync(out, { recursive: true });
writeFileSync(out + 'panel.js', output.find(item => item.type === 'chunk').code);
writeFileSync(out + 'panel.css', output.filter(item => item.fileName.endsWith('.css')).map(item => item.source).join('\n'));

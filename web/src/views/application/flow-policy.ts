import type { Flow, FlowDefinition, FlowEdge } from '/@/types/application/flow-types';

export type FlowOperation = 'view' | 'new' | 'copy' | 'edit' | 'publish' | 'retire';
export const operationLabels = {
  view: '查看', new: '新建流程', copy: '复制修订', edit: '编辑草稿', publish: '发布', retire: '停用',
};
export const flowStatuses = { DRAFT: '草稿', PUBLISHED: '已发布', RETIRED: '已停用' };
export const systemNodes = ['WAIT_RESPONSE', 'PENDING_ARRIVAL', 'REJECTED', 'ARRIVED'];
export const flowWarning = '新受理的投递按职位当前绑定的已发布版本办理。原有应聘继续沿用受理时的版本。';

export function selectable(flow: Flow, companyId: number) {
  return flow.companyId === companyId && flow.status === 'PUBLISHED' && flow.flowRevisionId > 0 && flow.flowVersion > 0;
}

export function permittedFlow(flow: Flow, companyId: number, operation: FlowOperation, actions: string[], has: (code: string) => boolean) {
  if (companyId !== flow.companyId || !actions.includes('FLOW_READ') || !has('application:flowRead')) return false;
  switch (operation) {
    case 'view': return true;
    case 'publish': return flow.status === 'DRAFT' && actions.includes('FLOW_PUBLISH') && has('application:flowPublish');
    case 'retire': return flow.status === 'PUBLISHED' && flow.flowVersion !== 1 && actions.includes('FLOW_RETIRE') && has('application:flowRetire');
    default: return (operation === 'copy' || (operation === 'new' && flow.flowVersion === 1) ||
      (operation === 'edit' && flow.status === 'DRAFT')) && actions.includes('FLOW_EDIT') && has('application:flowEdit');
  }
}

export function nextCode(prefix: string, codes: string[]) {
  let index = 1;
  while (codes.includes(prefix + index)) index++;
  return prefix + index;
}

export function edgeFor(action: 'ADVANCE' | 'RETURN' | 'ISSUE', from = '', to = ''): FlowEdge {
  const permissions = { ADVANCE: 'APPLICATION_ADVANCE', RETURN: 'APPLICATION_RETURN_STAGE', ISSUE: 'OFFER_ISSUE' };
  return {
    from, to: action === 'ISSUE' ? 'WAIT_RESPONSE' : to, action, permission: permissions[action],
    conditions: [], roles: ['R04'], reasonRequired: action === 'RETURN', reasonCodes: [],
  };
}

function reachable(start: string[], edges: FlowEdge[], reverse = false) {
  const reached = new Set(start);
  for (const key of reached) {
    for (const edge of edges) {
      if ((reverse ? edge.to : edge.from) === key) reached.add(reverse ? edge.from : edge.to);
    }
  }
  return reached;
}

export function validateFlow(definition: FlowDefinition, publish: boolean) {
  const { nodes, edges, reasons } = definition;
  if (definition.schemaVersion !== 1) return '不支持此定义格式';
  if (nodes.length > 64 || edges.length > 256 || reasons.length > 64) return '最多 64 个节点、256 条连线和 64 个原因';
  const keys = new Set<string>();
  const orders = new Set<number>();
  for (const [i, node] of nodes.entries()) {
    const label = '节点 ' + (i + 1) + ' ' + node.key;
    if (!node.label.trim()) return label + ' 缺少名称';
    if (['CORRECTED', 'WITHDRAWN', 'ELIMINATED'].includes(node.key)) return label + ' 为系统结案状态，请更换节点键';
    if (keys.has(node.key) || orders.has(node.order)) return label + ' 键或顺序重复';
    keys.add(node.key);
    orders.add(node.order);
    if (node.capabilities.includes('ISSUE') !== node.capabilities.includes('DRAFT')) return label + ' 拟稿和发放必须同时选择';
    if (publish && node.capabilities.includes('ISSUE') &&
      !edges.some(edge => edge.from === node.key && edge.action === 'ISSUE' && edge.to === 'WAIT_RESPONSE'))
      return label + ' 缺少发放至待答复的连线';
  }
  for (const [i, reason] of reasons.entries()) if (!reason.label.trim()) return '原因 ' + (i + 1) + ' 缺少名称';
  const routes = new Set<string>();
  for (const [i, edge] of edges.entries()) {
    const key = [edge.from, edge.action, edge.to].join('/');
    const label = '连线 ' + (i + 1) + ' ' + key;
    if (routes.has(key)) return label + ' 重复';
    routes.add(key);
    if (!keys.has(edge.from) || !keys.has(edge.to) || edge.from === edge.to) return label + ' 请设置不同的有效节点';
    if ((edge.reasonRequired || edge.action === 'RETURN') && !edge.reasonCodes.length) return label + ' 请选择原因';
    if (edge.reasonCodes.some(code => !reasons.some(row => row.code === code))) return label + ' 引用了无效原因';
  }
  if (!publish) return;
  const starts = nodes.filter(node => node.start);
  if (starts.length !== 1) return '请选择唯一的起点';
  const paths = edges.filter(edge => edge.action !== 'RETURN');
  for (const [i, edge] of edges.entries()) {
    const source = nodes.find(node => node.key === edge.from)!;
    const label = '连线 ' + (i + 1) + ' ' + edge.from;
    if (edge.action === 'RETURN') {
      if (!reachable([edge.to], paths).has(edge.from)) return label + ' 只能退回前序节点';
    } else if (reachable([edge.to], paths).has(edge.from)) return label + ' 形成循环，请使用退回动作';
    if (edge.action === 'ADVANCE' && !source.capabilities.includes('ADVANCE')) return label + ' 缺少推进能力';
    if (edge.action === 'ISSUE' && !source.capabilities.includes('ISSUE')) return label + ' 缺少发放能力';
    if (edge.conditions.includes('INTERVIEW_COMPLETED') && !source.capabilities.includes('INTERVIEW')) return label + ' 缺少约面能力';
  }
  const forward = reachable([starts[0].key], paths);
  const backward = reachable(nodes.filter(node => node.terminal).map(node => node.key), paths, true);
  for (const node of nodes) {
    if (!forward.has(node.key)) return '无法从起点到达 ' + node.key;
    if (!backward.has(node.key)) return node.key + ' 无法抵达终态';
  }
  if (!edges.some(edge => edge.action === 'ISSUE' && edge.to === 'WAIT_RESPONSE')) return '缺少发放至待答复的连线';
}

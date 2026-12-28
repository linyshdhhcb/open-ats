import type { ObjectDirective } from 'vue';

// Announce a newly reported error and bring it into the keyboard user's viewport.
function focusError(node: HTMLElement) {
  if (!node.isConnected || !node.closest('.ant-modal, .ant-drawer')) return;
  node.setAttribute('role', 'alert');
  node.tabIndex = -1;
  const dialog = node.closest('.ant-modal, .ant-drawer');
  const field = dialog?.querySelector<HTMLElement>('input[aria-invalid="true"]:enabled, textarea[aria-invalid="true"]:enabled');
  const target = field ?? node;
  target.focus({ preventScroll: true });
  target.scrollIntoView({ block: 'nearest' });
}

export const vFocusError: ObjectDirective<HTMLElement, string> = {
  mounted: focusError,
  updated(node, binding) {
    if (binding.value && binding.value !== binding.oldValue) focusError(node);
  },
};

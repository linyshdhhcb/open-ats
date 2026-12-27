import { computed, onScopeDispose, ref, watch } from 'vue';
import { message } from 'ant-design-vue';
import { fileApi } from '/@/api/file/file-api';
import { useUserStore } from '/@/store/auth/user-store';
import localKey from '/@/constants/storage-key-constants';
import type { UploadedFile } from '/@/types/file/file-types';

type PreviewFile = Pick<UploadedFile, 'fileType' | 'fileKey'>;
type ImageSource = { avatar: true } | { fileKey: string };
const isImage = (file: PreviewFile) => /^(jpg|jpeg|png|gif)$/i.test(file.fileType);

// Every URL belongs to one view and one session. Ignore responses that outlive either.
function usePrivateImages(sources: () => ImageSource[], notify = false) {
  const user = useUserStore();
  const urls = ref<string[]>([]);
  let active: AbortController | undefined;

  function clear() {
    active?.abort();
    urls.value.forEach((url) => URL.revokeObjectURL(url));
    urls.value = [];
  }

  function onStorage(event: StorageEvent) {
    if (event.key === localKey.USER_TOKEN || event.key === null) clear();
  }
  window.addEventListener('storage', onStorage);
  onScopeDispose(() => {
    window.removeEventListener('storage', onStorage);
    clear();
  });
  watch(() => user.employeeId, clear, { flush: 'sync' });
  watch(
    sources,
    (items) => {
      clear();
      if (!user.employeeId || !items.length) return;
      active = new AbortController();
      const { signal } = active;
      items.forEach(async (item, index) => {
        try {
          const blob = await ('avatar' in item ? fileApi.avatar(signal) : fileApi.preview(item.fileKey, signal));
          if (!signal.aborted) urls.value[index] = URL.createObjectURL(blob);
        } catch {
          if (!signal.aborted && notify) message.error('无法预览图片');
        }
      });
    },
    { immediate: true }
  );
  return urls;
}

export function useAvatar() {
  const user = useUserStore();
  // The endpoint stays constant when the image changes.
  const version = computed(() => user.employeeId && user.avatar ? user.avatarVersion : undefined);
  const urls = usePrivateImages(() => version.value === undefined ? [] : [{ avatar: true }]);
  return computed(() => urls.value[0]);
}

export function useFilePreview() {
  const selected = ref<PreviewFile>();
  const urls = usePrivateImages(() => selected.value ? [selected.value] : [], true);
  function closePreview() {
    selected.value = undefined;
  }
  function showPreview(file: PreviewFile) {
    if (isImage(file)) {
      selected.value = { fileKey: file.fileKey, fileType: file.fileType };
    } else {
      closePreview();
      fileApi.download(file.fileKey);
    }
  }
  return { previewUrl: computed(() => urls.value[0]), showPreview, closePreview };
}

export function useFileThumbnails(files: () => PreviewFile[]) {
  const images = computed(() => files().filter(isImage).map(({ fileKey }) => ({ fileKey })));
  const urls = usePrivateImages(() => images.value);
  return computed(() => new Map(images.value.map((file, index) => [file.fileKey, urls.value[index]])));
}

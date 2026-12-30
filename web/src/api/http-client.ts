import { ui } from '/@/i18n/ui';
/*
 *  ajax请求
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { message, Modal } from 'ant-design-vue';
import type { ApiResponse } from '/@/types/api-types';
import axios, { type AxiosRequestConfig, type AxiosResponse } from 'axios';
import { localRead } from '/@/utils/local-storage-utils';
import { useUserStore } from '/@/store/auth/user-store';
import { store } from '/@/store/index';
import { decryptData, encryptData } from '/@/utils/encryption-utils';
import { DATA_TYPE_ENUM } from '/@/constants/common-constants';
import LocalStorageKeyConst from '/@/constants/storage-key-constants';

// token的消息头
const TOKEN_HEADER = 'Authorization';

// 创建axios对象
const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || (import.meta.env.DEV ? 'http://127.0.0.1:1024' : '/api'),
});

// ================================= 请求拦截器 =================================

function currentAuthorization() {
  const token = localRead(LocalStorageKeyConst.USER_TOKEN);
  return token ? 'Bearer ' + token : undefined;
}

httpClient.interceptors.request.use(
  (config) => {
    const user = useUserStore(store);
    if (!user.isCurrentSession()) {
      throw new axios.CanceledError('登录已切换');
    }
    if (user.token) {
      config.headers[TOKEN_HEADER] = 'Bearer ' + user.token;
    } else {
      delete config.headers[TOKEN_HEADER];
    }
    return config;
  },
  (error) => {
    // 对请求错误做些什么
    return Promise.reject(error);
  }
);

// ================================= 响应拦截器 =================================

type ErrorBody = Partial<Pick<ApiResponse<unknown>, 'code' | 'msg'>>;
const blobErrors = new WeakMap<Blob, ErrorBody>();

function attachmentName(response: AxiosResponse) {
  const disposition = response.headers['content-disposition'] ?? response.headers['Content-Disposition'];
  if (typeof disposition !== 'string' || !/^attachment\s*;/i.test(disposition)) return;
  const encoded = /;\s*filename="?([^";]+)"?/i.exec(disposition)?.[1];
  if (encoded) return decodeURIComponent(encoded);
}

async function readBlobError(blob: Blob): Promise<ErrorBody> {
  try {
    const body: unknown = JSON.parse(await blob.text());
    if (body && typeof body === 'object') {
      return {
        code: 'code' in body && typeof body.code === 'number' ? body.code : undefined,
        msg: 'msg' in body && typeof body.msg === 'string' ? body.msg : undefined,
      };
    }
  } catch {
    // 保留原始 Blob，由下载或预览调用方提供失败提示。
  }
  return {};
}

function isSessionError(code: number | undefined) {
  return code === 30007 || code === 30008 || code === 30012;
}

function handleSessionError({ code, msg }: ErrorBody, authorization: unknown) {
  // 响应返回和确认退出之间，用户可能已经在当前或另一标签页重新登录。
  if (authorization !== currentAuthorization()) return;
  const logout = () => {
    if (authorization !== currentAuthorization()) return;
    const user = useUserStore(store);
    if (user.logout(user.token)) location.href = '/';
  };
  if (code === 30012) {
    Modal.error({ title: ui('重要提醒'), content: ui(msg), onOk: logout });
    setTimeout(logout, 3000);
  } else {
    message.destroy();
    message.error(ui('您没有登录，请重新登录'));
    setTimeout(logout, 300);
  }
}

// 添加响应拦截器
httpClient.interceptors.response.use(
  async (response) => {
    const authorization = response.config.headers.get(TOKEN_HEADER);
    const stale = () => authorization !== currentAuthorization();
    // 根据content-type ，判断是否为 json 数据
    const contentType = response.headers['content-type'] ?? response.headers['Content-Type'];
    // 文件服务也支持 JSON 附件。只有带匹配附件名的文件流才能按文件处理。
    const jsonAttachment = response.data instanceof Blob && attachmentName(response)?.toLowerCase().endsWith('.json');
    if (typeof contentType !== 'string' || !contentType.includes('application/json') || jsonAttachment) {
      if (stale()) throw new axios.CanceledError('登录已切换');
      return Promise.resolve(response);
    }

    // 下载和预览收到的业务错误也是 JSON，调用方仍按原来的 Blob 处理。
    const body: ErrorBody = response.data instanceof Blob ? await readBlobError(response.data) : response.data;
    if (response.data instanceof Blob) blobErrors.set(response.data, body);
    if (isSessionError(body.code)) {
      handleSessionError(body, authorization);
      return Promise.reject(response.data instanceof Blob ? response.data : response);
    }
    if (stale()) throw new axios.CanceledError('登录已切换');
    if (response.data instanceof Blob) return Promise.reject(response.data);

    // 如果是加密数据
    if (response.data.dataType === DATA_TYPE_ENUM.ENCRYPT.value) {
      response.data.encryptData = response.data.data;
      let decryptStr = decryptData(response.data.data);
      if (decryptStr) {
        response.data.data = JSON.parse(decryptStr);
      }
    }

    const res = response.data;
    if (res.code && res.code !== 1) {
      // 等保安全的登录提醒
      if (res.code === 30010 || res.code === 30011) {
        Modal.error({
          title: ui('重要提醒'),
          content: ui(res.msg),
        });
        return Promise.reject(response);
      }

      message.destroy();
      message.error(ui(res.msg));
      return Promise.reject(response);
    } else {
      return Promise.resolve(res);
    }
  },
  (error) => {
    // 对响应错误做点什么
    if (error.message.indexOf('timeout') !== -1) {
      message.destroy();
      message.error(ui('网络超时'));
    } else if (error.message === 'Network Error') {
      message.destroy();
      message.error(ui('网络连接错误'));
    } else if (error.message.indexOf('Request') !== -1) {
      message.destroy();
      message.error(ui('网络发生错误'));
    }
    return Promise.reject(error);
  }
);

// ================================= 对外提供请求方法：通用请求，get， post, 下载download等 =================================

/**
 * get请求
 */
export const getRequest = <T = string>(url: string, params?: unknown) => {
  return request<T>({ url, method: 'get', params });
};

/**
 * 通用请求封装
 * @param config
 */
const request = <T>(config: AxiosRequestConfig) => {
  // JSON 响应经拦截器解包，下载保留响应头。
  return httpClient.request<T, ApiResponse<T>>(config);
};

/**
 * post请求
 */
export const postRequest = <T = string>(url: string, data?: unknown) => {
  return request<T>({
    data,
    url,
    method: 'post',
  });
};

// ================================= 加密 =================================

/**
 * 加密请求参数的post请求
 */
export const postEncryptRequest = <T = string>(url: string, data: unknown) => {
  return request<T>({
    data: { encryptData: encryptData(data) },
    url,
    method: 'post',
  });
};

// ================================= 下载 =================================

export async function getImageBlob(url: '/support/file/avatar' | '/support/file/downLoad', signal: AbortSignal, params?: { fileKey: string }) {
  const { data } = await httpClient.get<Blob>(url, { params, signal, responseType: 'blob' });
  if (!(data instanceof Blob) || !data.size || !/^image\/(jpeg|png|gif|bmp)(;|$)/i.test(data.type)) {
    throw new Error('图片格式无效');
  }
  return data;
}

/**
 * 文件下载
 */
export async function getDownload(url: string, params?: unknown) {
  return downloadBlob(() => httpClient.get<Blob>(url, { params, responseType: 'blob' }));
}

export async function postDownload(url: string, data: unknown) {
  return downloadBlob(() => httpClient.post<Blob>(url, data, { responseType: 'blob' }));
}

async function downloadBlob(request: () => Promise<AxiosResponse<Blob>>) {
  try {
    const response = await request();
    handleDownloadData(response);
  } catch (error) {
    if (axios.isCancel(error)) return;
    const body = error instanceof Blob ? blobErrors.get(error) : undefined;
    if (isSessionError(body?.code)) return;
    message.destroy();
    message.error(ui(body?.msg ?? (error instanceof Blob ? '下载失败' : '网络发生错误')));
  }
}

function handleDownloadData(response: AxiosResponse<Blob>) {
  const filename = attachmentName(response) ?? 'download';
  const link = document.createElement('a');
  link.style.display = 'none';
  link.setAttribute('download', filename);
  const url = window.URL.createObjectURL(response.data);
  try {
    link.href = url;
    document.body.appendChild(link);
    try {
      link.click();
    } finally {
      document.body.removeChild(link);
    }
  } finally {
    window.URL.revokeObjectURL(url);
  }
}

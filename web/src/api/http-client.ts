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
import { decryptData, encryptData } from '/@/utils/encryption-utils';
import { DATA_TYPE_ENUM } from '/@/constants/common-constants';
import _ from 'lodash';
import LocalStorageKeyConst from '/@/constants/storage-key-constants';

// token的消息头
const TOKEN_HEADER = 'Authorization';

// 创建axios对象
const httpClient = axios.create({
  baseURL: import.meta.env.VITE_APP_API_URL || (import.meta.env.DEV ? 'http://127.0.0.1:1024' : '/api'),
});

// 退出系统
function logout() {
  useUserStore().logout();
  location.href = '/';
}

// ================================= 请求拦截器 =================================

httpClient.interceptors.request.use(
  (config) => {
    // 在发送请求之前消息头加入token token
    const token = localRead(LocalStorageKeyConst.USER_TOKEN);
    if (token) {
      config.headers[TOKEN_HEADER] = 'Bearer ' + token;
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

// 添加响应拦截器
httpClient.interceptors.response.use(
  (response) => {
    // 根据content-type ，判断是否为 json 数据
    const contentType = response.headers['content-type'] ?? response.headers['Content-Type'];
    if (typeof contentType !== 'string' || !contentType.includes('application/json')) {
      return Promise.resolve(response);
    }

    // 如果是json数据
    if (response.data && response.data instanceof Blob) {
      return Promise.reject(response.data);
    }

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
      // `token` 过期或者账号已在别处登录
      if (res.code === 30007 || res.code === 30008) {
        message.destroy();
        message.error('您没有登录，请重新登录');
        setTimeout(logout, 300);
        return Promise.reject(response);
      }

      // 等保安全的登录提醒
      if (res.code === 30010 || res.code === 30011) {
        Modal.error({
          title: '重要提醒',
          content: res.msg,
        });
        return Promise.reject(response);
      }

      // 长时间未操作系统，需要重新登录
      if (res.code === 30012) {
        Modal.error({
          title: '重要提醒',
          content: res.msg,
          onOk: logout,
        });
        setTimeout(logout, 3000);
        return Promise.reject(response);
      }
      message.destroy();
      message.error(res.msg);
      return Promise.reject(response);
    } else {
      return Promise.resolve(res);
    }
  },
  (error) => {
    // 对响应错误做点什么
    if (error.message.indexOf('timeout') !== -1) {
      message.destroy();
      message.error('网络超时');
    } else if (error.message === 'Network Error') {
      message.destroy();
      message.error('网络连接错误');
    } else if (error.message.indexOf('Request') !== -1) {
      message.destroy();
      message.error('网络发生错误');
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

/**
 * 文件下载
 */
export const getDownload = function (url: string, params?: unknown) {
  httpClient
    .request<Blob>({
      method: 'get',
      url,
      params,
      responseType: 'blob',
    })
    .then((data) => {
      handleDownloadData(data);
    })
    .catch((error) => {
      handleDownloadError(error);
    });
};

function handleDownloadError(error: unknown) {
  if (error instanceof Blob) {
    const fileReader = new FileReader();
    fileReader.readAsText(error);
    fileReader.onload = () => {
      const msg = fileReader.result;
      if (typeof msg !== 'string') return;
      message.destroy();
      try {
        const body: unknown = JSON.parse(msg);
        if (body && typeof body === 'object' && 'msg' in body && typeof body.msg === 'string') {
          message.error(body.msg);
          return;
        }
      } catch {
        // 非 JSON 的下载错误使用统一提示。
      }
      message.error('下载失败');
    };
  } else {
    message.destroy();
    message.error('网络发生错误');
  }
}

function handleDownloadData(response: AxiosResponse<Blob>) {
  if (!response) {
    return;
  }

  // 获取返回类型
  let contentType = _.isUndefined(response.headers['content-type']) ? response.headers['Content-Type'] : response.headers['content-type'];

  // 构建下载数据
  let url = window.URL.createObjectURL(new Blob([response.data], { type: contentType }));
  let link = document.createElement('a');
  link.style.display = 'none';
  link.href = url;

  // 从消息头获取文件名
  let str = _.isUndefined(response.headers['content-disposition'])
    ? response.headers['Content-Disposition'].split(';')[1]
    : response.headers['content-disposition'].split(';')[1];

  let filename = _.isUndefined(str.split('fileName=')[1]) ? str.split('filename=')[1] : str.split('fileName=')[1];
  link.setAttribute('download', decodeURIComponent(filename));

  // 触发点击下载
  document.body.appendChild(link);
  link.click();

  // 下载完释放
  document.body.removeChild(link); // 下载完成移除元素
  window.URL.revokeObjectURL(url); // 释放掉blob对象
}

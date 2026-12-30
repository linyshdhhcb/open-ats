/*
 * 文件上传
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import type { PageQuery, Page } from '/@/types/api-types';
import type { UploadedFile, StoredFile } from '/@/types/file/file-types';
import { postRequest, getImageBlob, getDownload } from '/@/api/http-client';

const downloadPath = '/support/file/downLoad';

export const fileApi = {
  // 文件上传
  upload: (param: FormData, folder: number) => {
    return postRequest<UploadedFile>(`/support/file/upload?folder=${folder}`, param);
  },

  /**
   * 分页查询
   */
  getPage: (
    param: PageQuery & {
      folderType?: number;
      fileName?: string;
      fileKey?: string;
      fileType?: string;
      creatorName?: string;
      createTimeBegin?: string;
      createTimeEnd?: string;
    }
  ) => {
    return postRequest<Page<StoredFile>>('/support/file/queryPage', param);
  },
  avatar: (signal: AbortSignal) => getImageBlob('/support/file/avatar', signal),
  preview: (fileKey: string, signal: AbortSignal) => getImageBlob(downloadPath, signal, { fileKey }),

  /**
   * 下载文件流（根据fileKey）
   */
  download: (fileKey: string) => {
    return getDownload(downloadPath, { fileKey });
  },
};

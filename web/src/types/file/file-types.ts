export interface UploadedFile {
  fileId: number;
  fileName: string;
  fileKey: string;
  fileUrl: string;
  fileSize: number;
  fileType: string;
}

export interface StoredFile extends UploadedFile {
  folderType: number;
  creatorId: number;
  creatorName: string;
  createTime: string;
}

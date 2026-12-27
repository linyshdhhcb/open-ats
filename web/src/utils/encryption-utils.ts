import { bytesToHex, hexToBytes, sm4Decrypt, sm4Encrypt } from 'sm-cipher';

function object2string(data: unknown) {
  if (typeof data === 'object') {
    return JSON.stringify(data);
  }

  let str = JSON.stringify(data);
  if (str.startsWith("'") || str.startsWith('"')) {
    str = str.substring(1);
  }
  if (str.endsWith("'") || str.endsWith('"')) {
    str = str.substring(0, str.length - 1);
  }
  return str;
}

const SM4_KEY = '1024lab__1024lab';
const encoder = new TextEncoder();
const decoder = new TextDecoder('utf-8', { fatal: true, ignoreBOM: true });
const keyBytes = encoder.encode(SM4_KEY);
const options = { mode: 'ecb', padding: 'pkcs#7' } as const;

export function encryptData(data: unknown) {
  if (!data) return null;
  const plaintext = encoder.encode(object2string(data));
  const ciphertext = sm4Encrypt(plaintext, keyBytes, options);
  // Java 接口约定先将密文字节转为小写十六进制文本，再做 Base64 编码。
  return btoa(bytesToHex(ciphertext));
}

export function decryptData(data: string) {
  if (!data) return null;
  const ciphertext = hexToBytes(atob(data));
  return decoder.decode(sm4Decrypt(ciphertext, keyBytes, options));
}

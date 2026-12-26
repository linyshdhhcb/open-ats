/*
 * 本地错误处理
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */

export const errorReporter = {
  captureError(error: unknown) {
    // 不输出完整请求、令牌或响应正文。
    if (import.meta.env.DEV && error instanceof Error) console.error(error.name, error.message);
  },
};

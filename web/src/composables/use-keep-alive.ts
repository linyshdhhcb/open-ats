/*
 *  keep-alive
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import { useUserStore } from '/@/store/auth/user-store';

export function useKeepAlive() {
  const route = useRoute();
  // 需要keep-alive的页面
  const keepAliveIncludes = computed(() => {
    return useUserStore().keepAliveIncludes || [];
  });
  
  return { route, keepAliveIncludes };
}

package org.openats.common.constant;

/**
 * 缓存key常量
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
public class CacheKeyConstants {

    // Redis 对象值包含 Java 类名，包名调整后按新命名空间重新加载，避免读取旧类型。
    public static final String REDIS_CACHE_PREFIX = "cache:v2";

    public static class Dict {

        public static final String DICT_DATA = "dict_data_cache";

    }

}

package org.openats.infrastructure.reload.model;

import java.lang.reflect.Method;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Reload 处理程序的实现方法，用于包装以注解 ReloadListener 实现的处理类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
@AllArgsConstructor
public class ReloadTarget {

    /**
     * 方法对应的实例化对象
     */
    private Object reloadObject;

    /**
     * 重新加载执行的方法
     */
    private Method method;

}

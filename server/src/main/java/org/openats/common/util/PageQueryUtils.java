package org.openats.common.util;

import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.core.toolkit.sql.SqlInjectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.commons.collections4.CollectionUtils;
import org.openats.common.exception.BusinessException;
import org.openats.common.model.PageQueryDTO;
import org.openats.common.response.PageResult;

/**
 * 分页工具类
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
public class PageQueryUtils {

    /**
     * 转换为查询参数
     */
    public static Page<?> convert2PageQuery(PageQueryDTO pageParam) {
        if (pageParam == null || pageParam.getPageNum() == null || pageParam.getPageNum() < 1
                || pageParam.getPageSize() == null || pageParam.getPageSize() < 1
                || pageParam.getPageSize() > PageQueryDTO.MAX_PAGE_SIZE
                || pageParam.getPageNum() - 1 > Long.MAX_VALUE / pageParam.getPageSize()) {
            throw new BusinessException("分页参数无效");
        }
        Page<?> page = new Page<>(pageParam.getPageNum(), pageParam.getPageSize());

        if (pageParam.getSearchCount() != null) {
            page.setSearchCount(pageParam.getSearchCount());
        }

        List<PageQueryDTO.SortItem> sortItemList = pageParam.getSortItemList();
        if (CollectionUtils.isEmpty(sortItemList)) {
            return page;
        }

        if (sortItemList.size() > PageQueryDTO.MAX_SORT_ITEMS) {
            throw new BusinessException("排序字段过多");
        }
        List<OrderItem> orderItemList = new ArrayList<>();
        for (PageQueryDTO.SortItem sortItem : sortItemList) {
            if (sortItem == null || sortItem.getIsAsc() == null || sortItem.getColumn() == null) {
                throw new BusinessException("排序参数无效");
            }
            String column = sortItem.getColumn().toLowerCase(Locale.ROOT);
            if (!pageParam.sortableColumns().contains(column) || SqlInjectionUtils.check(column)) {
                throw new BusinessException("排序字段无效");
            }
            orderItemList.add(sortItem.getIsAsc() ? OrderItem.asc(column) : OrderItem.desc(column));
        }
        page.setOrders(orderItemList);
        return page;
    }

    /**
     * 转换为 PageResult 对象
     */
    public static <T, E> PageResult<T> convert2PageResult(Page<?> page, List<E> sourceList, Class<T> targetClazz) {
        return convert2PageResult(page, BeanCopyUtils.copyList(sourceList, targetClazz));
    }

    /**
     * 转换为 PageResult 对象
     */
    public static <E> PageResult<E> convert2PageResult(Page<?> page, List<E> sourceList) {
        PageResult<E> pageResult = new PageResult<>();
        pageResult.setPageNum(page.getCurrent());
        pageResult.setPageSize(page.getSize());
        pageResult.setTotal(page.getTotal());
        pageResult.setPages(page.getPages());
        pageResult.setList(sourceList);
        pageResult.setEmptyFlag(CollectionUtils.isEmpty(sourceList));
        return pageResult;
    }

    /**
     * 转换分页结果对象
     */
    public static <E, T> PageResult<T> convert2PageResult(PageResult<E> pageResult, Class<T> targetClazz) {
        PageResult<T> newPageResult = new PageResult<>();
        newPageResult.setPageNum(pageResult.getPageNum());
        newPageResult.setPageSize(pageResult.getPageSize());
        newPageResult.setTotal(pageResult.getTotal());
        newPageResult.setPages(pageResult.getPages());
        newPageResult.setEmptyFlag(pageResult.getEmptyFlag());
        newPageResult.setList(BeanCopyUtils.copyList(pageResult.getList(), targetClazz));
        return newPageResult;
    }

    public static <T> PageResult<T> subListPage(Integer pageNum, Integer pageSize, List<T> list) {
        PageResult<T> pageRet = new PageResult<T>();
        //总条数
        int count = list.size();
        int pages = count % pageSize == 0 ? count / pageSize : (count / pageSize + 1);
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(pageNum * pageSize, count);

        if (pageNum > pages) {
            pageRet.setList(Lists.newLinkedList());
            pageRet.setPageNum(pageNum.longValue());
            pageRet.setPages((long) pages);
            pageRet.setTotal((long) count);
            return pageRet;
        }
        List<T> pageList = list.subList(fromIndex, toIndex);
        pageRet.setList(pageList);
        pageRet.setPageNum(pageNum.longValue());
        pageRet.setPages((long) pages);
        pageRet.setTotal((long) count);
        return pageRet;
    }
}

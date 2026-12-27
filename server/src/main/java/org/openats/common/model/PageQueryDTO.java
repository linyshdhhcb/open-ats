package org.openats.common.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

/**
 * 分页基础参数
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class PageQueryDTO {

    public static final int MAX_PAGE_SIZE = 500;
    public static final int MAX_SORT_ITEMS = 10;

    // 每个查询单独声明可排序的列。未声明时只允许默认排序。
    public Set<String> sortableColumns() {
        return Set.of();
    }

    protected static Set<String> columnsOf(String table, String... columns) {
        Set<String> allowed = new HashSet<>();
        for (String column : columns) {
            // 联表字段在调用处指定完整表名。
            int dot = column.indexOf('.');
            allowed.add(column.substring(dot + 1));
            allowed.add(dot < 0 ? table + "." + column : column);
        }
        return Set.copyOf(allowed);
    }

    @Schema(description = "页码(不能为空)", example = "1")
    @NotNull(message = "分页参数不能为空")
    @Min(value = 1, message = "页码最小为1")
    private Long pageNum;

    @Schema(description = "每页数量(不能为空)", example = "10")
    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页最少为1")
    @Max(value = MAX_PAGE_SIZE, message = "每页最大为500")
    private Long pageSize;

    @Schema(description = "是否查询总条数")
    protected Boolean searchCount;

    @Schema(description = "排序字段集合")
    @Size(max = MAX_SORT_ITEMS, message = "排序字段最多10")
    @Valid
    private List<@NotNull(message = "排序项不能为空") SortItem> sortItemList;

    /**
     * 排序DTO类
     */
    @Data
    public static class SortItem {

        @Schema(description = "true正序|false倒序")
        @NotNull(message = "排序规则不能为空")
        private Boolean isAsc;

        @Schema(description = "排序字段")
        @NotBlank(message = "排序字段不能为空")
        @Length(max = 40, message = "排序字段最多40")
        private String column;
    }
}

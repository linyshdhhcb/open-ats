package org.openats.modules.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Set;
import lombok.Data;
import org.openats.common.annotation.CheckEnum;
import org.openats.common.annotation.SchemaEnum;
import org.openats.common.model.PageQueryDTO;
import org.openats.modules.file.enums.FileFolderTypeEnum;

/**
 * 文件信息查询
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
public class FileQueryDTO extends PageQueryDTO {

    private static final Set<String> SORTABLE_COLUMNS = columnsOf("t_file",
            "file_id", "folder_type", "file_name", "file_size", "file_key",
            "file_type", "creator_id", "creator_user_type", "creator_name", "update_time",
            "create_time");

    @Override
    public Set<String> sortableColumns() {
        return SORTABLE_COLUMNS;
    }

    @SchemaEnum(value = FileFolderTypeEnum.class, desc = "文件夹类型")
    @CheckEnum(value = FileFolderTypeEnum.class, message = "文件夹类型 错误")
    private Integer folderType;

    @Schema(description = "文件名词")
    private String fileName;

    @Schema(description = "文件Key")
    private String fileKey;

    @Schema(description = "文件类型")
    private String fileType;

    @Schema(description = "创建人")
    private String creatorName;

    @Schema(description = "创建时间")
    private LocalDate createTimeBegin;

    @Schema(description = "创建时间")
    private LocalDate createTimeEnd;

}

package org.openats.common.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.openats.common.annotation.SchemaEnum;
import org.openats.common.enums.DataTypeEnum;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.exception.ErrorCode;

/**
 * 请求返回对象
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
@Data
@Schema
public class ApiResponse<T> {

    public static final int OK_CODE = 0;

    public static final String OK_MSG = "操作成功";

    @Schema(description = "返回码")
    private Integer code;

    @Schema(description = "级别")
    private String level;

    private String msg;

    private Boolean ok;

    @Schema(description = "返回数据")
    private T data;

    @SchemaEnum(value = DataTypeEnum.class,desc = "数据类型")
    private Integer dataType;

    public ApiResponse(Integer code, String level, boolean ok, String msg, T data) {
        this.code = code;
        this.level = level;
        this.ok = ok;
        this.msg = msg;
        this.data = data;
        this.dataType = DataTypeEnum.NORMAL.getValue();
    }

    public ApiResponse(Integer code, String level, boolean ok, String msg) {
        this.code = code;
        this.level = level;
        this.ok = ok;
        this.msg = msg;
        this.dataType = DataTypeEnum.NORMAL.getValue();
    }

    public ApiResponse(ErrorCode errorCode, boolean ok, String msg, T data) {
        this.code = errorCode.getCode();
        this.level = errorCode.getLevel();
        this.ok = ok;
        if (StringUtils.isNotBlank(msg)) {
            this.msg = msg;
        } else {
            this.msg = errorCode.getMsg();
        }
        this.data = data;
        this.dataType = DataTypeEnum.NORMAL.getValue();
    }

    public static <T> ApiResponse<T> ok() {
        return new ApiResponse<>(OK_CODE, null, true, OK_MSG, null);
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(OK_CODE, null, true, OK_MSG, data);
    }

    public static <T> ApiResponse<T> okMsg(String msg) {
        return new ApiResponse<>(OK_CODE, null, true, msg, null);
    }

    // -------------------------------------------- 最常用的 用户参数 错误码 --------------------------------------------

    public static <T> ApiResponse<T> userErrorParam() {
        return new ApiResponse<>(UserErrorCodeEnum.PARAM_ERROR, false, null, null);
    }

    public static <T> ApiResponse<T> userErrorParam(String msg) {
        return new ApiResponse<>(UserErrorCodeEnum.PARAM_ERROR, false, msg, null);
    }

    // -------------------------------------------- 错误码 --------------------------------------------

    public static <T> ApiResponse<T> error(ErrorCode errorCode) {
        return new ApiResponse<>(errorCode, false, null, null);
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, boolean ok) {
        return new ApiResponse<>(errorCode, ok, null, null);
    }

    public static <T>  ApiResponse<T> error(ApiResponse<?> responseDTO) {
        return new ApiResponse<>(responseDTO.getCode(), responseDTO.getLevel(), responseDTO.getOk(), responseDTO.getMsg(), null);
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, String msg) {
        return new ApiResponse<>(errorCode, false, msg, null);
    }

    public static <T> ApiResponse<T> errorData(ErrorCode errorCode, T data) {
        return new ApiResponse<>(errorCode, false, null, data);
    }

}

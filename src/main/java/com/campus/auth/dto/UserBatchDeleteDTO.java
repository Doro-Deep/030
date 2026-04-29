package com.campus.auth.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 用户批量删除DTO
 * 用于接收批量删除用户的请求参数
 */
@Data
public class UserBatchDeleteDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID列表
     */
    @NotEmpty(message = "用户ID列表不能为空")
    @Size(min = 1, max = 100, message = "单次最多删除100条记录")
    private List<Long> ids;
}
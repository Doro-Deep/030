package com.campus.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.auth.entity.TokenBlacklist;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

/**
 * 令牌黑名单Mapper接口
 */
@Mapper
public interface TokenBlacklistMapper extends BaseMapper<TokenBlacklist> {

    /**
     * 检查token是否在黑名单中
     */
    @Select("SELECT COUNT(*) FROM sys_token_blacklist WHERE token = #{token}")
    int countByToken(@Param("token") String token);

    /**
     * 清理过期的黑名单记录
     */
    @Delete("DELETE FROM sys_token_blacklist WHERE expire_time < #{now}")
    int deleteExpired(@Param("now") LocalDateTime now);
}
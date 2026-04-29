package com.campus.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.auth.entity.LoginRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 登录记录Mapper接口
 */
@Mapper
public interface LoginRecordMapper extends BaseMapper<LoginRecord> {

    /**
     * 根据用户ID查询最近的登录记录（排除当前token）
     */
    @Select("SELECT * FROM sys_login_record WHERE user_id = #{userId} AND token != #{currentToken} " +
            "AND is_active = 1 ORDER BY login_time DESC LIMIT 10")
    List<LoginRecord> selectRecentActiveRecords(@Param("userId") Long userId, @Param("currentToken") String currentToken);

    /**
     * 根据用户ID查询最近一次登录地点
     */
    @Select("SELECT login_location FROM sys_login_record WHERE user_id = #{userId} " +
            "ORDER BY login_time DESC LIMIT 1")
    String selectLastLoginLocation(@Param("userId") Long userId);

    /**
     * 将用户的其他登录记录标记为离线
     */
    @Update("UPDATE sys_login_record SET is_active = 0, logout_time = NOW() " +
            "WHERE user_id = #{userId} AND id != #{currentId} AND is_active = 1")
    int markOtherRecordsAsOffline(@Param("userId") Long userId, @Param("currentId") Long currentId);

    /**
     * 根据token更新状态为离线
     */
    @Update("UPDATE sys_login_record SET is_active = 0, logout_time = NOW() WHERE token = #{token}")
    int updateLogoutByToken(@Param("token") String token);

    /**
     * 查询异地登录未提醒的记录
     */
    @Select("SELECT * FROM sys_login_record WHERE user_id = #{userId} " +
            "AND is_remote_login = 1 AND has_reminded = 0 ORDER BY login_time DESC")
    List<LoginRecord> selectUnRemindedRemoteLogins(@Param("userId") Long userId);
}
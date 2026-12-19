package com.zhilan.mapper;

import com.zhilan.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProfileMapper {
    UserProfile findByUserId(@Param("userId") Long userId);

    int insert(UserProfile profile);

    int update(UserProfile profile);
}
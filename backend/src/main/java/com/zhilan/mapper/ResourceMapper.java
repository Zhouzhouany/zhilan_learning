package com.zhilan.mapper;

import com.zhilan.entity.LearningResource;
import com.zhilan.entity.ResourceProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ResourceMapper {
    List<LearningResource> list(@Param("userId") Long userId, @Param("type") String type,
                                @Param("keyword") String keyword, @Param("offset") int offset, @Param("size") int size);

    long count(@Param("userId") Long userId, @Param("type") String type, @Param("keyword") String keyword);

    LearningResource findById(@Param("id") Long id);

    int insert(LearningResource resource);

    int update(LearningResource resource);

    int delete(@Param("id") Long id);

    ResourceProgress findProgress(@Param("userId") Long userId, @Param("resourceId") Long resourceId);

    int upsertProgress(ResourceProgress progress);

    long countCompleted(@Param("userId") Long userId);

    long countGenerated(@Param("userId") Long userId);

    List<Map<String, Object>> typeDistribution(@Param("userId") Long userId);
}
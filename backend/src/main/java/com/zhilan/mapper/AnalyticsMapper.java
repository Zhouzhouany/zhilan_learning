package com.zhilan.mapper;

import com.zhilan.entity.StudyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AnalyticsMapper {
    int insertStudyRecord(StudyRecord record);

    long sumSecondsToday(@Param("userId") Long userId);

    long sumSecondsWeek(@Param("userId") Long userId);

    List<Map<String, Object>> trend(@Param("userId") Long userId, @Param("days") int days);

    List<String> activeDates(@Param("userId") Long userId);

    Map<String, Object> todaySummary(@Param("userId") Long userId);
}
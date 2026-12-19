package com.zhilan.mapper;

import com.zhilan.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AdminMapper {
    Map<String, Object> stats();

    List<SysLog> listLogs(@Param("offset") int offset, @Param("size") int size);

    long countLogs();

    int insertLog(SysLog log);
}
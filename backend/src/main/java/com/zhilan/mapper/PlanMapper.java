package com.zhilan.mapper;

import com.zhilan.entity.PlanModule;
import com.zhilan.entity.PlanTask;
import com.zhilan.entity.StudyPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlanMapper {
    List<StudyPlan> listByUser(@Param("userId") Long userId);

    StudyPlan findById(@Param("id") Long id);

    int insertPlan(StudyPlan plan);

    int updatePlan(StudyPlan plan);

    int deletePlan(@Param("id") Long id);

    int updateProgress(@Param("id") Long id, @Param("progress") int progress);

    List<PlanModule> listModules(@Param("planId") Long planId);

    PlanModule findModule(@Param("id") Long id);

    int insertModule(PlanModule module);

    int updateModule(PlanModule module);

    List<PlanTask> listTasksByPlan(@Param("planId") Long planId);

    PlanTask findTask(@Param("id") Long id);

    int insertTask(PlanTask task);

    int updateTask(PlanTask task);

    int countTasksByPlan(@Param("planId") Long planId);

    int countDoneTasksByPlan(@Param("planId") Long planId);

    int countTasksByUser(@Param("userId") Long userId);

    int countDoneTasksByUser(@Param("userId") Long userId);

    List<PlanTask> listUpcomingTasks(@Param("userId") Long userId, @Param("limit") int limit);

    int markTasksDoneByResource(@Param("userId") Long userId, @Param("resourceId") Long resourceId);
}
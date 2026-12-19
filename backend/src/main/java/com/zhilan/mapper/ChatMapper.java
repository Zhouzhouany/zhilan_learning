package com.zhilan.mapper;

import com.zhilan.entity.AiConversation;
import com.zhilan.entity.AiGenerationTask;
import com.zhilan.entity.AiMessage;
import com.zhilan.entity.AiUsageLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ChatMapper {
    List<AiConversation> listConversations(@Param("userId") Long userId);

    AiConversation findConversation(@Param("id") Long id);

    int insertConversation(AiConversation conversation);

    int updateConversationTitle(@Param("id") Long id, @Param("title") String title);

    int touchConversation(@Param("id") Long id);

    int deleteConversation(@Param("id") Long id);

    List<AiMessage> listMessages(@Param("conversationId") Long conversationId);

    int insertMessage(AiMessage message);

    int insertGenerationTask(AiGenerationTask task);

    int updateGenerationTask(AiGenerationTask task);

    AiGenerationTask findGenerationTask(@Param("id") Long id);

    int insertUsage(AiUsageLog log);

    long sumTokensToday(@Param("userId") Long userId);

    List<Map<String, Object>> usageByScene();

    List<Map<String, Object>> recentUsage(@Param("limit") int limit);
}
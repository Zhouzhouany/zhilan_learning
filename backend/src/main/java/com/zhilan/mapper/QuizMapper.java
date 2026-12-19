package com.zhilan.mapper;

import com.zhilan.entity.QuizAttempt;
import com.zhilan.entity.QuizQuestion;
import com.zhilan.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface QuizMapper {
    List<QuizQuestion> listByResource(@Param("resourceId") Long resourceId);

    QuizQuestion findById(@Param("id") Long id);

    int insertQuestion(QuizQuestion question);

    int insertAttempt(QuizAttempt attempt);

    int upsertWrong(WrongQuestion wrong);

    List<WrongQuestion> listWrong(@Param("userId") Long userId, @Param("mastered") Integer mastered);

    WrongQuestion findWrong(@Param("id") Long id);

    int updateWrongReview(@Param("id") Long id, @Param("mastered") int mastered);

    long countWrongByUser(@Param("userId") Long userId);

    long countUnmasteredWrong(@Param("userId") Long userId);
}
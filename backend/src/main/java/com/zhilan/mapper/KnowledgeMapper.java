package com.zhilan.mapper;

import com.zhilan.entity.Flashcard;
import com.zhilan.entity.KgEdge;
import com.zhilan.entity.KgNode;
import com.zhilan.entity.Note;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface KnowledgeMapper {
    List<Note> listNotes(@Param("userId") Long userId, @Param("planId") Long planId, @Param("resourceId") Long resourceId);

    Note findNote(@Param("id") Long id);

    int insertNote(Note note);

    int updateNote(Note note);

    int deleteNote(@Param("id") Long id);

    List<Flashcard> listFlashcards(@Param("userId") Long userId, @Param("dueOnly") boolean dueOnly);

    Flashcard findFlashcard(@Param("id") Long id);

    int insertFlashcard(Flashcard flashcard);

    int updateFlashcardReview(@Param("id") Long id, @Param("ease") BigDecimal ease,
                              @Param("nextReviewAt") LocalDateTime nextReviewAt, @Param("increment") int increment);

    int deleteFlashcard(@Param("id") Long id);

    List<KgNode> listNodes(@Param("userId") Long userId, @Param("subject") String subject);

    List<KgEdge> listEdges(@Param("userId") Long userId);

    KgNode findNodeByName(@Param("userId") Long userId, @Param("subject") String subject, @Param("name") String name);

    int insertNode(KgNode node);

    int updateNode(KgNode node);

    int insertEdgeIgnore(KgEdge edge);

    int updateNodeMastery(@Param("userId") Long userId, @Param("name") String name, @Param("mastery") int mastery);
}
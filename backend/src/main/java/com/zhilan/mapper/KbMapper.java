package com.zhilan.mapper;

import com.zhilan.entity.KbChunk;
import com.zhilan.entity.KbDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface KbMapper {
    List<KbDocument> listDocuments();

    KbDocument findDocument(@Param("id") Long id);

    int insertDocument(KbDocument document);

    int deleteDocument(@Param("id") Long id);

    int updateChunkCount(@Param("id") Long id, @Param("chunkCount") int chunkCount);

    int insertChunk(KbChunk chunk);

    List<KbChunk> listChunks(@Param("documentId") Long documentId);

    List<KbChunk> searchFulltext(@Param("query") String query, @Param("limit") int limit);

    List<KbChunk> searchLike(@Param("keyword") String keyword, @Param("limit") int limit);

    long countChunks();
}
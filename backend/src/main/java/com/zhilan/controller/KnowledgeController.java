package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.dto.KnowledgeDtos;
import com.zhilan.entity.Flashcard;
import com.zhilan.entity.Note;
import com.zhilan.service.KnowledgeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {
    private final KnowledgeService knowledgeService;

    @GetMapping("/graph")
    public Result<Map<String, Object>> graph(@RequestParam(required = false) String subject) {
        return Result.ok(knowledgeService.graph(subject));
    }

    @GetMapping("/tree")
    public Result<List<Map<String, Object>>> tree() {
        return Result.ok(knowledgeService.tree());
    }

    @GetMapping("/notes")
    public Result<List<Note>> notes(@RequestParam(required = false) Long planId,
                                    @RequestParam(required = false) Long resourceId) {
        return Result.ok(knowledgeService.listNotes(planId, resourceId));
    }

    @PostMapping("/notes")
    public Result<Note> createNote(@Valid @RequestBody KnowledgeDtos.NoteRequest req) {
        return Result.ok(knowledgeService.createNote(req));
    }

    @PutMapping("/notes/{id}")
    public Result<Note> updateNote(@PathVariable Long id, @Valid @RequestBody KnowledgeDtos.NoteRequest req) {
        return Result.ok(knowledgeService.updateNote(id, req));
    }

    @DeleteMapping("/notes/{id}")
    public Result<Void> deleteNote(@PathVariable Long id) {
        knowledgeService.deleteNote(id);
        return Result.ok();
    }

    @GetMapping("/flashcards")
    public Result<List<Flashcard>> flashcards(@RequestParam(defaultValue = "false") boolean dueOnly) {
        return Result.ok(knowledgeService.listFlashcards(dueOnly));
    }

    @PostMapping("/flashcards")
    public Result<Flashcard> createFlashcard(@Valid @RequestBody KnowledgeDtos.FlashcardRequest req) {
        return Result.ok(knowledgeService.createFlashcard(req));
    }

    @DeleteMapping("/flashcards/{id}")
    public Result<Void> deleteFlashcard(@PathVariable Long id) {
        knowledgeService.deleteFlashcard(id);
        return Result.ok();
    }

    @PostMapping("/flashcards/{id}/review")
    public Result<Flashcard> reviewFlashcard(@PathVariable Long id, @Valid @RequestBody KnowledgeDtos.FlashcardReviewRequest req) {
        return Result.ok(knowledgeService.reviewFlashcard(id, req));
    }
}
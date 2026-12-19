package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.dto.ChatDtos;
import com.zhilan.entity.AiConversation;
import com.zhilan.entity.AiMessage;
import com.zhilan.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;

    @GetMapping("/conversations")
    public Result<List<AiConversation>> conversations() {
        return Result.ok(chatService.listConversations());
    }

    @PostMapping("/conversations")
    public Result<AiConversation> create(@RequestBody(required = false) ChatDtos.CreateConversationRequest req) {
        return Result.ok(chatService.createConversation(req == null ? new ChatDtos.CreateConversationRequest(null, null) : req));
    }

    @DeleteMapping("/conversations/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        chatService.deleteConversation(id);
        return Result.ok();
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<List<AiMessage>> messages(@PathVariable Long id) {
        return Result.ok(chatService.listMessages(id));
    }

    @PostMapping(value = "/conversations/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long id, @Valid @RequestBody ChatDtos.ChatRequest req) {
        return chatService.stream(id, req);
    }
}
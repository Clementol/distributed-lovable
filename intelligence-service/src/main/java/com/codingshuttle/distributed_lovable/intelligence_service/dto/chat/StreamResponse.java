package com.codingshuttle.distributed_lovable.intelligence_service.dto.chat;

public record StreamResponse(String text, boolean heartbeat) {

    public StreamResponse(String text) {
        this(text, false);
    }
}

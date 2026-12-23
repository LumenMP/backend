package dev.lumenmp.backend.server.request;

public record GameServerHeartbeatRequest(String type, String host, int port) {}

package com.senior.infrastructure.web;

public record ApiError(int status, String error, String message) {}

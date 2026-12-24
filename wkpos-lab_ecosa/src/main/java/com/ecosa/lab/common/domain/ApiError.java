package com.ecosa.lab.common.domain;

/**
 * @author Oliver
 */
public record ApiError(String code, String message, String path) {}

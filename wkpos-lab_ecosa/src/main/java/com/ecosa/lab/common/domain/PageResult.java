package com.ecosa.lab.common.domain;

import java.util.List;

/**
 * @author Oliver
 */
public record PageResult<T>(
    List<T> items,
    long total,
    int page,
    int size
) {
}

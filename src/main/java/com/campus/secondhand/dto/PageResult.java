package com.campus.secondhand.dto;

import java.util.List;

/**
 * 分页结果
 */
public record PageResult<T>(long total, int page, int size, int pages, List<T> rows) {
}

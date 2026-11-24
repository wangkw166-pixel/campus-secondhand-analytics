package com.campus.secondhand.dto;

/**
 * 热力图单元格：weekday 1=周一 ... 7=周日
 */
public record HeatCell(int weekday, int hour, long count) {
}

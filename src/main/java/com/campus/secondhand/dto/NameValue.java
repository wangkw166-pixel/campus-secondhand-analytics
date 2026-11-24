package com.campus.secondhand.dto;

/**
 * 通用「名称 - 数值」结构，用于饼图、条形图、排行榜等
 */
public record NameValue(String name, double value) {
}

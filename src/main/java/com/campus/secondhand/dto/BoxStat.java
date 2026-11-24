package com.campus.secondhand.dto;

/**
 * 箱线图数据：values = [最小值, 下四分位, 中位数, 上四分位, 最大值]
 */
public record BoxStat(String category, double[] values) {
}

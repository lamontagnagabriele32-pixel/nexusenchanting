package com.example.customenchants.util;

public final class ExperienceMath {
    private ExperienceMath() {}

    public static int currentPoints(int level, float progress) {
        long l = Math.max(0, level);
        if (l >= Short.MAX_VALUE) return Integer.MAX_VALUE;
        long total;
        if (l > 31) {
            total = (9 * l * l - 325 * l + 4440) / 2;
        } else if (l > 16) {
            total = (5 * l * l - 81 * l + 720) / 2;
        } else {
            total = l * l + 6 * l;
        }
        long toNext = l >= 30 ? 112 + (l - 30) * 9 : l >= 15 ? 37 + (l - 15) * 5 : 7 + 2 * l;
        return (int) Math.min(Integer.MAX_VALUE, total + Math.round(toNext * (double) progress));
    }
}

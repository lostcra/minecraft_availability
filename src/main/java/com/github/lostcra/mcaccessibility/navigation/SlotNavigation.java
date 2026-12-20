package com.github.lostcra.mcaccessibility.navigation;

import java.util.List;
import java.util.function.ToIntFunction;

/** Finds directional neighbors from slot coordinates supplied by a Minecraft port. */
public final class SlotNavigation {
    private SlotNavigation() {
    }

    public static <S> S findNeighbor(List<S> slots, S current, int dirX, int dirY, boolean allowDiagonal,
                              ToIntFunction<S> x, ToIntFunction<S> y) {
        int alignmentTolerance = dirX != 0 ? 12 : 10;
        int currentX = x.applyAsInt(current);
        int currentY = y.applyAsInt(current);
        S aligned = null;
        S diagonal = null;
        int closestForward = Integer.MAX_VALUE;
        int closestAcross = Integer.MAX_VALUE;
        long closestDiagonal = Long.MAX_VALUE;
        for (S slot : slots) {
            int dx = x.applyAsInt(slot) - currentX;
            int dy = y.applyAsInt(slot) - currentY;
            int forward = dx * dirX + dy * dirY;
            if (forward <= 0) continue;
            int across = Math.abs(dirX != 0 ? dy : dx);
            if (across <= alignmentTolerance) {
                if (forward < closestForward || (forward == closestForward && across < closestAcross)) {
                    aligned = slot;
                    closestForward = forward;
                    closestAcross = across;
                }
            } else if (allowDiagonal) {
                long distance = (long) forward * forward + 2L * across * across;
                if (distance < closestDiagonal) {
                    diagonal = slot;
                    closestDiagonal = distance;
                }
            }
        }
        return aligned != null ? aligned : diagonal;
    }
}

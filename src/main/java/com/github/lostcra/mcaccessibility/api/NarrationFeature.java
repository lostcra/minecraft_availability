package com.github.lostcra.mcaccessibility.api;

/** Player preferences that an add-on can use to gate its announcements. */
public enum NarrationFeature {
    CHAT,
    SCREEN,
    INVENTORY,
    ADVANCEMENTS,
    /** Requires both inventory narration and detailed tooltips. */
    ITEM_DETAILS
}

package com.github.lostcra.mcaccessibility.jei;

import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;

public final class JeiAccessibility implements AccessibilityAddon {
    @Override public void initialize(AccessibilityApi api) { JeiAccess.initialize(api); }
}

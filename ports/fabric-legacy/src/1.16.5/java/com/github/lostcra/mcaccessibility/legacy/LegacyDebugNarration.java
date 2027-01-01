package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public final class LegacyDebugNarration {
    private static boolean overlayRead;

    private LegacyDebugNarration() {
    }

    public static boolean read(Minecraft client) {
        if (!LegacySpeech.isEnabled() || !AccessibilityConfig.get().isF3NarrationEnabled()
                || client.player == null || client.level == null) return false;
        if (client.options.renderDebug) {
            overlayRead = false;
            return true;
        }
        LegacySpeech.speak(summary(client));
        return true;
    }

    private static String summary(Minecraft client) {
        if (client.showOnlyReducedInfo()) return tr("title");
        BlockPos pos = client.player.blockPosition();
        ResourceLocation biome = client.level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY)
                .getKey(client.level.getBiome(pos));
        String biomeName = biome == null ? tr("unknown_biome")
                : I18n.get("biome." + biome.getNamespace() + "." + biome.getPath());
        String summary = tr("summary", format(client.player.getX()), format(client.player.getY()),
                format(client.player.getZ()), pos.getX(), pos.getY(), pos.getZ(),
                tr(client.player.getDirection().getName()), biomeName, client.level.getMaxLocalRawBrightness(pos));
        String target = "";
        if (client.hitResult instanceof BlockHitResult
                && client.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            BlockPos hit = ((BlockHitResult) client.hitResult).getBlockPos();
            target = ". " + tr("target_block", client.level.getBlockState(hit).getBlock().getName().getString(),
                    hit.getX(), hit.getY(), hit.getZ());
        } else if (client.hitResult instanceof EntityHitResult) {
            target = ". " + tr("target_entity", ((EntityHitResult) client.hitResult).getEntity().getDisplayName().getString());
        }
        return summary + target + ". " + tr("day", client.level.getDayTime() / 24000L);
    }

    public static boolean shouldReadOverlay(Minecraft client) {
        return !overlayRead && client.screen == null && client.player != null && LegacySpeech.isEnabled()
                && AccessibilityConfig.get().isF3NarrationEnabled();
    }

    public static void readOverlay(List<String> left, List<String> right) {
        List<String> lines = new ArrayList<>();
        lines.add(summary(Minecraft.getInstance()));
        appendLines(lines, left);
        appendLines(lines, right);
        LegacySpeech.speak(String.join(". ", lines));
        overlayRead = true;
    }

    public static void closeOverlay() {
        if (AccessibilityConfig.get().isF3NarrationEnabled()) LegacySpeech.speak(tr("closed"));
        overlayRead = false;
    }

    private static void appendLines(List<String> lines, List<String> column) {
        for (String line : column) {
            if (line == null) continue;
            String text = ChatFormatting.stripFormatting(line).trim();
            if (!text.isEmpty()) lines.add(text);
        }
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility.f3." + key, args);
    }
}

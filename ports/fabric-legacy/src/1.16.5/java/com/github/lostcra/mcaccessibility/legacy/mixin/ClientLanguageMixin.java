package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ClientLanguage.class)
abstract class ClientLanguageMixin {
    @ModifyVariable(method = "loadFrom", at = @At(value = "STORE", ordinal = 0), index = 2)
    private static Map<String, String> loadBundledTranslations(Map<String, String> translations,
            ResourceManager resources, List<LanguageInfo> languages) {
        // Fabric Loader alone does not include mod assets in the resource manager.
        // Seed the language map before Minecraft applies the active resource packs.
        for (LanguageInfo language : languages) {
            String code = language.getCode();
            if (!"en_us".equals(code) && !"ru_ru".equals(code)) continue;
            try (InputStream json = LegacyAccessibility.class.getResourceAsStream("/assets/mcaccessibility/lang/" + code + ".json")) {
                if (json != null) Language.loadFromJson(json, translations::put);
            } catch (IOException error) {
                LogManager.getLogger("Minecraft Availability").warn("Could not load bundled translations for {}", code, error);
            }
        }
        return translations;
    }
}

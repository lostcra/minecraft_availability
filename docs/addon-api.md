# API аддонов Minecraft Availability v1

Клиентские Fabric-моды могут озвучивать свои действия через синтезатор, выбранный игроком, и добавлять описания к экранам. Публичный контракт находится в пакете `com.github.lostcra.mcaccessibility.api`.

## Подключение

1. Соберите Minecraft Availability по [инструкции](../README.RU.md#сборка-проекта) или возьмите готовый JAR версии `0.2.0-dev.2` или новее. Используйте сборку для той же версии Minecraft, что и у аддона.
2. Подключите JAR для компиляции. Например, положите его в `libs` проекта аддона.

   ```groovy
   dependencies {
       compileOnly files('libs/minecraft_availability-0.2.0-dev.2.jar')
   }
   ```

3. Установите Minecraft Availability, его зависимости и JAR аддона в клиентский профиль Fabric. При запуске из IDE добавьте Minecraft Availability и его зависимости в среду запуска. Объявите зависимость и точку входа в `fabric.mod.json` аддона.

   ```json
   {
     "schemaVersion": 1,
     "id": "example_accessibility",
     "version": "1.0.0",
     "environment": "client",
     "entrypoints": {
       "mcaccessibility:accessibility_v1": ["example.accessibility.ExampleAccessibility"]
     },
     "depends": {
       "mcaccessibility": ">=0.2.0-dev.2"
     }
   }
   ```

Аддон и Minecraft Availability распространяются отдельными JAR. Для необязательной интеграции можно указать Minecraft Availability в `suggests` и оставить обращение к его API внутри класса, который загружается только через эту точку входа.

## Пример

```java
package example.accessibility;

import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ExampleAccessibility implements AccessibilityAddon {
    @Override
    public void initialize(AccessibilityApi api) {
        api.registerScreenNarration(TaskScreen.class, TaskScreen::getProgress);
    }

    public static final class TaskScreen extends Screen {
        private final AccessibilityApi api;
        private final int total;
        private int completed;

        public TaskScreen(AccessibilityApi api, int total) {
            super(Component.translatableWithFallback("example_accessibility.tasks", "Tasks"));
            this.api = api;
            this.total = total;
        }

        // Call from the screen's action handler when a task is completed.
        public void onTaskCompleted() {
            completed++;
            api.narrate(getProgress(), true);
        }

        private Component getProgress() {
            return Component.translatableWithFallback("example_accessibility.progress",
                    "Completed %s of %s tasks", completed, total);
        }
    }
}
```

Передайте полученный в `initialize` экземпляр API туда, где аддон создаёт экран или обрабатывает действия игрока. Для перевода текста добавьте ключи в ресурсы локализации своего мода.

## Поведение API

- Точка входа вызывается на клиенте после загрузки настроек и подготовки синтезатора Minecraft Availability. Регистрируйте описания в `initialize`. Для последующих вызовов `narrate` и `isNarrationEnabled` используйте тот же экземпляр API в клиентском потоке.
- `narrate(component, true)` прерывает текущую озвучку. `false` запрашивает озвучку без прерывания, если синтезатор это поддерживает. Главный переключатель озвучки действует и на аддоны. `isNarrationEnabled()` позволяет проверить его перед подготовкой текста.
- Поставщик описания получает экземпляр указанного класса экрана или его подкласса. Текст добавляется к обычному описанию, когда для экрана работает автоматическая озвучка. Он также доступен через `Ctrl+Alt+R`, если включена общая озвучка. Запрашивайте актуальное состояние экрана без побочных эффектов и возвращайте `null`, если добавить нечего.
- Если инициализация аддона завершилась исключением, Minecraft Availability записывает ошибку, а регистрации этого аддона отбрасываются. Ошибка при сборе описания попадает в журнал и отключает вызвавший её поставщик до перезапуска клиента. Остальные поставщики продолжают работать.

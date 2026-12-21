# Как создать аддон доступности для Fabric-мода

Minecraft Availability отвечает за доступность ванильного Minecraft и предоставляет общую озвучку, настройки игрока и инструменты чтения. Это руководство описывает API для отдельных клиентских аддонов Fabric. Аддон добавляет доступность конкретному стороннему моду или расширяет возможности Minecraft Availability.

Этот API доступен в Fabric-сборках для 26.3 и 1.16.5. Pixelmon использует клиентский контракт `ForgeAccessibility.Addon` из базового Forge-мода 1.16.5. Для переноса самого Minecraft Availability на другие версии можно использовать Java 8 API для портов. [Руководство по портированию](community-ports.md) · [Устройство сборок 1.16.5](minecraft-compatibility.md#minecraft-1165)

В настройках Minecraft Availability откройте вкладку **Аддоны**. В Forge 1.16.5 доступна кнопка загрузки одобренного аддона Pixelmon. Каталог 26.3 пока пуст. Свой аддон можно установить, указав путь к JAR или HTTPS-ссылку. Установщик использует папку `mods` текущего профиля. Перезапустите игру после установки.

Например, аддон для технологического мода может озвучивать режим машины, сделать её нарисованные подписи доступными по Tab и сообщать о завершении обработки. Minecraft Availability при этом отвечает за вывод речи через выбранный игроком синтезатор.

## 1. Подключите зависимости

Возьмите клиентский проект Fabric для той же версии Minecraft, что и у целевого мода. Подключите Minecraft Availability и целевой мод для компиляции. Поместите оба JAR, аддон и их зависимости в тестовый профиль Fabric или добавьте их в среду запуска IDE. Пакеты зависимостей поставляются отдельными JAR.

Пример локальных зависимостей Gradle для условного мода Task Mod:

```groovy
dependencies {
    compileOnly files('libs/minecraft_availability-0.5.0-dev.1.jar')
    compileOnly files('libs/taskmod-1.0.0.jar')
}
```

Укажите точку входа Minecraft Availability и зависимости в `fabric.mod.json` аддона. Версия `0.2.0-dev.4` нужна для `registerScreenLabels`. Аддоны с прежними методами API v1 используют ту же точку входа.

```json
{
  "schemaVersion": 1,
  "id": "taskmod_accessibility",
  "version": "1.0.0",
  "environment": "client",
  "entrypoints": {
    "mcaccessibility:accessibility_v1": ["example.accessibility.TaskModAccessibility"]
  },
  "depends": {
    "mcaccessibility": ">=0.2.0-dev.4",
    "taskmod": ">=1.0.0"
  }
}
```

Замените ID и диапазон версий Task Mod данными из `fabric.mod.json` целевого мода. Для аддона с несколькими необязательными интеграциями можно указать целевые моды в `suggests`. Поместите код каждой такой интеграции в отдельный класс и загружайте его только после проверки наличия и поддерживаемой версии мода через Fabric Loader. `suggests` служит подсказкой для загрузчика.

## 2. Опишите чужой экран

В примере `MachineScreen` и его методы принадлежат условному Task Mod. Подставьте класс экрана и доступные методы вашего целевого мода. Все вызовы к Minecraft Availability проходят через публичный пакет `com.github.lostcra.mcaccessibility.api`.

```java
package example.accessibility;

import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import com.github.lostcra.mcaccessibility.api.ScreenLabel;
import example.taskmod.client.MachineScreen;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class TaskModAccessibility implements AccessibilityAddon {
    @Override
    public void initialize(AccessibilityApi api) {
        api.registerScreenNarration(MachineScreen.class, screen ->
                Component.translatable("taskmod_accessibility.machine_status", screen.statusText()));

        api.registerScreenLabels(MachineScreen.class, screen -> List.of(
                new ScreenLabel(screen.modeX(), screen.modeY(), screen.modeWidth(), 14,
                        Component.translatable("taskmod_accessibility.machine_mode", screen.modeText()))));
    }
}
```

Первый поставщик добавляет состояние машины к описанию экрана и чтению по `Ctrl+Alt+R`. Второй включает подпись режима в стандартный обход по Tab и добавляет рамку фокуса. Координаты берите из текущей раскладки экрана в единицах GUI. Minecraft Availability запрашивает подписи после открытия и изменения размера и заменяет ранее добавленные подписи. Код целевого экрана и его обычные элементы остаются под управлением целевого мода.

Для 1.16.5 используйте `new TranslatableComponent(key, arguments...)` и `Collections.singletonList(...)` вместо фабрик из примера. Добавьте строки перевода в ресурсы аддона.

Если целевой мод сам обрабатывает Tab или рисует интерфейс вне обычного экрана Minecraft, используйте его события или API для навигации и вызов `narrate` для речи. Если нужное состояние доступно только через внутренний класс целевого мода, держите Mixin или accessor в аддоне и ограничьте его поддерживаемыми версиями этого мода. Для динамического статуса выбирайте `registerScreenNarration`, который запрашивает значение при чтении.

## 3. Выберите точку расширения

| Задача | Метод API |
| --- | --- |
| Озвучить состояние или инструкцию на экране | `registerScreenNarration(Screen.class, provider)`. Передайте класс нужного экрана. Поставщик может вернуть `null`, если добавить нечего. |
| Включить подпись чужого экрана в обход по Tab | `registerScreenLabels(Screen.class, provider)`. Поставщик возвращает список `ScreenLabel`. Пустой список подходит для экрана без дополнительных подписей. |
| Добавить фокусируемую подпись из кода собственного экрана | `addFocusableText(screen, x, y, width, height, text)` в `Screen.init()`. |
| Озвучить характеристики предмета стороннего мода | `registerItemNarration(item, provider)`. При подробной озвучке инвентаря поставщик получает копию стопки. |
| Сообщить о результате действия или событии целевого мода | `narrate(feature, text, interrupt)`. Подключите вызов к событию целевого мода. Например, `NarrationFeature.SCREEN` учитывает настройку озвучки экранов. Для общей речи используйте `narrate(text, interrupt)`. |
| Привязать чтение к кнопке или клавише | `readCurrentScreen()` запрашивает чтение на следующем кадре, как `Ctrl+Alt+R`. `stopNarration()` запрашивает остановку общей речи. |

Регистрируйте поставщиков внутри `initialize`. Вызовы API выполняйте в клиентском потоке. Для локализации возвращайте `Component.translatable` и храните переводы в ресурсах аддона. Для событий удобно запоминать последнее значение и озвучивать только изменения. Состояние настроек можно проверить через `isNarrationEnabled()` или `isNarrationEnabled(feature)`.

## 4. Проверьте аддон в игре

1. Соберите проект аддона командой `./gradlew build` или `.\gradlew.bat build` на Windows. Установите основной JAR из `build/libs` вместе с Minecraft Availability и целевым модом в один клиентский профиль Fabric.
2. Откройте целевой экран. Проверьте чтение по `Ctrl+Alt+R`, обход подписей по Tab, изменение размера окна и повторное открытие того же экрана.
3. Проверьте реакции на выключение общей озвучки и настройки, связанной с вашим расширением. Для предметов проверьте режим подробных подсказок.
4. При ошибке посмотрите `logs/latest.log`. Minecraft Availability указывает ID аддона. Если поставщик падает во время работы, мод отключает этот поставщик до перезапуска клиента.

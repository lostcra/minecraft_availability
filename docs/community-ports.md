# Как сделать порт Minecraft Availability для другой версии Minecraft

Основные сборки развиваются на Fabric для Minecraft 26.3 и 1.16.5. Для других версий начните с общего API. Снятые с поддержки порты доступны в истории Git как примеры. [Исторический коммит](https://github.com/lostcra/minecraft_availability/tree/b4a874c/ports) · [Таблица совместимости](minecraft-compatibility.md)

## Подключение API

Скачайте артефакт `minecraft-availability-port-api` в GitHub Actions либо соберите его из корня репозитория на JDK 17. Полученный JAR рассчитан на Java 8. [Сборки в GitHub Actions](https://github.com/lostcra/minecraft_availability/actions/workflows/development-builds.yml?query=branch%3Acodex%2Fdev)

```sh
gradle -p ports/api build
```

Файл появится в `ports/api/build/libs`. Добавьте его к зависимостям вашего порта. При упаковке включите библиотеку в мод или подключите её как библиотеку загрузчика. Если собираете порт в этом репозитории, можно подключить исходники напрямую, как это делает сборка 1.16.5.

| Класс | Для чего нужен |
| --- | --- |
| `api.port.NarrationProviders` | Хранит поставщиков текста экрана, меток фокуса и описаний предметов. Выдаёт результат в типах целевой игры, передаёт поставщику копию стопки и отключает поставщика после исключения. |
| `api.NarrationFeature` | Набор категорий озвучивания для настроек и аддонов. |
| `navigation.SlotNavigation` | Находит соседний слот по стрелкам. Передайте список и функции получения координат. |
| `tts.SpeechTextProcessor` | Преобразует эмодзи, пунктуацию и отдельные символы в текст для синтезатора. |

## Связь с игрой

Создайте один реестр на клиент. Пример использует имена типов из современных Mojang mappings. Подставьте эквивалентные типы из маппингов вашей версии. `ScreenLabel` здесь представляет метку с текстом и координатами, которую рисует и обрабатывает ваш порт.

```java
NarrationProviders<Screen, Item, ItemStack, Component, ScreenLabel> providers =
    new NarrationProviders<>(ItemStack::copy, (modId, error) ->
        logger.error("Accessibility provider failed for " + modId, error));

providers.register("example_port", addon ->
    addon.screenNarration(MyScreen.class, MyScreen::statusText));
```

В обработчике открытия экрана или команды чтения объедините заголовок с `providers.screenNarration(screen)` и передайте текст синтезатору порта. После инициализации или изменения размеров экрана создайте фокусируемые элементы по `providers.screenLabels(screen)`. Добавьте `providers.itemNarration(stack.getItem(), stack)` к подробному описанию предмета. Вызывайте методы реестра в клиентском потоке.

Обработчики клавиш, методы игрового GUI и синтезатор реализуются через API целевой версии и загрузчика. Для поддержки существующих Fabric-аддонов ваш порт может предоставить реализацию `AccessibilityApi` и загрузить точку входа `mcaccessibility:accessibility_v1`. Аддон нужно собрать для целевой версии игры. Реализацию можно посмотреть в порте 1.16.5. [Контракт аддонов](addon-api.md)

Проверьте запуск в отдельном профиле, клавиатурный фокус, чтение чата и слотов, смену размера окна и загрузку аддонов. В своём репозитории укажите версию Minecraft, загрузчик, Java и функции, которые вы проверили.

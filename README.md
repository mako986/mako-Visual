# mako Visual

Клиентский мод на визуалы **mako Visual** для **Minecraft 26.2** (Fabric, Java 25, Gradle + Mixin).  
Написан с нуля: только Minecraft, Fabric API, LWJGL/OpenGL, Gson из состава Minecraft и стандартные Java-классы. Сторонние UI-фреймворки, чит-базы и готовые визуалы не используются.

## Что внутри

- **Главное меню** — `MakoTitleScreen`: слева вертикальный стек синих кнопок с градиентом, рамками, hover/focus/pressed/disabled-состояниями; справа — информационный блок с оригинальным текстом mako Launcher (орфография и пунктуация сохранены дословно, 408 символов). Сохранены Singleplayer, Multiplayer, Realms, Options, Quit, Language, Accessibility, Credits и демо-режим. Верстка адаптируется под `guiScale` и размер окна: компактный и широкий варианты, перенос строк, автоуменьшение текста при нехватке места.
- **Экран загрузки** — `LevelLoadingPainter` + `LevelLoadingScreenMixin`: минималистичный синий экран с сеткой, брендом, прогресс-баром, процентом и индикатором без числового прогресса. Тик и закрытие ванильного `LevelLoadingScreen` не изменяются.
- **ClickGUI / HUD-оверлей** — `ClickGuiScreen` (открывается по `Right Shift`, `GLFW_KEY_RIGHT_SHIFT = 344`). Экран не ставит одиночную игру на паузу, показывает размытый фон, список модулей, настройки, прокрутку и перепривязку клавиши/комбинации прямо внутри меню. В игре также есть компактный HUD-индикатор `mako Visual` (отключается в карточке клавиши).
- **Модули**:
  - `China Hat` (`china_hat`) — конусная шляпа над живыми сущностями: два цвета, градиент, радиус, высота, прозрачность, показ от 1-го лица, режим «только игроки», число сегментов.
  - `Trails` (`trails`) — шлейф за игроком: кольцевой буфер на 256 точек с `System.nanoTime()`-таймстампами и TTL, интерполированная голова ленты, градиент, прозрачность, длина (сек), ширина, яркое ядро.
  - `Hitbox` (`hitbox`) — собственные хитбоксы (независимо от F3+B): режимы `ALL` / `PLAYERS` / `ENEMIES`, толщина линий, отдельные цвета игроков/врагов/остальных, заливка с прозрачностью, линия взгляда.
  - `AutoSprint` (`auto_sprint`) — спринт только при движении вперёд; не срабатывает при использовании/еде, низком голоде, замедлении, ослеплении, приседе и езде; при выключении сбрасывает спринт.
  - `FullBright` (`fullbright`) — максимальная яркость мира через переопределение lightmap render state; HUD/текст и `options.gamma()` не изменяются, при выключении возвращается исходная яркость.
  - `CustomCrosshair` (`custom_crosshair`) — свой прицел: стиль (`CROSS`, `DOT`, `CROSS_DOT`, `DIAGONAL`), размер, толщина, зазор, цвет; заменяет ванильный прицел только при включённом модуле и видимом HUD.
  - `Zoom` (`zoom`) — плавное приближение камеры по бинду (режим `HOLD`/`TOGGLE`, клавиша по умолчанию `C`), кратность, плавность, опциональный множитель чувствительности; FOV возвращается строго к исходному.
- **Конфиг** — `config/mako-visual.json` (в dev-запуске: `run/config/mako-visual.json`), создаётся автоматически при первом запуске. Пример свежего файла: [`config-example/mako-visual.json`](config-example/mako-visual.json).

## Требования

| Компонент | Версия |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.161.2+26.2 |
| Fabric Loom | 1.20.2 |
| Gradle Wrapper | 9.9.4 |
| Java | 25 (сборка и запуск; `--release 25`) |

Minecraft 26.2 поставляется без обфускации, с официальными именами. Поэтому в `build.gradle` нет строки `mappings`: Loom использует официальные имена напрямую, Yarn/Intermediary для 26.2 не нужны.

## Сборка

Windows (PowerShell / cmd):

```powershell
.\gradlew.bat build
```

Linux / macOS:

```bash
./gradlew build
```

Готовый мод: `build/libs/mako-visual-1.0.0.jar` (и `mako-visual-1.0.0-sources.jar`).

Запуск dev-клиента:

```powershell
.\gradlew.bat runClient
```

Для установки в обычный лаунчер положите `mako-visual-1.0.0.jar` и `fabric-api-0.161.2+26.2.jar` в папку `mods` профиля Fabric 26.2.

## Как проверить

1. Запустите игру. В главном меню должны быть надпись `mako Visual`, синие кнопки слева и текст mako Launcher справа.
2. Нажмите `Right Shift` — откроется меню `mako Visual`. Внизу слева в карточке «КЛАВИША МЕНЮ» отображается `Right Shift`.
3. Нажмите «изменить», затем нужную клавишу или комбинацию (например, `Ctrl + K`). `Esc` отменяет захват, `Backspace`/`Delete` возвращает `Right Shift`.
4. Закройте и снова откройте меню новой комбинацией. Перезапустите игру — комбинация и состояния модулей должны сохраниться.
5. Включите модули, войдите в мир (удобно в творческом режиме):
   - `China Hat` — шляпы над мобами/игроками (и над собой в третьем лице; «Показывать от 1-го лица» включает собственную шляпу в первом лице);
   - `Trails` — при движении за игроком остаётся плавная лента с ярким ядром;
   - `Hitbox` — цветные объёмные хитбоксы; переключите режим и заливку в настройках.
6. Откройте `config/mako-visual.json` и проверьте:
   - `"displayName": "mako Visual"`;
   - `"openKey"` содержит `"key": 344`, `"modifiers": 0` по умолчанию;
   - `"modules"` содержит `china_hat`, `trails`, `hitbox` с `enabled` и `settings`.
7. Испортите JSON намеренно (например, уберите запятую) и запустите игру: мод создаст `mako-visual.json.broken-YYYYMMDD-HHMMSS`, загрузит значения по умолчанию и запишет новый корректный конфиг. Некорректное значение отдельной настройки сбрасывается только для неё, остальные сохраняются.

### Формат конфига

```json
{
  "displayName": "mako Visual",
  "modId": "mako-visual",
  "configVersion": 1,
  "openKey": { "key": 344, "modifiers": 0, "display": "Right Shift" },
  "hudEnabled": true,
  "modules": {
    "china_hat": { "enabled": false, "settings": { "...": "..." } }
  }
}
```

- `openKey.modifiers` — битовая маска: `1` Shift, `2` Ctrl, `4` Alt, `8` Super. Собственный модификатор клавиши (например, Shift для `Right Shift`) не учитывается.
- Цвета хранятся как `#RRGGBB`.
- `hudEnabled` — глобальный переключатель HUD-индикатора.
- Неизвестные модули и настройки игнорируются; отсутствующие поля получают значения по умолчанию.

## Архитектура и добавление своих визуалов

```
src/client/java/ru/mako/visual/
├── MakoVisual.java                 # MOD_ID, MOD_NAME, LOGGER, version()
├── client/MakoVisualClient.java    # entrypoint: регистрация модулей, хуки, HUD
├── config/                         # ConfigManager, KeyCombo
├── module/
│   ├── Module.java                 # базовый класс (onEnable/onDisable/onClientTick/onWorldRender)
│   ├── ModuleManager.java          # реестр и диспетчер
│   ├── ModuleCategory.java
│   ├── setting/                    # Setting, Boolean/Number/Int/Color/Enum/Key
│   └── impl/                       # ChinaHat, Trails, Hitbox, AutoSprint, FullBright, CustomCrosshair, Zoom
├── render/                         # UiPainter (2D-примитивы), BlueButton
├── screen/                         # MakoTitleScreen, ClickGuiScreen, MakoLoadingPainter
├── hud/                            # MakoHudElement, CustomCrosshairElement
└── mixin/                          # Gui, KeyboardHandler, LevelLoadingScreen, Camera, Lightmap, MouseHandler
```

Чтобы добавить визуал:

```java
public final class MyModule extends Module {
    private final BooleanSetting glow = this.addSetting(new BooleanSetting("glow", "Свечение", true));

    public MyModule() {
        super("my_module", "My Module", "Описание для ClickGUI.", ModuleCategory.VISUALS);
    }

    @Override
    public void onWorldRender(LevelRenderContext context) {
        // camera-relative custom geometry через context.submitNodeCollector()
    }
}
```

Зарегистрируйте его в `MakoVisualClient.onInitializeClient()`:

```java
modules.register(new MyModule());
```

После этого модуль автоматически появляется в ClickGUI со своими настройками, сохраняется в `mako-visual.json`, получает тик и рендер-хуки. Для нового типа настройки достаточно наследника `Setting<T>` и ветки отрисовки в `ClickGuiScreen`.

## API Minecraft 26.2 и что сверять при обновлении

Проект собран и проверен запуском на реальном Minecraft 26.2 через Loom 1.20.2; все используемые имена взяты из декомпилированных исходников 26.2, несуществующие API не применяются. В 26.2 важно учитывать:

- Экранный рендер: вместо старого `GuiGraphics`/`DrawContext` используется `GuiGraphicsExtractor` с `extractRenderState(...)`, `pose()` (`Matrix3x2fStack`), `fill/fillGradient`, `enableScissor/disableScissor`, `text/centeredText`.
- Смена экрана: `minecraft.gui.setScreen(...)`; `Screen.extractBackground` и `extractRenderState` разделены.
- Мировой рендер: вместо `WorldRenderEvents` — `LevelRenderEvents.COLLECT_SUBMITS`; контекст даёт `poseStack()`, `submitNodeCollector()`, `levelState().cameraRenderState`. Геометрия передаётся в камеро-относительных координатах.
- Пользовательская геометрия: `SubmitNodeCollector#submitCustomGeometry` + `RenderTypes.debugTriangleFan()` (шляпа) и `RenderTypes.debugQuads()` (лента). Хитбоксы используют `DrawableGizmoPrimitives`, `CuboidGizmo`, `GizmoStyle` и `submitGizmoPrimitives` (толстые линии с настраиваемой шириной).
- HUD: `HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, ...)`; новый HUD наследует скрытие по F1. `Options.hideGui` в 26.2 отсутствует — используется `minecraft.gui.hud.isHidden()`.

**Места, обязательные к сверке с новыми Loom mappings/исходниками при обновлении Minecraft** (помечены и в Javadoc миксинов):

| Файл | Цель | Что проверять |
|---|---|---|
| `mixin/GuiMixin.java` | `Gui#setScreen(Screen)` | сигнатура, наличие перегрузок, `@ModifyVariable(argsOnly = true)` |
| `mixin/KeyboardHandlerMixin.java` | `KeyboardHandler#keyPress(long, int, KeyEvent)` | имя приватного метода, поля `KeyEvent#key()/modifiers()`, константы GLFW |
| `mixin/LevelLoadingScreenMixin.java` | `LevelLoadingScreen#extractBackground/extractRenderState`, shadow-поля `loadTracker`, `smoothedProgress`, `lastNarration` | имена полей/методов и геттеров `LevelLoadTracker#hasProgress()` |

Дополнительно при обновлении стоит перепроверить: `RenderTypes.debugTriangleFan/debugQuads`, `DrawableGizmoPrimitives`, `GizmoStyle`, `LevelRenderEvents.COLLECT_SUBMITS`, `HudElementRegistry.attachElementAfter`, `GuiGraphicsExtractor` и `Identifier.fromNamespaceAndPath`. Если сигнатуры изменились, правки локализованы в этих местах; логика модулей и конфига от версии рендер-API не зависит.

## Примечания

- В dev-среде `runClient` создаёт `run/config/mako-visual.json`; в обычной установке файл лежит в `<gameDir>/config/mako-visual.json`.
- HUD-индикатор скрывается при открытом чате/меню, при F1 и при включённом F3, чтобы не перекрывать отладочный текст.
- «Враги» в `Hitbox`: враждебные мобы (`Enemy`), нейтральные мобы, нацелившиеся на игрока, и игроки, не являющиеся союзниками по команде.
- Лицензия: MIT (см. `LICENSE`).

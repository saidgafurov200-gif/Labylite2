# LabyLite (Fabric, Minecraft 26.2)

Клиентский мод в стиле LabyMod 4.

## Что есть
- HUD-виджеты: FPS, Ping, CPS, XYZ, направление, скорость, статус спринта, часы, RAM, дни в мире, IP, игроков онлайн, Keystrokes (WASD/ЛКМ/ПКМ/пробел), Armor HUD
- Редактор HUD: перетаскивание мышкой
- Настройки: Right Shift (плашки, тень, радужный текст, масштаб, вкл/выкл каждого виджета)
- Новое главное меню (логотип, кнопки, частицы, фон берётся из твоего рп: panorama_overlay.png)
- Авто-спринт, фуллбрайт
- Конфиг: config/labylite.json

## Сборка
Нужны Java 25 и интернет.
1. Проще всего: сгенерируй шаблон на https://fabricmc.net/develop/template (Minecraft 26.2), скопируй из этого архива папку `src/` поверх шаблона и `gradle.properties`/`build.gradle`, если нужно.
2. Либо в этой папке: `gradle wrapper --gradle-version 9.5.1`, потом `./gradlew build`
3. Jar: `build/libs/labylite-1.0.0.jar` -> в `.minecraft/mods` вместе с Fabric API 26.2.

## Если не компилируется
Все обращения к рисованию собраны в `Gfx.java`. Остальные места, где API 26.2 мог отличаться:
`KeyMappingHelper` (импорт), `mouseClicked(MouseButtonEvent...)`, `Minecraft.getFps()`.
Пришли лог ошибки - поправлю.

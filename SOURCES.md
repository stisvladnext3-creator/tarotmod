# Источники и оформление

- Классическая колода: https://www.usgamesinc.com/tarot-and-inspiration/all-products/rider-waite-tarot-card-deck.html — подтверждает состав колоды 78 карт и авторство Pamela Colman Smith. Изображения современных коммерческих изданий с этой страницы не копировались.
- Набор исторических иллюстраций Pam-A (78 файлов): https://commons.wikimedia.org/wiki/Category:Rider-Waite-Smith_tarot_deck_(TaionWC)
- Пример карточки с авторством и статусом public domain: https://commons.wikimedia.org/wiki/File:RWS_Tarot_00_Fool.jpg
- Пофайловые ссылки, авторство и лицензии: ART_CREDITS.json. При импорте у всех 78 файлов проверена метка Public domain. Использованы уменьшенные версии исторических иллюстраций целиком, с оригинальными заголовками; русские названия добавлены интерфейсом игры.
- Первичный исторический текст: Arthur Edward Waite, The Pictorial Key to the Tarot: https://sacred-texts.com/book/the-pictorial-key-to-the-tarot . Символика служит темой; игровые бонусы и расклады придуманы для мода и не являются историческими правилами Таро.
- NeoForge 1.21.1: https://docs.neoforged.net/docs/1.21.1/gettingstarted/
- JEI для 1.21/1.21.1: https://github.com/mezz/JustEnoughItems/wiki/Getting-Started-%5BMinecraft-1.21-and-1.21.1%5D

Сукно стола создано встроенным image_gen. Исходный файл сохранён как art-source/table-cloth-generated.png; производственная текстура уменьшена до 256×256. Модель стола, геометрия свечей, предметов и черепа созданы кодом. Ванильные текстуры дерева, золота, свечей и скелета используются через ссылки Minecraft и не включены отдельными копиями в мод.

Промпт сукна:
“Flat square alchemical tarot table cloth, orthographic top view, dark aubergine woven velvet, thin antique-gold embroidered double border, gold corner stars, central celestial sigil with crescent moon and eight-point star, three small card-position outlines along the bottom third, restrained moss-teal/lavender accents, pixel-art game texture, no objects, perspective, letters, numbers or watermark.”

Исходный код — MIT; исторические иллюстрации — общественное достояние. Мод не является официальным продуктом Mojang, Microsoft или U.S. Games Systems.


## Материалы и реализация 1.2.0

- `art-source/voodoo-burlap-generated.png` — новый материал мешковины, создан встроенной генерацией изображений OpenAI, уменьшен до 32×32 в `textures/block/voodoo_burlap.png`. Полный запрос и способ использования записаны в `art-source/voodoo-art-credit.json`.
- Тела кукол, швы, игла атакующей версии, подставка и благовония — нативные JSON-модели Minecraft. Головы используют ссылки на текстуры Minecraft, установленные у игрока. Эти пиксели Minecraft в архив не копировались. Положения UV сверены с ванильными моделями версии 1.21.1.
- Дым: встроенные `CAMPFIRE_COSY_SMOKE` и `SMALL_FLAME`. Дополнительных библиотек визуальных эффектов нет.
- Кукла сохраняется через NeoForge AttachmentType с codec ItemStack и синхронизацией на клиентов. Собственный payload передаёт только запрос открытия пояса/активации; цель, расстояние, вид моба, стоимость и откат проверяет сервер.
- Источники API: https://docs.neoforged.net/docs/1.21.1/datastorage/attachments/ и https://docs.neoforged.net/docs/1.21.1/networking/payload/ ; непосредственные исходники NeoForge 21.1.262 и Minecraft 1.21.1 из среды ModDev. У версии NeoForge 21.1.262 доступна автоматическая синхронизация вложений через AttachmentType.Builder.sync.
- `libs/jei-1.21.1-common-api-19.64.0.455.jar` — официальный API JEI для компиляции. MIT, Copyright (c) 2014-2015 mezz. Полный текст лицензии: `libs/JEI-LICENSE.txt`. Источник: https://github.com/mezz/JustEnoughItems ; Maven: https://maven.blamejared.com/mezz/jei/jei-1.21.1-common-api/19.64.0.455/ . Этот JAR не вшит в устанавливаемый мод.

## Материалы и реализация 1.3.0

- Три оригинальных albedo созданы встроенным генератором изображений OpenAI: каменная пентаграмма, ткань столика и каменная соль. Исходники сохранены в `art-source/rituals/`, описание и полные запросы — в `art-source/ritual-art-credit.json`. Для игровых ресурсов изображения уменьшены до 96×96 (площадка, девять плиток 32×32), 64×64 (ткань) и 32×32 (руда).
- Геометрия площадки, стойки, столика, туши, свитков, ножа и шприца — оригинальные нативные JSON-модели Minecraft. Ванильные материалы и текстура свиньи используются через ссылки на ресурсы установленной игры, без копирования её изображений в мод. Дополнительный загрузчик моделей не требуется.
- Ритуал хранится в Overworld SavedData, синхронизируется собственным payload сервер → клиент и изменяет время только на сервере. Первичные источники API: https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata/ , исходники Minecraft 1.21.1 / NeoForge 21.1.262 (`DimensionDataStorage`, `LevelTickEvent`, `RenderLevelStageEvent`, `ViewportEvent`, `RegisterPayloadHandlersEvent`).
- Кровавое небо — градиентный купол с оригинальной геометрией и цветовой анимацией; фон мира рисуется до непрозрачных блоков. Это не шейдерпак.
- Тексты заговоров, название обряда, правила соли и игровые эффекты придуманы для мода.


## Native visual models — 1.4.0

New icons and albedos: OpenAI ImageGen, original generations and prompts in `art-source/visual-1.4.0-generations.json`. Native OBJ geometry and material libraries: original Arcana Tarot project code in `tools/native_visuals.py`. Mechanical texture preparation: `tools/visual_textures.py`.

NeoForge 1.21.1 model APIs and built-in loaders: https://docs.neoforged.net/docs/1.21.1/resources/client/models/modelloaders/ (OBJ and separate transforms). Implementation verified against the official NeoForge 21.1.262 source JAR.


## Corrections and sprites — 1.4.1

Original knife, spirit seal and cubic carcass icon generated with OpenAI ImageGen. Prompts and source art: `art-source/visual-1.4.1-generations.json`, `art-source/visual-1.4.1/`. Knife based on the user-provided carved amethyst reference. Shared generated item sprite in GUI and hand; no dedicated knife mesh.

The seal is an original game prop bearing a Wiccan pentacle (five-pointed star in a circle), not a claimed reproduction of a historical artifact. Symbol verified against official Emblem 37: https://www.cem.va.gov/cem/hmm/emblems.asp .

Cubic pig uses the built-in Minecraft pig material already provided by the vanilla atlas; no separate Minecraft texture is redistributed. Visible first-person arms use the actual PlayerRenderer model parts and player skin. Coordinate transforms follow the official 1.21.1 ItemInHandRenderer, with explicit model grip points. Two-pass syringe rendering uses the official NeoForge 21.1.262 composite model loader; opaque contents precede glass.

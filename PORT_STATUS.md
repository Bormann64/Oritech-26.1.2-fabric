# Oritech → Fabric 26.1.2 — контрольная точка


> **Последняя контрольная точка — Transparent Item Pipe visual transport, проверено Actions #50752835531 (21.12.2026):**  
> **Фактический code HEAD:** `d939fb4f68aa7f595728570b89fc408fb5e2de5c` в `fabric-port/mc-26.1.2-recipes`. В этом вертикальном срезе реализованы и проверены server-authoritative visual transfer payload после успешного Item Pipe transaction commit, передача item stack и compressed route path клиенту, client-side timed interpolation и рендер движущегося предмета. Для соответствия исходному визуальному поведению непрозрачные сегменты тестовой трассы заменены transparent pipe variants; клиентская сцена использует реальную передачу по сети и настоящий рендер Minecraft, не мок-рендер.  
> **Кодовые коммиты:** `3d7a7a76db92bde039fcbbb0f88b035fedaf9623` добавил transparent-only route и client animation scene; `636c8669a8fc90f48edf8452eeeae0570a950667` удалил ошибочную попытку использовать NeoForge-only `getRenderBoundingBox/AABB.INFINITE` и оставил корректный Fabric renderer contract `shouldRenderOffScreen() = true`; `39c783759b7b631e06125ed77ce7cd58172249b0` изменил интервалы кадров на 6/9/12/15; `d939fb4f68aa7f595728570b89fc408fb5e2de5c` окончательно настроил четыре последовательных кадра на 6/8/10/12 тиках.  
> **CI:** Actions [#50752835531](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50752835531) завершился **success** для точного HEAD `d939fb4`. Build job `156613462706`: `BUILD SUCCESSFUL in 52s`, `93 GAME TESTS COMPLETE IN 3.058 s`, **93/93 required GameTests passed**. Client job `156614120933`: настоящий `runClientGameTest`, production-remapped client smoke test, Xvfb/Mesa renderer verification, screenshot verification и upload — все steps **success**.  
> **Renderer:** `llvmpipe (LLVM 22.1.2, 256 bits)`, Mesa 26.2.4, OpenGL 4.6; это подтверждение программного рендеринга на Linux runner, не тест реальной GPU и не гарантия полной идентичности аппаратному рендеру.  
> **Визуальные кадры проверены вручную:** artifact `oritech-fabric-client-visual`, ID `17416529128`, 16,311,054 bytes, SHA-256 `6729ab4ead9734e6f58f6959d97358559d104009789ea1ea75d45a704f74a011`. В наборе четыре PNG 854×480: `oritech-item-pipe-transparent-transport-frame-1.png` … `frame-4.png`, снятые через 6/8/10/12 ticks. Все четыре изображения были скачаны, открыты и визуально проверены в одной последовательности: предмет последовательно смещается слева направо по прозрачному маршруту; финальный кадр оставляет его видимым у входа в принимающий контейнер до доставки. Предыдущие прогоны выявили и устранили слишком поздние timestamps, скрывавшие item внутри opaque barrel.  
> **Сопоставление с NeoForge:** проверены оригинальные `ItemPipeTransferRenderer` и `ItemPipeInterfaceEntity`, включая route traversal, duration formula, render offset и исходный packet lifecycle; Fabric сохраняет общую механику и собственный Fabric renderer/network transport. Прямой pixel-level side-by-side с отдельно запущенным NeoForge client screenshot для этого этапа не получен, поэтому пиксельная идентичность не заявляется.  
> **Ограничения:** headless workflow не проверяет вывод звука через физическое аудиоустройство. Программный renderer не заменяет GPU-specific проверку.  
> **Следующий этап:** аудит и перенос полного поведения Color Cartridge из `src/main/java/rearth/oritech/item/other/ColorCartridgeItem.java` в `src/fabric/java/rearth/oritech/fabric/FabricColorCartridgeItem.java`: оригинальное определение controller target, окраска connected multiblock cores, machine frames и paintable addons через `MachineAddonController`, `MultiblockMachineController` и `FrameInteractionBlockEntity`; сначала определить, какие controller/frame связи уже доступны в Fabric и какие отсутствуют. Не ограничиваться окраской только clicked block. Сверить также original PaintableMachineAddonBlock, PaintableBlock и текущие Fabric registrations/resources; добавить server/client tests и color propagation visual coverage.  
>
> **Обновление Big Solar Panel visual coverage — проверено Actions #461 (21.12.2026):**  
> **Проверенный кодовый HEAD:** `0c5cc5bdc7a3044212aaa21040d92da396c22213` в `fabric-port/mc-26.1.2-recipes`. Основные этапы: `4ec9daa` добавил реальные Client GameTests для packaged/daylight/folded; `8998385` сделал три PNG обязательными в CI; `5fa1621` перевёл настройку мирового времени на vanilla-команды 26.1.2 `time set 6000` / `time set 18000`; `0c5cc5b` зафиксировал группу `curse.maven` исключительно за CurseMaven, убрав некорректный fallback на Maven Central.  
> **CI:** Actions [#461](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50738043470) завершился **success**. Build job `156566643611` успешен; серверный GameTest log: `93 GAME TESTS COMPLETE IN 4.938 s`, `All 93 required tests passed`. Client job `156567335512` успешен: actual `runClientGameTest`, production-remapped client smoke test, Xvfb/Mesa `llvmpipe` check и screenshot verification завершились success.  
> **Скриншоты проверены вручную:** артефакт `oritech-fabric-client-visual`, ID `17411188678`, размер 13,247,854 bytes, SHA-256 `c812746c6a3d67b48309a7103fc64ab6193ee060d913c1f82108e9fd19e4876f`. В нём 33 PNG, все 854×480. Big Solar Panel: `oritech-big-solar-panel-packaged.png` (333,215 bytes; SHA-256 `ceec5e424fc7369f92a5b6cabff667a434fbcee62aaa4bc0a661b284f94b3fed`), `oritech-big-solar-panel-daylight.png` (315,143 bytes; SHA-256 `5e11215ec3e555d5236a4b11b582abef1ed9f0f7582d98938f10ff521e9bdd9a`), `oritech-big-solar-panel-folded.png` (208,095 bytes; SHA-256 `876a3da6c50a777580570fd84368758962b43c70d3341e68b9ada7e3685cc12f`). При визуальной инспекции packaged отображается компактным сложенным блоком; daylight — с разложенной горизонтальной солнечной панелью; night — с убранной панелью. В двух assembled кадрах видна vanilla selection outline для блока под прицелом (это подсветка выбранного блока, не часть модели); при улучшении визуального стенда лучше уводить прицел с multiblock core.  
> **Рендерер:** `llvmpipe (LLVM 22.1.2, 256 bits)`, Mesa 26.2.4, OpenGL 4.6. Серверная диагностика `oritech-fabric-gametest-diagnostics` ID `17410579121`, build artifact `oritech-fabric-build` ID `17411785051`.  
> **Сверка с NeoForge reference:** проверены оригинальные `BigSolarPanelBlock` / `BigSolarPanelEntity`, 15 `CORE_POSITIONS`, условия переходов controller и оригинальные `big_solar_panel.geo.json` / `big_solar_panel.animation.json`; Fabric renderer использует общий исходный geo/texture/animation ресурсный набор. Fabric runtime теперь подтверждает все три состояния. Отдельный запущенный NeoForge client screenshot для попиксельного side-by-side сравнения в этом этапе не получен, поэтому pixel-level parity с NeoForge не заявляется.  
> **Статус этапа:** Fabric client runtime и обязательные визуальные артефакты проверены; Big Solar Panel folded/daylight transitions подтверждены. Остаётся улучшить ракурс (убрать selection outline) и при наличии отдельного NeoForge runtime capture выполнить прямое сравнение. Следующий запланированный вертикальный срез — анимация перемещения предметов внутри Transparent Item Pipe: серверное событие после commit, путь через сеть, client payload/renderer и Client GameTest screenshot.

**Снимок состояния:** 21 декабря 2026 г. (Actions #50752835531, визуальные кадры открыты и инспектированы вручную)  
**Репозиторий:** https://github.com/Bormann64/Oritech-26.1.2-fabric  
**Рабочая ветка:** `fabric-port/mc-26.1.2-recipes`  
**Последний зелёный кодовый HEAD:** `d939fb4f68aa7f595728570b89fc408fb5e2de5c`. Build + server GameTests и оба client job подтверждены Actions [#50752835531](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50752835531). Сервер: 93/93 required tests passed; Client: actual Fabric `runClientGameTest`, production-remapped smoke test, Xvfb/Mesa/llvmpipe, screenshot verification и artifact upload — success.  
**Последний visual artifact:** `oritech-fabric-client-visual` ID `17416529128`, 16,311,054 bytes, SHA-256 `6729ab4ead9734e6f58f6959d97358559d104009789ea1ea75d45a704f74a011`; четыре Item Pipe animation PNG 854×480 проверены вручную.  
**Предыдущая зелёная точка:** HEAD `95985df89aceef1e43fcf97e37732ff725bc835e`, Actions #455 success: 93/93 server GameTests, actual client GameTest, production client smoke test и 30 визуальных PNG, включая Smart Splitter color/side matrix.  
**Важная история CI:** Actions #50750951354 завершился failure при первой попытке скопировать NeoForge-only `getRenderBoundingBox/AABB.INFINITE` в Fabric renderer; compiler подтвердил несовместимость API 26.1.2. В следующем commit этот override удалён: Fabric renderer уже реализует `shouldRenderOffScreen() = true`, что является доступным контрактом отключения frustum culling в этой версии. Исправленный code HEAD прошёл #507512 и последующие #507519/#507528.  
**Важно:** этот документ обновляется отдельным documentation-only commit; workflow не запускается на Markdown-only изменения. При продолжении сначала проверь фактический HEAD и последний Actions run.

## 1. Сборка и автоматические игровые тесты

GitHub Actions workflow: [Fabric build](https://github.com/Bormann64/Oritech-26.1.2-fabric/blob/fabric-port/mc-26.1.2-recipes/.github/workflows/build.yml).

Последний проверенный запуск: [Actions run #455 — 50697325051](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50697325051), commit `95985df89aceef1e43fcf97e37732ff725bc835e`. [Actions #453](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50696576532) отдельно подтвердил 91/91 GameTests и исправленные ракурсы четырёх Smart Splitter сторон; #455 добавил две integration-проверки и сохранил зелёный client pipeline.

Результат:
- workflow завершился со статусом **success**; выполнялась команда `./gradlew build --stacktrace`, лог содержит `BUILD SUCCESSFUL in 1m 9s`;
- production Java, клиентская часть и GameTest source set скомпилированы;
- серверный GameTest сообщил: **`82 GAME TESTS COMPLETE IN 3.192 s`** и **`All 82 required tests passed`**;
- в этом запуске больше нет предупреждений `Found mismatched block entity`: обычные pipe segments теперь действительно обычные `Block`, а BlockEntity создают только interface variants;
- Wrench зарегистрирован как `oritech:wrench`, singleton item со стандартным Fabric Tool component; mining rule охватывает 12 зарегистрированных блоков Energy Pipe/SuperConductor, Item Pipe/Item Pipe Duct и Fluid Pipe/Fluid Pipe Duct со speed 25;
- Общий контракт `PipeWrenchable` и ray helper `PipeWrenching` теперь используют Energy Pipe/SuperConductor, Item Pipe и Fluid Pipe. Wrench выбирает плечо по активной геометрии, переключает выбранную сторону, умеет обрабатывать соседний блок, Shift-разбирать трубы, применять cooldown 8 тиков и воспроизводить зарегистрированный `oritech:wrench_turn` на серверном interaction path;
- обычные Energy Pipe и SuperConductor сегменты/duct не реализуют `EntityBlock`; только `energy_pipe_connection` и `superconductor_connection` создают энергетический BlockEntity и ticker. Это соответствует разделению узлов сети и machine-facing interfaces;
- переключение сторон проверено для нескольких машинных портов, включая переход interface → segment после отключения последнего machine endpoint и обратное восстановление interface; отдельный GameTest проверяет disconnect/reconnect двух pipe segments и синхронизацию их противоположных сторон;
- SuperConductor Wrench не может соединить SuperConductor с обычным Energy Pipe; отключение machine side переводит его в собственный segment без буфера;
- runtime network cache остаётся transient и сбрасывается обработчиками chunk load/unload. Помимо прежнего теста прямой диспетчеризации callbacks, новый GameTest снимает force-load ticket с удалённого чанка и ожидает реальные `ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD` и `BLOCK_ENTITY_LOAD` для pipe interface. После повторной загрузки проверяются сохранённые 2 345 FE, новый network snapshot, endpoint count и разрешение живого sided storage. Тест не требует новой Java-инстанции BlockEntity: chunk manager вправе повторно использовать объект, поэтому он подтверждает фактические unload/load lifecycle events и восстановление доступного состояния, но не отдельную десериализацию нового BE из диска;
- Item Pipe Wrench: настоящий `Item.useOn` через mock ServerPlayer отключает и повторно подключает inventory endpoint, проверяет изменение cached targets и выпадение Item Pipe. Отдельный сценарий отключает/восстанавливает reciprocal faces двух сегментов и подтверждает разрыв/восстановление cached route;
- Fluid Pipe Wrench: настоящий `Item.useOn` отключает и повторно подключает Pump endpoint, проверяет targets и выпадение Fluid Pipe. Отдельный сценарий проверяет reciprocal faces двух сегментов и разрыв/восстановление маршрута;
- Item Pipe Duct: обычный Wrench click возвращает PASS, Shift-разбор удаляет duct и роняет предмет. Item Pipe и Fluid Pipe Wrench useOn теперь работают через общий `PipeWrenchable` контракт;
- Energy Transmission Pole: зарегистрированы block, item и BlockEntity; BlockState сохраняет facing, assembled и color. Добавлены двухъядерная сборка, двусторонние связи через Target Designator и общий persistent SavedData network с транзакционным Team Reborn EnergyStorage, объединением/разделением компонент и динамическими sided adapters. Подключение к machine cores перенаправляет взаимодействие и энергию в контроллер;
- в логах загрузки #414 остаются не блокирующие запуск partial-port ошибки ресурсов: отсутствующий `oritech:dubious_container`, отсутствующий тег `c:chains` и отсутствующие `c:raw_materials/nickel` / `c:raw_materials/platinum`; тестовый сервер при этом стартовал и все обязательные GameTests прошли. Loot tables Item Pipe, Fluid Pipe и Energy Transmission Pole включены в curated runtime allowlist;
- Client GameTests включены (enableClientGameTests = true) и реально исполняются через Loom runClientGameTest; отдельный runProductionClientGameTest проверяет remapped production-клиент. client-runtime-visual job использует Linux + Xvfb + Mesa/llvmpipe. Actions #442 подтвердил обе команды, проверку llvmpipe и screenshot verification 13 PNG. Остальные рендеры/анимации машин, кабелей, частиц и звук ещё не подтверждены. Серверный GameTest Wrench проверяет настоящий Item.useOn: ray-based выбор плеча, отключение/повторное подключение, 8-tick cooldown, отказ во время cooldown, клик по соседнему блоку и Shift-разбор с дропом; также проверяется регистрация sound event oritech:wrench_turn.

Артефакты Actions #376:
- `oritech-fabric-build`, ID `17376955147`, размер 6 539 919 байт, SHA-256 `20bf77caadf3f347c025107f1d9773f60b4ed91a2721b267c813b09a20bd7926`.
- `oritech-fabric-gametest-diagnostics`, ID `17375912879`, размер 986 589 байт, SHA-256 `fe5951c9f6310b8d0948ae5b638691324d11fc1ade3d0dff2bf8377487b8d3a0`.

Этот контрольный файл обновляется отдельным документационным коммитом поверх проверенного кодового HEAD `51ee37def22f1ff20094a10b2a61fdcccad5c4f5`; он не меняет Java-код или Gradle-конфигурацию.

## 2. Устройство проекта

- `src/fabric/java/rearth/oritech/fabric/` — фактически компилируемая Fabric-реализация.
- `src/gametest/java/rearth/oritech/fabric/gametest/` — отдельный source set серверных GameTests.
- `src/main/java/` — сохранённая оригинальная NeoForge-реализация, оставленная как reference для сверки поведения; корневой `build.gradle` переключает production Java source set на `src/fabric/java`.
- `src/main/resources/` и `src/generated/resources/` — исходные и генерируемые ресурсы с фильтрацией неперенесённого содержимого.

Целевая версия Minecraft — **26.1.2**, Java toolchain — **25**. В build.gradle включены серверные GameTests и Fabric Client GameTests (enableClientGameTests = true); Loom создаёт отдельный clientGameTest run configuration для test source set oritech-gametest.

## 3. Что уже имеет Fabric-реализацию

В `src/fabric/java/rearth/oritech/fabric/` присутствуют реализации и регистрация следующих групп (наличие кода не означает доказанную полную совместимость с оригиналом):

- **Энергия:** Basic Generator, Energy Pipe (segment/interface/duct), отдельный SuperConductor (segment/interface/duct), Energy Transmission Pole с общими persistent energy networks, транзакционной маршрутизацией, sided Team Reborn Energy API adapters, конфигурационными лимитами и Fabric Wrench для управления сторонами энергетических труб.
- **Wrench:** общий Fabric interaction contract для всех уже портированных pipe families; Tool component включает шесть Energy/SuperConductor блоков, три Item Pipe/duct блока и три Fluid Pipe/duct блока.
- **Машины обработки:** Pulverizer, Powered Furnace, Foundry, Assembler, Tree Cutter, Centrifuge, Bedrock Extractor и Fragment Forge.
- **Жидкости:** Fabric fluid tank/API-адаптеры, custom fluids, сегментный Fluid Pipe, выделенный Fluid Pipe Interface с шестью направлениями `CONNECTION` / `EXTRACT`, взаимодействие с жидкостными контейнерами и Wrench для ручного переключения подключённых сторон.
- **Нефтепереработка:** Refinery и Refinery Chamber Modules.
- **Добыча:** Pump и pump trunk.
- **Генерация мира:** resource nodes, oil spring и uranium patch.
- **Логистика предметов:** Item Pipe, framed/transparent variants и интерфейсные соединения, duct, оконный обход больших хранилищ, Pipe Booster/Wrench; Item Filter имеет серверный backend, persistence, 12 ghost slots, три GUI-переключателя, extended-menu open sync, зарегистрированный BlockItem, Machines creative-tab entry и curated loot table. Экран использует исходные текстуры панели, рамок слотов и toggle sprites; настоящий Client GameTest подтверждает начальную синхронизацию и серверное сохранение изменений whitelist/components. Actions #435 и PNG визуально проверены. Smart Splitter отсутствует.

Точный список зарегистрированных блоков, предметов, BlockEntity, жидкостей и рецептов сверять в первую очередь с `OritechFabricContent.java`, `OritechFabricFluids.java`, `OritechFabricWorldgen.java` и соответствующими классами.

## 4. Что подтверждено GameTests

Файл тестов: [OritechFabricGameTests.java](https://github.com/Bormann64/Oritech-26.1.2-fabric/blob/fabric-port/mc-26.1.2-recipes/src/gametest/java/rearth/oritech/fabric/gametest/OritechFabricGameTests.java).

В нём явно объявлены сценарии:
1. Вместимость, смешивание жидкостей и откат транзакции в FabricFluidTank.
2. Создание Pump BlockEntity и ограничение приёма энергии.
3. Передача жидкости из Fluid Pipe в бак Pump.
4. Раздельные входной и выходной порты Refinery.
5. Связь Refinery Chamber с собственным буфером.
6. Сборка девяти ядер многоблочной Refinery.
7. Переработка жидкостного lava-рецепта без предметных входов.
8. Маршрутизация трёх жидких выходов в основную ёмкость и два модуля.
9. Маршрутизация предметов через Item Pipe с соблюдением исходного лимита 8 предметов за цикл и интервала 5 тиков.
10. Переключение шести сторон интерфейсной трубы между `CONNECTION` (1) и `EXTRACT` (2); проверка, что состояние каждой стороны меняется отдельно.
11. Извлечение только с выбранной стороны: обычный вход не забирает предметы, `EXTRACT`-вход забирает, а обычный выходной интерфейс не вытягивает предметы обратно.
12. Планировщик Item Pipe: базовый интервал, idle-порог, рост retry-интервала 10 → 20 → 40 тиков и сброс backoff после успешной передачи.
13. Оконный обход больших инвентарей Item Pipe: проверка 27-слотового сундука, окна по 8 слотов при количестве больше 16, пропуск предметов вне текущего окна, переход по следующим диапазонам, финальный неполный диапазон и wrap-around к началу.
14. Team Reborn Energy Storage у Pipe Booster: sided lookup, вместимость 50 000, лимит вставки 4 000 за операцию и запрет внешнего извлечения.
15. Передача энергии от существующей Oritech Energy Pipe к Booster через `FabricEnergyReceiver`; проверяется приём 4 000 из 8 000 и сохранение остатка в Energy Pipe.
16. Ускорение Item Pipe: ориентация и подключение к интерфейсу позади ускорителя, перенос 64 предметов в boosted mode с интервалом 1 тик, отсутствие расхода энергии при заполненном выходе, списание 32 после успешной доставки, возврат к 8 предметам/5 тикам после исчерпания энергии и восстановление связи после замены BlockEntity. Тест учитывает оконный обход: после неудачи труба должна пройти оставшиеся диапазоны по 8 слотов и вернуться к исходному диапазону.
17. Ускорение Fluid Pipe: подключение Booster к трубе позади блока; полностью заполненный endpoint не вызывает извлечения из источника и не расходует заряд; освобождение ведра позволяет атомарно доставить его напрямую из источника, списав 32 энергии; после исчерпания заряда возвращается лимит 8 100 droplets/tick.
18. Сериализация Pipe Booster: полный BlockEntity NBT round-trip через `saveWithFullMetadata` и `loadStatic`, сохранение заряда 2 375 и clamp загрузочного значения выше максимума к ёмкости 50 000.
19. Fluid Pipe Interface: все шесть сторон независимо переключаются между `CONNECTION` и `EXTRACT`; изменение одной стороны не затрагивает остальные.
20. Серверное извлечение Fluid Pipe: забор выполняется только с выбранной `EXTRACT`-стороны, обычная `CONNECTION`-сторона не используется как источник.
21. Фильтрация Fluid Pipe output endpoints и транзакционный отказ: заполненный обычный выход не принимает жидкость; удалённый интерфейс с `EXTRACT` не становится выходной целью; когда все обычные выходы недоступны, source остаётся нетронутым, а жидкость не помещается в локальный буфер.
22. Fluid Pipe multi-target transfer: один 8 100-droplet budget распределяется между двумя output storage (по 4 050) в общей транзакции.
23. Round-robin Fluid Pipe: последовательные transfer attempts по очереди начинают обход с разных cached targets.
24. Сохранение разных face targets одной машины: два порта одной Refinery (`UP` и `WEST`) остаются разными целями, а заполненный порт не блокирует следующий.
25. Network target cache Fluid Pipe: все сегменты компонента используют один общий snapshot; добавление и удаление соседнего endpoint инвалидируют и перестраивают его.
26. Source-side Fluid Pipe transaction: симуляция объёма ресурса, распределение по нескольким cached targets с частичной ёмкостью, точное извлечение из источника на сумму успешных вставок в той же root transaction; Booster расходуется только после committed delivery.
27. Adversarial rollback Fluid Pipe: test-only source simulates a full extraction and returns half during real extraction; all target inserts and source state must roll back.
28. Adversarial rollback Item Pipe: test-only slotted source supplies two partially available targets, then misreports the second real extraction; both targets and the earlier source extraction must roll back together.
29. Existing machine Energy API adapters: Pump and Pulverizer sided storages accept transactions through Team Reborn Energy API while preserving 1,000 and 256 insertion limits.
30. Energy Pipe network routing: adjacent pipe segments share a single snapshot; two full endpoints reject energy without draining the source, and subsequent partial endpoints are filled in rotated order.
31. Adversarial Energy Pipe rollback: source accepts one target insertion, then misreports a second extraction; all prior target inserts and source changes roll back.
32. Energy Pipe cache invalidation: endpoint addition and removal near any component node rebuilds the snapshot and drops stale targets.
33. Energy Pipe topology through intermediate ordinary segments and full-block duct: both interface endpoints share one snapshot; transit segments and duct have no BlockEntity/buffer.
34. SuperConductor topology and tier isolation: it traverses its own segments/duct, discovers its own endpoints and never merges with physically adjacent ordinary Energy Pipe nodes.
35. Energy Pipe and SuperConductor configured capacity defaults: 25 000 and 4 194 304; SuperConductor interface storage also passes BlockEntity save/load round-trip with its energy buffer retained.
36. Energy Pipe Wrench machine ports: toggles north/south independently, preserves the remaining connected machine face, demotes the final disconnected interface to a plain node block and recreates the interface when a compatible machine face is re-enabled.
37. SuperConductor Wrench tier isolation: toggles its own machine endpoint, rejects the adjacent ordinary Energy Pipe tier and demotes to its own node-only segment when the last machine face is disabled.
38. Wrench registration metadata: singleton item with Fabric Tool component and registered Fabric interaction class.
39. Energy Pipe runtime-cache lifecycle callbacks: direct invocation of registered chunk-unload/chunk-load Fabric callbacks invalidates and rebuilds network snapshots while leaving interface energy untouched. This is callback dispatch coverage, not a physical chunk unload/reload.
40. Energy Pipe Wrench segment reconnection: disconnecting a cable side also disconnects its reciprocal neighbor side; reconnecting restores both directional state values.
44. Item Pipe Wrench: the server `Item.useOn` path ray-selects an inventory face, disconnects it, removes the cached endpoint, reconnects through the adjacent barrel face, restores the target, and Shift-breaks/drops the Item Pipe.
45. Item Pipe reciprocal topology: disconnecting one side clears the neighbor's opposite face and reduces the network snapshot to one node/no targets; reconnecting restores two nodes and the barrel endpoint.
46. Fluid Pipe Wrench: server `Item.useOn` disconnects the Pump fluid endpoint, rebuilds targets, reconnects through the adjacent Pump face and Shift-breaks/drops the Fluid Pipe.
47. Fluid Pipe reciprocal topology: disconnecting one side clears the opposite state and splits the route; reconnecting restores both nodes and Pump endpoint.
48. Item Pipe Duct Wrench: ordinary use passes without modifying the duct; Shift-use destroys it and drops the registered duct item.
49. Energy Transmission Pole network merge/split: connecting two components merges membership and shared energy; disconnecting the bridge splits the network and divides stored energy evenly.
50. Energy Transmission Pole transaction rollback: uncommitted insert/extract operations roll back the shared buffer; committed insertion persists the energy amount.
51. Energy Transmission Pole registration/multiblock: the block creates its BlockEntity, two original core offsets assemble the pole, and breaking a core unassembles it and clears both core USED states.
52. Target Designator integration: настоящие Item.useOn вызовы mock ServerPlayer выполняют dimension-aware first-click selection, reciprocal link, shared-network merge, second selection и unlink/split двух размещённых poles.
53. Energy Transmission Pole SavedData disk reload: две независимые network components с буферами 15 000 и 23 000 FE сохраняют топологию и разные amounts через SavedDataStorage.saveAndJoin() и независимое повторное чтение с диска.
54. Energy Transmission Pole output transfer: server tick обнаруживает соседний Pump через Team Reborn sided lookup, передаёт принятые 1 000 FE и списывает ровно столько из общей pole network.
55. Energy Transmission Pole machine-core sided capability: после multiblock assembly обычные стороны USED core вставляют энергию в shared network, а заданная pole output side только извлекает её.
41. Energy Pipe Wrench player `useOn`: mock ServerPlayer faces the active cable arm, the actual item path selects the ray-hit east side, toggles it, applies the eight-tick cooldown, rejects a use during cooldown, and reconnects after cooldown expiry; the test also checks the registered `wrench_turn` sound event ID.
42. Energy Pipe Wrench adjacent-block and Shift-break path: clicking the neighboring Booster's opposite face resolves the pipe face correctly; Shift-useOn removes the pipe and drops its item.
43. Energy Pipe physical chunk lifecycle: a remote forced chunk is saved, unforced and allowed to unload; actual Fabric BlockEntity unload/load events are required for the interface, then the test checks the 2 345 FE buffer, a fresh network snapshot, its endpoint, and a live sided storage lookup.
56. Item Filter backend: Fabric ItemStorage proxy проксирует направленную соседнюю inventory, проверяет whitelist/blacklist при insert, пропускает extract; Item Pipe может извлекать через фильтр. Проверены сохранение filter flags/entries и pipe source path.

Два существующих маршрутизирующих теста Item Pipe обновлены: источник теперь явно переводится в `EXTRACT`, прежде чем тест ожидает извлечение.

В исходнике на HEAD `51ee37de` видно шестьдесят четыре метода с `@GameTest`; Actions #400 для этого HEAD подтвердил **65 required tests passed**. Разницу между количеством методов с аннотацией и числом required tests не трактовать как дополнительный явно описанный сценарий.

### Decorative plating GameTests (HEAD `7c31771`)

- `basePlatingBlocksRegisterAndPopulateOriginalTag` проверяет исходные registry IDs четырёх базовых plating blocks/BlockItems и членство каждого предмета в `#oritech:plating`. Тест выявил дефект runtime resource copy в Actions #411; после явного добавления тега в curated patterns он прошёл в #412.
- `platingVariantsRegisterWithVanillaBlockTypesAndBlockItems` проверяет все 12 variants: четыре `SlabBlock`, четыре `StairBlock`, четыре `PressurePlateBlock`, корректные block/item registry IDs и наличие BlockItem. Оба plating-теста входят в подтверждённые 72/72 tests в Actions #412.

## 5. Известные ограничения и пробелы

### Неполнота ресурсов и рецептов

Корневой `build.gradle` намеренно исключает из runtime часть исходных ресурсов. В частности, пока отфильтрованы recipe trees:
`atomicforge`, `biogen`, `deepdrill`, `fuelgen`, `industrial_chiller`, `laser`, `lavagen`, `particle`, `reactorgen`, `steamgen`.

В текущем allowlist для Oritech-рецептов присутствуют каталоги:
`foundry`, `assembler`, `pulverizer`, `fragment_forge`, `refinery`, `centrifuge`.
Также восстановлены только явно перечисленные curated recipes/tags/resources. Прочие оригинальные теги, loot tables и advancements пока фильтруются, чтобы неперенесённые ссылки не ломали загрузку реестров.

Последние коммиты перед контрольной точкой отдельно настраивали перенос curated resources в runtime ResourceManager и включение этой задачи в compile/run GameTest inputs. Не удалять эту схему фильтрации без проверки зависимостей.

### Тестовое покрытие

Успешный GameTest run **не подтверждает** полную корректность каждой машины. Пока недостаточно покрыты:
- полный цикл Pump: опускание буровой колонны, flood-fill, конечные/бесконечные источники, redstone stop, заполнение бака и восстановление после перезагрузки;
- сложные топологии Fluid Pipe, разветвления, разные порты одного блока, большие сети и сохранение/загрузка буферов;
- разнообразные рецепты Refinery, item inputs/outputs, блокировка выходов и все варианты с chamber modules;
- Item Pipe: независимое продвижение окон на двух одновременно выбранных направлениях, визуальное перемещение предметов и реальная симуляция клика игрока для переключения EXTRACT; core multi-target/cache/source-side transactional delivery, rollback handler mismatch и extraction through Item Filter covered by server GameTests;
- Energy Pipe / SuperConductor: зарегистрированы normal segment, machine-facing interface и duct для обоих типов. Обычные сегменты и duct — plain `Block`, не реализуют `EntityBlock` и не создают BlockEntity; только interface-варианты реализуют `EntityBlock`, имеют energy buffer и ticker. BFS проходит через сегменты/duct той же tier (лимит 2 048 узлов), machine endpoints учитывают входную сторону, SuperConductor и обычный Energy Pipe изолированы. Доставка транзакционная с round-robin и rollback; доступны config defaults 25 000 / 4 194 304, сохранение буфера интерфейса в NBT и runtime cache invalidation для topology/block/chunk lifecycle. Fabric Wrench теперь поддерживает Energy Pipe/SuperConductor (segment/interface/duct), Item Pipe (segment/interface), Item Pipe Duct (только Shift-разбор) и Fluid Pipe (segment/interface). Общий `PipeWrenchable` контракт и `PipeWrenching` ray helper обслуживают все три семейства; Tool component охватывает 12 зарегистрированных pipe-блоков. Для Item/Fluid Pipe ручное отключение синхронизирует противоположную сторону соседнего сегмента, а network BFS учитывает активность обеих граней: GameTests подтверждают реальное разделение и восстановление cached routes. Loot tables Item/Fluid Pipe normal/interface включены в curated resources, поэтому Shift-drop теперь покрыт тестами. Framed/Transparent Item Pipe variants реализованы и подтверждены Actions #414 (74/74); их внешний вид и клиентское взаимодействие пока не проверены в живом клиенте. Fluid Pipe Duct перенесён в code commit `7e110df` и подтверждён Actions #410 (70/70 required tests). На HEAD `51ee37de` перенесены FabricClientCableFinder/FabricCableMath, C2S keepalive lease и серверно синхронизированное состояние райдера, клиентская физика и Wrench air-use, постоянные pole cables (BlockEntityRenderer), active-rider cable pair (LevelRenderEvents), looping speed-sensitive sound и one-shot/particle FX. `OritechFabricClientConfig` загружает `oritech-client.properties` с upstream defaults для скорости (8.0), ускорения (0.1), auto-jump и camera switch; режимы VisualEffects FULL/REDUCED/NONE добавлены, но particle throttling сейчас подключён к zipline sparks, а не глобально ко всем эффектам Oritech. Дополнительно добавлены `AvatarRenderStateMixin`, `AvatarRendererMixin` и `HumanoidModelMixin`: состояние райдера попадает в render state, а модель выставляет позу удержания за кабель. Actions #400 компилирует эти client mixins и проходит 65 GameTests, однако фактический запуск клиента, срабатывание mixin injection, визуальное положение/геометрия кабелей, анимация, аудио и частицы в живом клиенте всё ещё не проверены. Рецепт Fluid Pipe Duct восстановлен после регистрации base plating и item tag; его runtime загрузка подтверждена Actions #412. Network cache runtime-only и не сериализуется; отдельный GameTest теперь проверяет реальный BlockEntity unload/load цикл удалённого чанка, сохранение буфера 2 345 FE и перестроение snapshot/endpoint. Он не доказывает создание новой Java-инстанции BE или дисковую десериализацию; topology через SavedData не добавлялась. Предыдущий callback-dispatch тест остаётся отдельной проверкой прямой диспетчеризации зарегистрированных Fabric callbacks. Basic Generator продолжает передавать энергию в соседние Oritech receivers через `FabricEnergyReceiver`, а не через Team Reborn source-pull endpoint;
- Pipe Booster: сохранение заряда и clamp к ёмкости проверены полным BlockEntity serialization round-trip GameTest; отдельный сценарий выгрузки/загрузки чанка и перезапуска мира ещё не проверен;
- Fluid Pipe Interface перенесён как отдельный `FluidPipeConnectionBlock`, использующий общий `FluidPipeBlockEntity`: обычные сегменты автоматически промотируются в интерфейс при обнаружении соседнего fluid handler; шесть свойств имеют значения 0 = нет соединения, 1 = `CONNECTION`, 2 = `EXTRACT`; при удалении последнего соседнего fluid handler интерфейс демотируется обратно в обычный сегмент. Сервер извлекает только через выбранные `EXTRACT`-стороны и исключает такие стороны из output endpoints. Подтверждены шесть независимых направлений, source-only поведение и фильтрация обратной доставки;
- клиентская часть Pipe Booster: GeckoLib GeoBlockEntity renderer зарегистрирован, использует существующие geo/animation/texture assets и компилируется; контроллеры анимаций подключены. Реальное отображение модели, её ориентация и проигрывание анимаций пока не проверены в запущенном клиенте; workflow выполняет только server GameTests, client GameTests отключены;
- клиентские экраны, модели, анимации, рендеринг и сетевое взаимодействие остальных машин;
- Energy Transmission Pole: merge/split topology, transaction rollback, сборка/teardown двух cores, end-to-end Target Designator use path, SavedData disk save/reload нескольких компонентов, pole-to-Pump output transfer и machine-core sided capability покрыты семью серверными GameTests. Эти четыре интеграционных сценария добавлены после проверенного Actions #376 и подтверждены Actions #389: 65/65 required GameTests passed.

Не объявлять механику корректной только потому, что она компилируется. Для каждой подсистемы сравнивать порт с оригинальным поведением в `src/main/java` и добавлять проверки на реальную механику.

Пользователь ещё не проводил личный тест в полном модпаке и планирует делать это после переноса всего контента. Не перекладывать текущую отладку на планшет пользователя.

## 6. Инвентаризация переноса (базовый срез исходников на HEAD d205087; проверенная кодовая ревизия Item/Fluid Pipe — 9ce530b)

Инвентаризация исходников и регистраций проведена по дереву репозитория:

- Оригинальная NeoForge-часть: **509 Java-файлов**; фактически компилируемая Fabric-часть: **68 Java-файлов**; серверные GameTests собраны в одном Java-файле (26 явно аннотированных методов `@GameTest`).
- В src/main/resources находится **928 JSON-файлов**, в src/generated/resources — **2027 JSON-файлов**. Наличие ресурса в дереве не означает, что он попадает в Fabric runtime: Gradle-фильтры продолжают действовать.
- Fabric уже содержит базовые реализации машин, жидкостной подсистемы, Pump/Refinery и трёх worldgen features. Они имеют разный уровень полноты; считать перенос завершённым только по наличию класса нельзя.
- В текущий runtime recipe allowlist включены только foundry, assembler, pulverizer, fragment_forge, refinery, centrifuge. Отключены деревья atomicforge, biogen, deepdrill, fuelgen, industrial_chiller, laser, lavagen, particle, reactorgen, steamgen. Recipe Item Filter намеренно не включён до реализации GUI и безопасного пользовательского редактирования фильтра.
- Из тегов oritech в runtime сейчас разрешены только resource nodes, cutter logs/leaves и pump infinite fluids. Остальные оригинальные теги, loot tables и advancements в основном исключены, за исключением отдельных curated ресурсов.
- В оригинальном реестре заметно больше контента, чем сейчас зарегистрировано в Fabric: дополнительные генераторы (bio/lava/fuel/steam/solar), Atomic Forge и Industrial Chiller, reactor, accelerator, arcane/augmenter machines, storage и расширенные pipe-компоненты. Их ресурсы и рецепты нельзя включать глобально до переноса соответствующих registry entries.

### Отдельно: фактическое состояние Item Pipe

- Fabric регистрирует `item_pipe`, `item_pipe_connection` и `item_pipe_duct`. Обычная труба и интерфейс используют общую `ItemPipeBlockEntity`; duct — полноразмерный сплошной `Block` без BlockEntity и буфера, как в оригинале.
- `ItemPipeBlock` обновляет соединения с соседним duct; `ItemPipeDuctBlock` обновляет состояния соседних pipe-сегментов при установке и разрушении. `ItemPipeNetworkCache` включает duct в BFS-поиск компоненты, поэтому стандартная труба может маршрутизировать предметы через duct к следующему сегменту.
- GameTests проверяют прямой маршрут через интерфейсный сегмент и обычную трубу, а также маршрут через duct. Для duct проверено отсутствие собственной BlockEntity; run #315 сообщил **18 required tests passed**.
- Проверены состояния всех шести направлений интерфейса: переключение `CONNECTION` ↔ `EXTRACT` и сохранение выбранного значения при проверке соединений.
- Серверная логика извлекает предметы только с направлений интерфейса, отмеченных `EXTRACT`; обычные pipe-сегменты и обычные интерфейсные подключения сами не извлекают. При поиске выходов интерфейсные стороны, помеченные `EXTRACT`, исключаются.
- Два существующих теста маршрута обновлены так, чтобы явно включать `EXTRACT` на стороне исходной бочки.
- Loot table duct добавлена в curated runtime resources. Оригинальный рецепт `item_pipe_duct` пока не включён: соответствующие item/tag dependencies требуют отдельного аудита; не подменять оригинальный рецепт изменённым балансом.
- Переключение `EXTRACT` и его серверная семантика реализованы. Компонента Item Pipe/duct обнаруживается через runtime BFS snapshot; однослотовый буфер оставлен для legacy/уже накопленных предметов, тогда как новые извлечения отправляются напрямую в network targets.
- Перенесён `PipeTransferBackoff` с оригинальной логикой: фазовый сдвиг по `BlockPos.hashCode()`, idle threshold 100 тиков, удвоение retry-интервала от нормальных 5 до максимальных 40 тиков и сброс после успешной передачи. Значения цикла соответствуют upstream defaults: 8 предметов за цикл и 5 тиков между циклами. Они пока заданы константами: Fabric-конфигурация для пользовательского изменения значений ещё не подключена.
- Backoff применяется к циклам интерфейсных и буферных сегментов. Серверная логика не начинает извлечение, если BFS не обнаружил ни одного выходного инвентаря. Production ticker использует реальный `ServerLevel.getGameTime()`; GameTests используют явное логическое время для детерминированной проверки интервалов и последовательности циклов.
- Перенесён оконный обход исходных инвентарей: если Fabric storage реализует `SlottedStorage` и содержит больше 16 слотов, труба сканирует не более 8 слотов за цикл. Старт окна хранится в `EnumMap<Direction, Integer>` отдельно для каждого извлекающего направления. После цикла без передачи окно сдвигается на следующие 8 слотов; после последнего (в том числе неполного) окна происходит переход к нулю. Если слотов 16 или меньше, сканируются все и сохранённый старт для направления удаляется. Для Fabric storage без `SlottedStorage` оставлен прежний общий `StorageUtil.move` без оконного ограничения.
- Для индексированного источника каждая EXTRACT-сторона обрабатывается в собственной root transaction. Внутри неё слоты/ресурсы предварительно симулируются через nested transactions, затем предметы распределяются по нескольким cached output targets, а из исходного slot извлекается ровно количество реально вставленных предметов. Транзакция фиксируется только после полного согласования вставки и извлечения; mismatch handler приводит к откату всего source transaction.
- GameTest с 27-слотовым сундуком проверяет пропуск slot 8 в окне 0–7, извлечение после сдвига к 8–15, прохождение окон 16–23 и 24–26, а затем возврат к окну 0–7. Проверен один источник/одно направление; независимое продвижение окон для двух одновременно выбранных EXTRACT-сторон пока не проверено.
- Перенесён серверный Pipe Booster для Item Pipe и Fluid Pipe. Блок, BlockEntity и item зарегистрированы; оригинальные recipe и loot table добавлены в curated runtime resources. К Item Pipe ускоритель подключается по горизонтальному facing — к интерфейсу строго позади блока; к Fluid Pipe — к сегменту с общим `FluidPipeBlockEntity` непосредственно позади блока. Связь перепроверяется по upstream cadence `(gameTime & 25) == 0`, а устаревший кэш очищается при удалении/замене BlockEntity.
- Fluid Pipe Interface теперь зарегистрирован как `fluid_pipe_connection` и включён в общий `FLUID_PIPE_TYPE`. `FluidPipeBlock` несёт шесть направленных свойств `0/1/2`, строит соединённую форму по этим сторонам и автоматически переключается на выделенный интерфейс при соседнем Fluid Storage. `FluidPipeConnectionBlock` переключает только выбранную подключённую сторону между `CONNECTION` и `EXTRACT`; несуществующее/неподключённое направление отклоняет переключение. Отдельный BlockItem для интерфейса не создаётся: он получается автоматически при размещении обычной трубы у fluid handler.
- Для энергии используется Team Reborn Energy API `5.0.0`: storage `50 000`, max insert `4 000` за операцию, external extraction выключена. Зависимость добавлена как compile-time `implementation` и встраивается в mod JAR через Loom `include`; metadata объявляет `team_reborn_energy >=5.0.0`.
- Добавлен `FabricEnergyStorageAdapter`: транзакционный `EnergyStorage` view над существующим `storedEnergy` / `energyCapacity`, без второго независимого буфера. Pump и наследники `FabricPoweredBlockEntity` публикуют свой существующий storage через `EnergyStorage.SIDED`; индивидуальные input limits задаются динамически через `getMaxEnergyInsertion()` и сохраняют текущие значения (в частности, Pump 1 000, Pulverizer 256, остальные машины используют свои `MAX_INSERTION_PER_TICK`/capacity). Power-machine extraction по adapter по умолчанию выключен. Sided API adapter для Pump/Pulverizer и их лимиты проверены отдельным GameTest.
- Базовый `EnergyPipeBlockEntity` использует Team Reborn `SimpleEnergyStorage` с capacity / max insert / max extract 25 000; в `serverTick` source amount распределяется по всем cached endpoints в одной root transaction, и source извлекает ровно accepted amount. Начальный target cursor задаётся `floorMod(worldPosition.hashCode(), targetCount)`, вращается после каждой неудачной попытки и после успешной доставки продолжает после последнего successful endpoint, как в оригинальном `EnergyPipeInterfaceEntity`. Idle/backoff использует 100 / 40 и штатный 1-tick interval.
- Добавлен `EnergyPipeNetworkCache`: до 2 048 физически соседних `EnergyPipeBlockEntity` nodes на компоненту, общий immutable snapshot на каждый connected pipe node, endpoint identity `(machinePos, insertedFrom)`, cache sided `EnergyStorage` handlers с повторным lookup при изменении BlockState/BlockEntity. `EnergyPipeBlock` инвалидирует snapshots при placement, neighbor change и player destruction; endpoint add/remove, shared snapshot и rotation проверены GameTests. В отличие от upstream SavedData network, текущий cache runtime-only и пересобирается по загруженным блокам при необходимости.
- Booster одновременно реализует внутренний Oritech `FabricEnergyReceiver`, поэтому штатная Energy Pipe может заряжать его; этот путь проверен отдельным GameTest. Team Reborn sided lookup тоже проверен. Basic Generator сохраняет свой исходный Fabric push-путь: за тик он отдаёт до 512 энергии в соседние `FabricEnergyReceiver` endpoints, включая Energy Pipe.
- При наличии не менее 32 энергии Item Pipe использует transfer period 1 тик и лимит 64 предмета за цикл; без энергии возвращается к исходным 5 тикам/8 предметам. Новые EXTRACT-источники доставляют предметы напрямую в endpoints в одной per-source transaction; Booster списывает ровно 32 только после успешного committed transfer. Заполненные output targets, неудачные попытки и handler mismatch charge не расходуют. Для ранее накопленного legacy buffer сохраняется отдельная buffered output ветка. Это нужно учитывать при дальнейшем сближении с оригинальным прямым транзакционным алгоритмом.
- Для Fluid Pipe upstream default source budget — половина ведра (40 500 droplets) за настроенный transfer interval; boosted budget — 100× (4 050 000 droplets). Fabric пока сохраняет свой ранее введённый cadence/throughput: 8 100 droplets за каждый обычный server tick и до 4 050 000 при активном Booster. Это соответствует прежнему среднему обычному throughput, но не точному upstream cadence. Источник из cauldron ограничивается одним ведром (81 000 droplets) на попытку независимо от boost. Четырёхведёрный внутренний бак сохранён для уже существующих/загруженных buffered batches; новые `EXTRACT`-источники больше не наполняют его, а передают жидкость сразу в network targets.
- Fluid Pipe списывает 32 энергии только после завершённого source-side transfer или успешного вывода legacy buffer; одна лишь попытка, симуляция и полностью заблокированные outputs заряд не расходуют. При отсутствии доступных целей источник не извлекается. После исчерпания заряда сохраняется прежний лимит 8 100 droplets/tick. GameTest проверяет blocked output/no extraction/no charge, прямую доставку одного ведра при boost и возврат к обычному лимиту.
- Извлечение Fluid Pipe теперь выполняет только `FluidPipeConnectionBlock` и только со сторон, отмеченных `EXTRACT`; обычные `CONNECTION`-стороны остаются доступными как выходные endpoints, но не как источники. Network builder пропускает каждую сторону `EXTRACT`, поэтому интерфейсы, настроенные на откачку, не принимают обратно жидкость из сети. Переключение через `useWithoutItem` использует грань блока, по которой взаимодействовал игрок, и включает звук клика.
- Добавлен `FluidPipeNetworkCache`: общий immutable snapshot одной связной компоненты разделяется между всеми её сегментами; сетевой обход идёт по физически соседним Fluid Pipe BlockEntity, а machine endpoints собираются из подключённых направленных сторон. Limit — 2 048 pipe nodes, как upstream `MAX_SEARCH_COUNT`. Сами target ключуются как `(machinePos, insertedFrom)`, поэтому разные порты одной машины не схлопываются. Из target list исключаются интерфейсные стороны `EXTRACT`.
- Целевые Fabric Storage wrappers кэшируются вместе с BlockState и BlockEntity identity и разрешаются повторно, если изменилось состояние или сам BlockEntity. Network snapshot инвалидируется при placement/connection state changes, переключении `EXTRACT` и разрушении игроком; после этого следующая операция строит его заново. Кэш runtime-only и не сериализуется: после перезапуска мира он лениво восстанавливается по текущим блокам.
- Fluid Pipe network traversal для соседних сегментов требует активные reciprocal face states; Wrench отключает обе стороны одного pipe-to-pipe перехода, а cache snapshot отражает разрыв/восстановление компоненты. Fluid Pipe вращает начальную позицию target cursor на каждой попытке. Для новых source-side transfers выбранный `EXTRACT` handler обрабатывается отдельно в одной root transaction: доступный объём каждого FluidVariant предварительно симулируется nested transaction; далее ресурс вставляется в несколько cached targets в round-robin порядке; из источника извлекается ровно сумма реально вставленных объёмов. Заполненные, отсутствующие и отклоняющие ресурс targets пропускаются. При расхождении между вставленным и извлечённым количеством root transaction не фиксируется, поэтому target inserts откатываются. Вторая, legacy-совместимая ветка по-прежнему распределяет уже накопленный buffer по нескольким targets в одной общей транзакции; source endpoint для неё исключается по паре `BlockPos + face`.
- Source-side transactional sequence Fluid Pipe проверена на реальных Pump/Refinery-подобных Fabric storage handlers и синтетическом adversarial handler: тест подтверждает, что mismatch между симулированным и фактически извлечённым объёмом откатывает уже выполненные target inserts. Кэш сети runtime-only и не сериализуется: после перезапуска мира он лениво восстанавливается по текущим блокам.
- Booster принимает подключения к обоим Fabric pipe типам BlockEntity. Поскольку обычный Fluid Pipe сегмент и выделенный Fluid Pipe Interface используют общий `FLUID_PIPE_TYPE`, Booster может подключиться к любому из них позади себя.
- GameTests проверяют Team Reborn lookup, лимиты, внутреннюю зарядку от Energy Pipe, ориентацию, 64-item boosted transfer, cadence, blocked output/no charge, успешную доставку/charge и fallback к обычному режиму.
- Заряд Booster сериализуется в `energy_stored`; отдельный round-trip GameTest сохраняет BlockEntity через `saveWithFullMetadata`, восстанавливает через `loadStatic`, проверяет точное значение 2 375 и ограничение загружаемого переполнения до 50 000. Это не заменяет проверку реальной выгрузки/загрузки чанка или перезапуска мира.
- GameTest Fluid Pipe Booster проверяет прямой boosted source-to-target transfer, удержание энергии и источника при полном выходе, списание после успешного вывода и обычную скорость после исчерпания заряда. Все 38 required tests прошли в Actions #353.
- `PipeBoosterBlock` по-прежнему возвращает `RenderShape.INVISIBLE`, поэтому отображение идёт через GeckoLib BlockEntity renderer. Fabric-клиент регистрирует `GeoBlockRenderer` для `PIPE_BOOSTER_TYPE` и `OritechFabricBlockGeoModel(OritechFabric.id("models/pipe_booster"))`; используются имеющиеся `pipe_booster.geo.json`, `pipe_booster.animation.json` и текстура. В BlockEntity добавлены исходные triggerable animations `expand`, `retract`, `extended`, `retracted`, `work`; `work` запускается после успешного списания boost charge. Подключён Fabric sound keyframe handler. В текущем animation JSON не обнаружено sound keyframe-событий, поэтому подключение handler не означает, что Booster сейчас воспроизводит звуки. Renderer/model path и код компилируются, но реальный world render, поворот модели и проигрывание анимаций не были визуально проверены в клиенте; client GameTests выключены.
- Реализованы общие immutable network snapshots Item Pipe, cache endpoints и прямые per-source transactions. Target cache разделяется всеми pipe/duct nodes одной компоненты, endpoints ключуются по `(machinePos, insertedFrom)`, поэтому разные стороны одной машины остаются отдельными целями; EXTRACT-порты исключаются из outputs. Для pipe-to-pipe переходов обход требует активные состояния обеих reciprocal faces, поэтому ручное отключение разрывает маршрут; Wrench при toggle синхронизирует противоположную сторону, cache snapshot инвалидируется и перестраивается при reconnect. Snapshot инвалидируется при изменении topology/connection state/EXTRACT и перестраивается лениво. Cached storage повторно разрешается при изменении BlockState или identity BlockEntity.
- Порядок Item Pipe targets соответствует оригиналу: endpoints сортируются по Manhattan distance от интерфейса; Item Pipe не вращает target cursor. Round-robin используется в Fluid Pipe и оригинальном Energy Pipe, но не должен добавляться в Item Pipe как несовпадающая с upstream механика.
- Adversarial GameTest Item Pipe проверяет источник, который симулирует полный объём, успешно выполняет первое частичное извлечение, а затем возвращает половину второго; root transaction откатывает обе вставки и восстанавливает исходный source stack. Actions #332 прошёл со всеми 34 required GameTests.
- Визуальное перемещение предметов/частиц пока не реализовано; реальный клик игрока (`useWithoutItem`) для переключения EXTRACT не симулируется в GameTest, хотя изменение состояния через метод интерфейса покрыто тестами.
- Framed/transparent Item Pipe variants перенесены и подтверждены Actions #414. Item Filter уже имеет BlockEntity/backend, меню/экран, extended opening data, серверные проверки дистанции, BlockItem, creative-tab/loot registration и client visual/input tests; отдельный рецепт пока исключён из curated runtime resources. Smart Splitter остаётся неперенесённым.

## 7. Следующий этап разработки

### Zipline / cable surfing — кодовый этап переноса завершён

- Серверная часть: C2S keepalive, lease защиты от fall damage/anti-flying, timeout на 20 тиках, disconnect cleanup и синхронизация состояния наблюдающим клиентам через `ZiplineStatePayload`.
- Поиск и геометрия: `FabricClientCableFinder` и `FabricCableMath` используются для raycast и общей формы пары проводов; постоянная пара кабелей рендерится `FabricEnergyTransmissionPoleCableRenderer`, активная пара во время поездки — `FabricActiveCableRenderer`.
- Управление: Wrench air-use запускает поездку; перенесены движение, ускорение/торможение, гравитация, collision check, прыжок и автоматический сход. Client tick отправляет keepalive.
- FX/audio: добавлены синхронизированные remote rider states, динамический looping minecart sound, звуки начала/скрежета и sparks. Остановка звука выполняется через `SoundManager.stop()`.
- Client config: `oritech-client.properties` содержит upstream defaults и настройки `maxZiplineSpeed`, `ziplineAcceleration`, `ziplineAutoJump`, `ziplineCameraSwitch`; enum `VisualEffects` поддерживает FULL/REDUCED/NONE. Глобальное применение visual-effects policy ко всем Oritech beam/particle effects пока не завершено.
- Player pose: `ZiplineRenderState` и три client mixins переносят riding state в `AvatarRenderState` и выставляют руки/ноги/корпус в hanging pose. Код и mixin metadata компилируются, но runtime injection не проверен запуском клиента.
- Actions #400 (`50657174832`) для кодового HEAD `51ee37de` завершился success: `BUILD SUCCESSFUL`, 65/65 required GameTests passed. Это compile + dedicated-server test подтверждение, не доказательство клиентского runtime поведения.

### Закрыто: Survival-сценарий Big Solar Panel GameTest

- Actions #407 и #408 подтвердили, что `makeMockServerPlayerInLevel()` не подходит для теста расходования инвентаря: этот helper создаёт creative ServerPlayer; смена game mode/abilities в тесте не меняет его фактический creative-контракт.
- Кодовый commit `898a3e729f384af3b0c8d05a3aebf7087108f58a` использует `helper.makeMockPlayer(GameType.SURVIVAL)` и main-hand stack, сохраняя проверку расходования пятнадцати machine cores.
- Actions [#409](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50669217685) завершился **success**: `BUILD SUCCESSFUL`, 68/68 required GameTests passed.

### Fluid Pipe Duct — перенос завершён и подтверждён

- Оригинальный `FluidPipeDuctBlock` — полноразмерный bridge block без BlockEntity, собственного fluid buffer и capability. Он соединяет Fluid Pipe, Fluid Pipe Interface и такие же ducts, но не выступает machine endpoint.
- В кодовом commit `7e110df436b51dcc50210e0e0e9524779eada5f5` добавлены Fabric block/item registrations под исходными ID `oritech:fluid_pipe_duct`, обновление соседних pipe faces при установке/удалении и traversal ducts в общем Fluid Pipe Network Cache. Duct включён в Wrench Tool component; обычное использование Wrench ничего не меняет, Shift-разбор удаляет блок и дропает registered duct item.
- Существующие generated blockstate/model/item assets уже присутствовали в `src/generated/resources`; curated runtime loot table добавлена в `build.gradle`.
- Два server GameTests проверяют сквозную передачу жидкости Pump → Fluid Pipe → Duct → Fluid Pipe → Pump, отсутствие BlockEntity, обновление reciprocal connections/cache после удаления duct и Wrench Shift-drop.
- Actions [#410](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50669753798) для `7e110df` завершился **success**: `BUILD SUCCESSFUL`, 70/70 required GameTests passed.
- Исходный рецепт `fluid_pipe_duct` и его ingredient dependency `#oritech:plating` восстановлены вместе с базовыми plating registrations; финальная загрузка item tag подтверждена Actions #412.

### Decorative plating — полный этап переноса подтверждён CI

- Commit `a6a6cfec91032c1e7c8017ddb35f0748810ac186` зарегистрировал четыре базовых блока и BlockItems: `copper_reinforced_plating`, `iron_plating`, `carbon_plating`, `nickel_plating`; добавлены исходные item tag `oritech:plating` и block tag `oritech:plating_connections`, а также базовые recipes, advancements и loot tables.
- Actions #411 завершился failure: единственный из 71 required GameTest — `basePlatingBlocksRegisterAndPopulateOriginalTag` — выявил, что item tag отсутствовал в runtime. Сборка и dedicated test server стартовали; ошибка была в curated resource copy.
- Commit `7c317719fe9b7e24adb2c640464351efe3d2c69a` явно включил оба plating tags в `curatedResourcePatterns` и зарегистрировал все 12 оставшихся вариантов: slab, stairs и pressure plate для каждого из четырёх plating материалов.
- Блоки повторяют upstream классы и свойства: `SlabBlock`; `StairBlock`, построенный на default state соответствующего base plating; `PressurePlateBlock(BlockSetType.IRON)`. Все 12 имеют отдельные BlockItems и включены в Components creative tab.
- Использованы уже имеющиеся blockstate/model/item assets, без дублирования. Все 12 исходных recipes, recipe-unlock advancements и loot tables добавлены в curated runtime allowlist; slab loot сохраняет upstream дроп двух предметов для double slab и одного для single slab.
- GameTest `platingVariantsRegisterWithVanillaBlockTypesAndBlockItems` проверяет точные block/item registry IDs и настоящие vanilla block types для всех 12 вариантов. Тест базовых блоков и item tag сохранён без ослабления.
- Actions [#412](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50671400180) для `7c31771` завершился **success**: `BUILD SUCCESSFUL in 1m 23s`, **72/72 required GameTests passed**. В логах: `72 GAME TESTS COMPLETE IN 4.888 s` и `All 72 required tests passed`.

### Framed / Transparent Item Pipe variants — перенос завершён, Actions #414 SUCCESS

- На code HEAD `bdd4743e697c233881089f834e737db9f6c66c9a` зарегистрированы исходные IDs `framed_item_pipe`, `framed_item_pipe_connection`, `transparent_item_pipe`, `transparent_item_pipe_connection`. Все шесть normal/interface блоков зарегистрированы в общем `ITEM_PIPE_TYPE` и используют общий `ItemPipeBlockEntity`, как upstream.
- Framed-варианты сохраняют full-cube shape/collision и свою пару normal/interface при promotion/demotion возле инвентаря. Transparent-варианты сохраняют более толстую форму и собственную пару normal/interface. Базовый Item Pipe использует polymorphic hooks, чтобы автоматическая смена blockstate не возвращала variant к базовому семейству.
- Для normal variants зарегистрированы BlockItems; interface blocks остаются без собственных BlockItems как в оригинале. Предметы добавлены в Machines creative tab, все четыре новых блока добавлены в Wrench mining rules.
- Использованы существующие blockstate/model/item/loot assets. В curated runtime patterns включены исходные recipes `item_pipe`, `item_pipe_duct`, `framed_item_pipe`, `transparent_item_pipe`, четыре loot tables framed/transparent normal/interface blocks и четыре recipe advancements.
- Transparent recipe использует `#c:glass_blocks`; поскольку item tag отсутствовал в Fabric resource set, добавлен аддитивный `data/c/tags/item/glass_blocks.json` с vanilla glass, tinted glass и stained glass.
- Добавлены два GameTests: регистрация/IDs, promotion/demotion normal↔interface для обеих семей, shared ItemPipeBlockEntity и thin/thick/full-cube geometry; смешанная сеть normal → framed → transparent → barrel.
- Actions #413 завершился failure на компиляции GameTest source set только из-за вызова protected `getShape` через поля content-типа `Block`. В commit `bdd4743e697c233881089f834e737db9f6c66c9a` тестовые вызовы приведены к `ItemPipeBlock` type; геометрические assertions не ослаблялись.
- Actions [#414](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50672813830) для `bdd4743` завершился **success**: `BUILD SUCCESSFUL in 53s`, **74/74 required GameTests passed** (`74 GAME TESTS COMPLETE IN 3.195 s`).

### Item Filter — историческая контрольная точка backend (до реализации GUI)

- Кодовая реализация: commit `d2b4e03ad297b59d0f410881c9f715960d1466eb`; расширение GameTests: `b5e204ff1cdb5202e64cacdf2e0effea9e899c04`.
- Зарегистрирован исходный блок `oritech:item_filter` с `FACING`, цветами `orange`, `diamond`, `camo`, `fluxite`, `white`, `industrial`, `netherite`, `redstone`, `sculk` и направленной геометрией исходного корпуса.
- `ItemFilterBlockEntity` хранит `useWhitelist`, `useNbt`, `useComponents` и 12 ячеек filter items в BlockEntity data. Fabric `ItemFilterStorage` выступает proxy к инвентарю перед фильтром: `insert` применяет оригинальные whitelist/blacklist, item type, components patch и Custom Data matching; `extract` проходит напрямую.
- Item Pipe видит фильтр как inventory endpoint через `ItemStorage.SIDED`. При извлечении из фильтра Item Pipe разворачивает proxy до backing Storage, чтобы не терять `SlottedStorage` и исходный обход больших хранилищ окнами по 8 слотов.
- GameTests проверяют whitelist acceptance/rejection, blacklist acceptance/rejection, extraction pass-through, сериализацию фильтра через `saveWithFullMetadata` / `loadStatic` и извлечение Item Pipe из бочки через Item Filter с пустым whitelist.
- Actions [#418](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50674184789) подтвердил backend: 75/75 тестов. Actions [#419](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50674469187) после добавления persistence и pipe-through tests завершился **success**: `BUILD SUCCESSFUL in 1m 9s`, **76/76 required GameTests** (`76 GAME TESTS COMPLETE IN 4.341 s`).
- Это backend-only milestone, не готовая игровая функция: BlockItem, recipe, loot/runtime allowlist, creative tab, MenuType/Screen, GUI-open sync и serverbound filter payload пока не реализованы. Без GUI нельзя менять default whitelist с пустым списком; предмет фильтра пока не выдаётся игроку. Опциональная совместимость с FTB Filter System также не переносилась.

### Актуальное обновление Item Filter — 20 декабря 2026 г. (GUI, recipes, paint и block models подтверждены Actions #442)

Исторический backend-only этап выше завершён последующими кодовыми этапами:
- `0d073b294730049df4482484fb888e6b2a14c180` — extended menu, экран, открытие по interaction, настройки фильтра и GameTest.
- `502e33ca49dbe8018a9f79da37b59290dde5df2d` — API 26.1.2 (ContainerInput, размеры AbstractContainerScreen) и server-side distance guards для toggle/ghost-slot/shift-click.
- `a5481160344615f3a420eb640b2f88ad155b667a` — menu-provider imports и 77/77 tests; `a7c34a2815c7bebc524b8b0169529bb2f848fe4b` — BlockItem/creative tab/loot и 78/78 tests.
- `6e4d3102b3f9e509a20922d1fd7d6f5918d948df` — штатный Fabric Loom runClientGameTest для настоящего integrated singleplayer и runProductionClientGameTest для production remapped client; Actions #429 подтвердил Xvfb/Mesa llvmpipe, клиентский запуск и PNG export.
- `3349270f1c92e185351ccc639567b274d18a16be` и последующие визуальные коммиты восстановили оригинальную GUI-разметку: panel 176×166, ghost grid 4×3, inventory/hotbar frame textures, ToggleWidget on/off/hover sprites, title coordinates и custom tooltips. Actions #435/#436 зелёные.
- `4be39e65514e869ae32c97cb2dc46c59e109ad50`, `6c1672b5dd3263b94d810a0df88db4bdb4895645` и `1d3e285b7a0223672bfbc54dd486feffe5f4e91a` — оригинальные Item Filter recipe/advancement и paint cartridges; серверные проверки рецептов и применения красителей. Actions #441 подтвердил 82/82 GameTests и настоящие paint item/tooltip screenshots после retry client job из-за внешнего HTTP 429.
- `85053f3e2b77e85da93b9290f020fca9164a700e` — проверка industrial glass advancement и девять клиентских block-model frames для цветов; Actions #442 завершился success.

#### Подтверждённая механика и runtime resources

- ItemFilterBlockEntity хранит useWhitelist, useNbt, useComponents и 12 filter entries. Fabric ItemFilterStorage остаётся inventory proxy с оригинальной фильтрацией; Item Pipe разворачивает proxy к backing Storage для сохранения SlottedStorage и оконного обхода больших инвентарей.
- Menu открывается через ExtendedMenuProvider, сериализует позицию и FilterData. Данные слотов/настроек синхронизируются с клиентом; 12 ghost slots не забирают предмет с курсора или из инвентаря. Пустой cursor очищает запись. На сервере клики и режимы отклоняются вне допустимой дистанции.
- Клиентский тест нажимает реальные GUI-кнопки мышью: whitelist и Components меняются на клиенте и проверяются в server BlockEntity; выключение Components оставляет NBT включённым.
- Исходный shaped recipe data/oritech/recipe/crafting/itemfilter.json реально загружается в RecipeManager и создаёт один registered Item Filter из точного оригинального 3×3 pattern. Исходный advancement recipes/misc/crafting/itemfilter загружается сервером.
- ItemFilterBlockItem показывает исходный tooltip.oritech.item_filter.

#### PaintableBlock / девять цветовых картриджей

- Shared FabricPaintableBlock.COLOR сохраняет те же serialized values, что оригинальный ColorableMachine.ColorVariant: orange, diamond, camo, fluxite, white, industrial, netherite, redstone, sculk. ItemFilterBlock реализует этот контракт; все 54 facing/color combinations исходного blockstate сохранены.
- Зарегистрированы девять исходных item IDs и оригинальные item/model/texture resources. Все элементы добавлены в исходный #oritech:paint tag. Каждый cartridge показывает две оригинальные gray+italic tooltip lines.
- FabricColorCartridgeItem.useOn следует оригинальной семантике для поддерживаемых block states: unsupported block и уже такой же цвет возвращают PASS без расхода; client предсказывает SUCCESS; server меняет color property, потребляет один предмет, играет AXOLOTL_SPLASH и отправляет один GUST particle.
- Восстановлены все девять исходных recipes и advancements без изменения паттерна и ингредиентов (blank / side / blank; plastic / base / plastic; blank / side / blank); каждая recipe даёт четыре картриджа. Серверный GameTest проверяет runtime resource, advancement registration, exact ingredient pattern, tag и output для всех девяти рецептов.
- Для industrial_paint восстановлен оригинальный ingredient industrial_glass: registered block/item, исходный recipe, loot, blockstate/model/item resources и unlock advancement recipes/redstone/industrial_glass. Его recipe проверяется через RecipeManager, loot выдаёт зарегистрированный BlockItem.
- Server GameTests проверяют все девять переходов Item Filter из начального SCULK состояния, расход ровно одного картриджа, повторное нанесение того же цвета без расхода и PASS на неподдерживаемый block.
- Ограничение: propagation цвета на связанные controller/multiblock/frame/addon части из полного оригинального ColorCartridgeItem пока не перенесена. В текущем этапе полностью поддерживается color state самого Item Filter; это не объявляется полной поддержкой окраски всех машин. Optional FTB Filter System compatibility также не реализована.

#### Сравнение визуала с NeoForge-оригиналом

- GUI screenshot: исходный gui_base.png и itemslot.png в оригинальных координатах; тест сравнивает экран с исходной разметкой, включая 12 ghost cells, 36 inventory/hotbar cells, три toggle states и tooltips.
- Девять paint cartridge icons были скачаны из собранного JAR, силуэт и цвета сопоставлены с in-game PNG; все девять визуально соответствуют исходным 16×16 texture resources. Tooltip screenshot показывает имя и обе оригинальные строки подсказки.
- Actions #442 добавил 9 последовательных in-world frames oritech-item-filter-model-<color>.png на одной позиции, с одним facing и одной камерой. Client GameTest проверяет, что каждый server color state синхронизирован с клиентом перед takeScreenshot. Все девять кадров скачаны и просмотрены в контактном листе: модель присутствует, не обрезана, геометрия/ориентация постоянна, визуально меняется только ожидаемая цветовая отделка.
- Actions #442 для code HEAD 85053f3 завершился success: BUILD SUCCESSFUL in 58s, 82 GAME TESTS COMPLETE IN 3.192 s, All 82 required tests passed; runClientGameTest, production remapped client smoke test, Xvfb/Mesa llvmpipe, screenshot verification и artifact upload — success.
- Artifact oritech-fabric-client-visual ID 17390747278, 6,380,998 bytes, SHA-256 c36ce248d0851513fe412bb0d29683c50b157a52a86e0ddf5b79392923845b88. Он содержит 13 PNG 854×480: world, Item Filter GUI, paint items, tooltip и девять color-model frames. Все файлы проверены на непустой размер, скачаны и открыты.

#### Известные ограничения и незавершённые интеграции

- Full paint propagation на controller/connected multiblocks/frames/addons пока отсутствует.
- Optional FTB Filter System compatibility не реализована.
- В headless test runner нет native flite narrator и ALSA audio device; визуальные кадры не доказывают физическое воспроизведение звука.
- В остальных частях проекта остаются ранее записанные partial-port ресурсные сообщения: oritech:centrifuge_fluid / oritech:centrifuge serializers, oritech:dubious_container recipe, item tags c:chains / c:raw_materials/nickel / c:raw_materials/platinum, models oritech:creative_tank / oritech:portable_tank. Запуск Item Filter и его Client GameTests они не блокируют, но эти content families не считаются runtime-проверенными.

### Smart Splitter — реализованный и визуально проверенный этап (21 декабря 2026 г.)

**Кодовая ревизия:** `95985df89aceef1e43fcf97e37732ff725bc835e`. **Actions [#455](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50697325051): success, 93/93 server GameTests, client GameTest, production-remapped client smoke test, llvmpipe и проверка 30 PNG.**

#### Реализация

- Зарегистрированы оригинальные IDs `oritech:smart_splitter` для Block, BlockEntityType и BlockItem; блок добавлен в Machines creative tab. Используются исходный корпус `IRON_BLOCK`, четыре side properties `north/east/south/west` со значениями `closed/input/output` и общий `FabricPaintableBlock.COLOR`.
- BlockEntity предоставляет однослотовое `SingleSlotStorage<ItemVariant>` через Fabric Transfer API, sided и unsided views. Публичный `ItemStorage.SIDED.registerForBlockEntity` позволяет сторонним pipes/hoppers/mods находить storage через `ItemStorage.SIDED.find`, без зависимости от Oritech Item Pipe.
- Один `SnapshotParticipant` атомарно сохраняет stack, reservations, `lastProgress`, pending INPUT sides, mode и оба cursor. Root commit применяет INPUT; root/nested rollback восстанавливает все поля.
- OUTPUT блокирует insertion, но остаётся доступным для extraction; горизонтальный `getResource()` probe переводит сторону в OUTPUT даже при пустом storage. Вертикальный/unsided probe стороны не меняет.
- Перенесены STRICT reservations с циклическим remainder cursor, OVERFLOW (проверка каждые 5 тиков, reclaim после 20 тиков без прогресса) и ROUND_ROBIN (один активный выход, turn advances only on committed extraction). Изменение output set перебалансирует reservation/cursor.
- Сохраняются inventory, mode, reservations, timestamps и оба cursor; некорректные значения clamp-ятся при load. При разрушении block item и stored stack выпадают ровно один раз.
- Оригинальные interactions: обычный клик по горизонтальной стороне переключает OUTPUT/CLOSED; Shift-клик или клик по вертикальной стороне циклят STRICT/OVERFLOW/ROUND_ROBIN. Используются исходные translation keys и параметры click sound. У оригинального Smart Splitter GUI нет — экран не добавлялся.
- Восстановлены исходные shaped recipe, recipe-unlock advancement и loot table, проверенные через runtime RecipeManager.
- Shared paint cartridges поддерживаются непосредственно Smart Splitter: тест подтверждает смену цвета без потери BlockEntity и directional states.

#### Серверные и интеграционные проверки

- GameTests покрывают CLOSED→INPUT только на root commit, nested/root rollback, horizontal extraction probe, вертикальные стороны, запрет insert на OUTPUT, Strict split/remainders/rebalance, reservation-specific extraction, Round Robin commit/rollback, Overflow 20-tick boundary, NBT round-trip и clamp, recipe/advancement/registration, drops ровно один раз и interaction mode cycling.
- Actions #455 добавил два integration GameTests: внешний `ItemStorage.SIDED.find` обнаруживает sided single-slot storage; общий Diamond Paint Cartridge перекрашивает Smart Splitter при сохранении BlockEntity, INPUT/OUTPUT properties и остатка stack.
- Результат #455: `93 GAME TESTS COMPLETE IN 3.461 s`, `All 93 required tests passed`, `BUILD SUCCESSFUL in 1m 3s`.

#### Сравнение визуала с NeoForge

- В curated resource allowlist включены все 36 Smart Splitter model JSON и 9 цветовых textures, исходный multipart blockstate, item model, recipe, advancement и loot.
- Сверены с NeoForge blockstate и base/closed/input/output models; проверенные JSON-файлы совпадают byte-for-byte. Цветовые overlay models наследуют исходные input/output/closed модели и подменяют texture.
- Client GameTest сохраняет 9 base color frames и 8 side overlay frames: INPUT/OUTPUT для NORTH/EAST/SOUTH/WEST. Перед снимком синхронизируются серверный player и локальная client camera; направление взгляда проверяется dot-product assertion.
- Все четыре грани просмотрены в contact sheet. Выступающие connector elements в боковых видах присутствуют и в исходных NeoForge `smart_splitter_input.json`/`smart_splitter_output.json`.
- 30 PNG 854×480 прошли verification в #455: 13 кадров Item Filter/мира и 17 Smart Splitter (9 base colors + 8 side overlays). Client `runClientGameTest`, production `runProductionClientGameTest`, screenshot verification и upload завершились success.
- Visual artifact `oritech-fabric-client-visual` ID `17395091005`, 13,291,660 bytes, SHA-256 `83231661f52703eef1abed9c3d8cb32bfd974485fe0f80d9a93c904bf2a4c935`.

#### Оставшиеся ограничения

- Headless CI с Xvfb/Mesa проверяет рендер, но не физическое воспроизведение click sound через ALSA/native audio device.
- Отдельная screenshot matrix для нескольких одновременно открытых сторон не создана; тест снимает каждый directional overlay по отдельности, при этом multipart blockstate загружается Minecraft.
- Полная окраска связанных controller/multiblock/frame/addon частей всех оригинальных машин остаётся отдельной задачей. Optional FTB Filter System compatibility не реализована.

### Следующий этап

Smart Splitter закрыт как первый полный vertical slice логистики предметов. Продолжать перенос оставшихся оригинальных item-logistics компонентов и интеграций; перед выбором следующей подсистемы сверять Fabric registrations/resources с upstream tree и фиксировать результат по фактическим CI и client screenshots.

## 8. Непереговорные правила работы

- Работать только в `fabric-port/mc-26.1.2-recipes`. Не менять ветку `fabric-port/mc-26.1.2`, upstream или другие ветки без отдельной необходимости.
- Не переписывать механику упрощённым самодельным вариантом, пока оригинальный алгоритм можно перенести. Оригинал в `src/main/java` — эталон для сравнения.
- Не считать наличие класса, успешную компиляцию или регистрацию доказательством полного переноса.
- Использовать GitHub Actions для сборки и автоматических тестов: пользователь работает с Android-планшета.
- Делать небольшие атомарные изменения и коммиты, не отправлять огромные полотна кода/отчётов в чат.
- Не просить пользователя запускать промежуточные сборки и вручную тестировать отдельные машины до окончания переноса всего контента.
- В отчёте всегда отделять: что изменено, что реально проверено, что осталось непроверенным. Не заявлять об успехе тестов без подтверждения из логов Actions.

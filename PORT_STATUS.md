# Oritech → Fabric 26.1.2 — контрольная точка

**Снимок состояния:** 20 декабря 2026 г.  
**Репозиторий:** https://github.com/Bormann64/Oritech-26.1.2-fabric  
**Рабочая ветка:** `fabric-port/mc-26.1.2-recipes`  
**Последний проверенный коммит с кодом:** `38f88336f1b1d6a4f196966002f8a84053be0ad7`  
**Важно:** этот документ добавляется отдельным документационным коммитом поверх указанной ревизии. Он не заменяет проверку актуального HEAD при возобновлении работы.

## 1. Сборка и автоматические игровые тесты

GitHub Actions workflow: [Fabric build](https://github.com/Bormann64/Oritech-26.1.2-fabric/blob/fabric-port/mc-26.1.2-recipes/.github/workflows/build.yml).

Последний проверенный запуск: [Actions run #308 — 50612937102](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50612937102), commit `38f88336f1b1d6a4f196966002f8a84053be0ad7`.

Результат:
- workflow завершился со статусом **success**;
- выполнялась команда `./gradlew build --stacktrace`;
- в логах присутствуют `compileGametestJava` и реальный запуск `runGameTest`;
- сервер GameTest сообщил: **`All 11 required tests passed`**;
- итог сборки: **`BUILD SUCCESSFUL in 1m 7s`**;
- загрузка datapack всё ещё выводит ошибки по неперенесённому контенту: recipe serializer `oritech:centrifuge_fluid`/`oritech:centrifuge`, `oritech:dubious_container`, два Refinery-рецепта `rawsheol/nickel` и `rawsheol/platinum` из-за отсутствующих тегов `c:raw_materials/nickel`/`platinum`, а также loot table `biomass_block` и vanilla jungle leaves из-за незарегистрированных `oritech:biomass_block` и `oritech:banana`. Эти ошибки не сорвали run #308, но остаются отдельными проблемами ресурсов.

Это не только компиляция: серверные игровые тесты действительно запускались в GitHub Actions. При этом текущий охват тестов ограничен перечисленными ниже сценариями.

Артефакты этого запуска:
- `oritech-fabric-build`, ID `17360284943`, размер 6 355 605 байт, SHA-256 `974876f6de4382e85a1c14878891f8ae0f0f1e43118b44f57f237e8e224edfb0`.
- `oritech-fabric-gametest-diagnostics`, ID `17360284946`, размер 603 375 байт, SHA-256 `1907f1aec07679d3c1b10cc07a692595a509d0040a957d1ff1f898548c53d04f`.

Документационный коммит с этим файлом и промтом не меняет Java-код или Gradle-конфигурацию. Run #308 был запущен на коммите `38f88336f1b1d6a4f196966002f8a84053be0ad7`; текущий HEAD может дополнительно содержать только этот документационный коммит.

## 2. Устройство проекта

- `src/fabric/java/rearth/oritech/fabric/` — фактически компилируемая Fabric-реализация.
- `src/gametest/java/rearth/oritech/fabric/gametest/` — отдельный source set серверных GameTests.
- `src/main/java/` — сохранённая оригинальная NeoForge-реализация, оставленная как reference для сверки поведения; корневой `build.gradle` переключает production Java source set на `src/fabric/java`.
- `src/main/resources/` и `src/generated/resources/` — исходные и генерируемые ресурсы с фильтрацией неперенесённого содержимого.

Целевая версия Minecraft — **26.1.2**, Java toolchain — **25**. В `build.gradle` включены серверные GameTests; клиентские GameTests пока отключены (`enableClientGameTests = false`).

## 3. Что уже имеет Fabric-реализацию

В `src/fabric/java/rearth/oritech/fabric/` присутствуют реализации и регистрация следующих групп (наличие кода не означает доказанную полную совместимость с оригиналом):

- **Энергия:** Basic Generator, Energy Pipe и базовые классы приёма/хранения энергии.
- **Машины обработки:** Pulverizer, Powered Furnace, Foundry, Assembler, Tree Cutter, Centrifuge, Bedrock Extractor и Fragment Forge.
- **Жидкости:** Fabric fluid tank/API-адаптеры, custom fluids, Fluid Pipe и взаимодействие с жидкостными контейнерами.
- **Нефтепереработка:** Refinery и Refinery Chamber Modules.
- **Добыча:** Pump и pump trunk.
- **Генерация мира:** resource nodes, oil spring и uranium patch.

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
9. Маршрутизация предметов из исходной бочки через два сегмента Item Pipe в целевую бочку с соблюдением лимита 16 предметов за передачу.

В исходнике сейчас видно десять методов с `@GameTest`, тогда как Fabric runner сообщил об одиннадцати успешно пройденных required tests. Разницу с количеством явно аннотированных методов не трактовать как дополнительный сценарий без проверки внутренних тестов раннера.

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
- Item Pipe, энергетическая сеть, большинство остальных машин и генерация мира;
- клиентские экраны, модели, анимации, рендеринг и сетевое взаимодействие.

Не объявлять механику корректной только потому, что она компилируется. Для каждой подсистемы сравнивать порт с оригинальным поведением в `src/main/java` и добавлять проверки на реальную механику.

Пользователь ещё не проводил личный тест в полном модпаке и планирует делать это после переноса всего контента. Не перекладывать текущую отладку на планшет пользователя.

## 6. Инвентаризация переноса на HEAD 38f8833

Инвентаризация исходников и регистраций проведена по дереву репозитория:

- Оригинальная NeoForge-часть: **509 Java-файлов**; фактически компилируемая Fabric-часть: **62 Java-файла**; серверные GameTests собраны в одном Java-файле.
- В src/main/resources находится **928 JSON-файлов**, в src/generated/resources — **2027 JSON-файлов**. Наличие ресурса в дереве не означает, что он попадает в Fabric runtime: Gradle-фильтры продолжают действовать.
- Fabric уже содержит базовые реализации машин, жидкостной подсистемы, Pump/Refinery и трёх worldgen features. Они имеют разный уровень полноты; считать перенос завершённым только по наличию класса нельзя.
- В текущий runtime recipe allowlist включены только foundry, assembler, pulverizer, fragment_forge, refinery, centrifuge. Отключены деревья atomicforge, biogen, deepdrill, fuelgen, industrial_chiller, laser, lavagen, particle, reactorgen, steamgen.
- Из тегов oritech в runtime сейчас разрешены только resource nodes, cutter logs/leaves и pump infinite fluids. Остальные оригинальные теги, loot tables и advancements в основном исключены, за исключением отдельных curated ресурсов.
- В оригинальном реестре заметно больше контента, чем сейчас зарегистрировано в Fabric: дополнительные генераторы (bio/lava/fuel/steam/solar), Atomic Forge и Industrial Chiller, reactor, accelerator, arcane/augmenter machines, storage и расширенные pipe-компоненты. Их ресурсы и рецепты нельзя включать глобально до переноса соответствующих registry entries.

### Отдельно: фактическое состояние Item Pipe

- Fabric регистрирует `item_pipe`, `item_pipe_connection` и `item_pipe_duct`. Обычная труба и интерфейс используют общую `ItemPipeBlockEntity`; duct — полноразмерный сплошной `Block` без BlockEntity и буфера, как в оригинале.
- `ItemPipeBlock` обновляет соединения с соседним duct; `ItemPipeDuctBlock` обновляет состояния соседних pipe-сегментов при установке и разрушении. `ItemPipeBlockEntity.findEndpoints` включает duct в BFS-поиск сети, поэтому буфер стандартной трубы может передавать предметы через duct к следующему сегменту.
- GameTests проверяют прямой маршрут через два сегмента и отдельный маршрут через duct между двумя сегментами. Для duct проверено отсутствие собственной BlockEntity; run #308 сообщил **11 required tests passed**.
- Loot table duct добавлена в curated runtime resources. Оригинальный рецепт `item_pipe_duct` пока не включён: он ссылается на `oritech:plating` и четыре plating item, которые пока не зарегистрированы в Fabric-порте; не подменять оригинальный рецепт изменённым балансом.
- Оригинальная система всё ещё содержит framed/transparent variants, Item Filter, Smart Splitter и полноценные interface entities с переключаемым extract-side, network cache и визуальным переносом. Эти части не перенесены; текущая BFS-маршрутизация по-прежнему упрощена относительно оригинала.

## 7. Следующий этап разработки

Следующий небольшой шаг — перенести извлекаемую сторону интерфейсной трубы из оригинального `ExtractablePipeConnectionBlock`/`ItemPipeInterfaceEntity`: щелчок по стороне с инвентарём должен переключать её `CONNECTION` ↔ `EXTRACT`, а извлечение должно учитывать только явно выбранные стороны. Добавить GameTest на переключение каждой стороны и на то, что труба забирает предметы с выбранной стороны, не вытягивая их обратно из целевого инвентаря. Пока не добавлять framed/transparent variants, Item Filter или Smart Splitter. Не включать оригинальный рецепт duct до регистрации его plating dependencies; не снимать прочие фильтры ресурсов и recipe trees до появления всех требуемых регистраций и проверок.

## 8. Непереговорные правила работы

- Работать только в `fabric-port/mc-26.1.2-recipes`. Не менять ветку `fabric-port/mc-26.1.2`, upstream или другие ветки без отдельной необходимости.
- Не переписывать механику упрощённым самодельным вариантом, пока оригинальный алгоритм можно перенести. Оригинал в `src/main/java` — эталон для сравнения.
- Не считать наличие класса, успешную компиляцию или регистрацию доказательством полного переноса.
- Использовать GitHub Actions для сборки и автоматических тестов: пользователь работает с Android-планшета.
- Делать небольшие атомарные изменения и коммиты, не отправлять огромные полотна кода/отчётов в чат.
- Не просить пользователя запускать промежуточные сборки и вручную тестировать отдельные машины до окончания переноса всего контента.
- В отчёте всегда отделять: что изменено, что реально проверено, что осталось непроверенным. Не заявлять об успехе тестов без подтверждения из логов Actions.

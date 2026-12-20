# Oritech → Fabric 26.1.2 — контрольная точка

**Снимок состояния:** 20 декабря 2026 г.  
**Репозиторий:** https://github.com/Bormann64/Oritech-26.1.2-fabric  
**Рабочая ветка:** `fabric-port/mc-26.1.2-recipes`  
**Последний проверенный коммит с кодом:** `b714e30b15386b26371dfde0f979a4df6781a183`  
**Важно:** этот документ добавляется отдельным документационным коммитом поверх указанной ревизии. Он не заменяет проверку актуального HEAD при возобновлении работы.

## 1. Сборка и автоматические игровые тесты

GitHub Actions workflow: [Fabric build](https://github.com/Bormann64/Oritech-26.1.2-fabric/blob/fabric-port/mc-26.1.2-recipes/.github/workflows/build.yml).

Последний проверенный запуск: [Actions run #307 — 50612352735](https://github.com/Bormann64/Oritech-26.1.2-fabric/actions/runs/50612352735), commit `b714e30b15386b26371dfde0f979a4df6781a183`.

Результат:
- workflow завершился со статусом **success**;
- выполнялась команда `./gradlew build --stacktrace`;
- в логах присутствуют `compileGametestJava` и реальный запуск `runGameTest`;
- сервер GameTest сообщил: **`All 10 required tests passed`**;
- итог сборки: **`BUILD SUCCESSFUL in 52s`**;
- загрузка datapack всё ещё выводит ошибки по неперенесённому контенту: recipe serializer `oritech:centrifuge_fluid`/`oritech:centrifuge`, `oritech:dubious_container` и два Refinery-рецепта `rawsheol/nickel`, `rawsheol/platinum` из-за отсутствующих тегов `c:raw_materials/nickel` и `c:raw_materials/platinum`. Они не сорвали этот GameTest run, но остаются отдельными проблемами переноса ресурсов.

Это не только компиляция: серверные игровые тесты действительно запускались в GitHub Actions. При этом текущий охват тестов ограничен перечисленными ниже сценариями.

Артефакты этого запуска:
- `oritech-fabric-build`, ID `17359824887`, размер 6 352 518 байт, SHA-256 `acd765ed1aeec3139f36ca65d553d666a6ebc4b2aa639ec48e6e06402509a72a`.
- `oritech-fabric-gametest-diagnostics`, ID `17360706466`, размер 556 721 байт, SHA-256 `5409c0ffc71cfa773bf6c90a68d5eed2528a89a7cb81eb0003649ecbe8a30e3e`.

Документационный коммит с этим файлом и промтом не меняет Java-код или Gradle-конфигурацию. Run #307 был запущен на коммите `b714e30b15386b26371dfde0f979a4df6781a183`; текущий статус HEAD может дополнительно содержать только этот документационный коммит.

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

В исходнике сейчас видно девять методов с `@GameTest`, тогда как лог Fabric runner сообщает о десяти успешно пройденных required tests. Не трактовать расхождение как дополнительное покрытие без проверки регистрации/вывода тестового раннера.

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

## 6. Инвентаризация переноса на HEAD b714e30

Инвентаризация исходников и регистраций проведена по дереву репозитория:

- Оригинальная NeoForge-часть: **509 Java-файлов**; фактически компилируемая Fabric-часть: **61 Java-файл**; серверные GameTests собраны в одном Java-файле.
- В src/main/resources находится **928 JSON-файлов**, в src/generated/resources — **2027 JSON-файлов**. Наличие ресурса в дереве не означает, что он попадает в Fabric runtime: Gradle-фильтры продолжают действовать.
- Fabric уже содержит базовые реализации машин, жидкостной подсистемы, Pump/Refinery и трёх worldgen features. Они имеют разный уровень полноты; считать перенос завершённым только по наличию класса нельзя.
- В текущий runtime recipe allowlist включены только foundry, assembler, pulverizer, fragment_forge, refinery, centrifuge. Отключены деревья atomicforge, biogen, deepdrill, fuelgen, industrial_chiller, laser, lavagen, particle, reactorgen, steamgen.
- Из тегов oritech в runtime сейчас разрешены только resource nodes, cutter logs/leaves и pump infinite fluids. Остальные оригинальные теги, loot tables и advancements в основном исключены, за исключением отдельных curated ресурсов.
- В оригинальном реестре заметно больше контента, чем сейчас зарегистрировано в Fabric: дополнительные генераторы (bio/lava/fuel/steam/solar), Atomic Forge и Industrial Chiller, reactor, accelerator, arcane/augmenter machines, storage и расширенные pipe-компоненты. Их ресурсы и рецепты нельзя включать глобально до переноса соответствующих registry entries.

### Отдельно: фактическое состояние Item Pipe

- Fabric теперь регистрирует `item_pipe` и `item_pipe_connection`, использующие общую `ItemPipeBlockEntity`. Сегмент получил шесть направленных свойств соединений (`0..2`), вычисление straight-состояния и динамическую форму. При выборе состояния размещения инвентарный сосед превращает сегмент в интерфейсный блок; распознаются Minecraft `Container` и Fabric `ItemStorage`.
- Серверный GameTest проверяет маршрут из бочки через два сегмента в другую бочку, выбор интерфейсного сегмента и доставку 24 предметов с лимитом 16 за передачу. **10 required tests passed** в Actions run #307.
- Оригинальная система дополнительно содержит framed/transparent variants, duct, Item Filter, Smart Splitter и полноценные interface entities с переключаемыми extract-side, network cache и визуальным переносом. Эти части ещё не перенесены; текущая BFS-маршрутизация остаётся упрощённой относительно оригинала.

## 7. Следующий этап разработки

Следующий небольшой шаг — перенести `ItemPipeDuctBlock` как отдельный полноразмерный проходной сегмент: регистрация `item_pipe_duct`, его простой pipe-connect behavior и GameTest маршрута через duct. Не добавлять в этот же этап framed/transparent variants, Item Filter или Smart Splitter. После отдельной проверки duct переходить к настройке направлений извлечения интерфейсных сегментов, затем к вариантам трубы, фильтру и splitter. Не снимать фильтры ресурсов и recipe trees до появления всех требуемых регистраций и проверок.

## 8. Непереговорные правила работы

- Работать только в `fabric-port/mc-26.1.2-recipes`. Не менять ветку `fabric-port/mc-26.1.2`, upstream или другие ветки без отдельной необходимости.
- Не переписывать механику упрощённым самодельным вариантом, пока оригинальный алгоритм можно перенести. Оригинал в `src/main/java` — эталон для сравнения.
- Не считать наличие класса, успешную компиляцию или регистрацию доказательством полного переноса.
- Использовать GitHub Actions для сборки и автоматических тестов: пользователь работает с Android-планшета.
- Делать небольшие атомарные изменения и коммиты, не отправлять огромные полотна кода/отчётов в чат.
- Не просить пользователя запускать промежуточные сборки и вручную тестировать отдельные машины до окончания переноса всего контента.
- В отчёте всегда отделять: что изменено, что реально проверено, что осталось непроверенным. Не заявлять об успехе тестов без подтверждения из логов Actions.

# Паттерны проектирования — Draw

Векторный редактор на Java 17 и Swing. Поддерживает линии, прямоугольники, эллипсы, текст и многоугольники, групповое редактирование, отмену и повтор, файлы `.draw` и экспорт PNG.

Итоговая версия находится в `main` и `lab5`. [Проверка связей UML](reports/12-uml.md) · [Архитектура и ограничения](reports/08-architecture.md) · [Проверка требований](reports/10-matrix.md) · [Запуск тестов](reports/09-tests.md)

## Лабораторные работы

| Работа | Содержание |
| --- | --- |
| [ЛР0](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab0) | Исходный проект и UML-диаграммы, выданные преподавателями |
| [ЛР1](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab1) | Анализ проектных ошибок · [Анализ](reports/01-analysis.md) · [Отчёт DOCX](reports/lab1_ermambetov.docx) |
| [ЛР2](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab2) | Отделение модели. Iterator и Observer · [Отчёт](reports/02-model.md) · [Astah](uml/Lab2/Lab2.asta) |
| [ЛР3](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab3) | Command. Undo/Redo · [Отчёт](reports/03-history.md) · [Astah](uml/Lab3/Lab3.asta) |
| [ЛР4](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab4) | MVC. State, Bridge и Tool · [Отчёт](reports/04-mvc.md) · [Astah](uml/Lab4/Lab4.asta) |
| [ЛР5](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab5) | Зачётное задание. Проектирование и реализация многоугольника · [Отчёт](reports/05-credit.md) · [Astah](uml/Lab5/Lab5.asta) |

## Диаграммы

| Этап | Состав и связи | Сценарии |
|---|---|---|
| ЛР2 | [Геометрия](uml/Lab2/geometry.svg) · [Состав модели](uml/Lab2/structure.png) · [Компоненты](uml/Lab2/components.svg) · [Издатель и подписчики](uml/Lab2/subscriptions.svg) | [Подключение панели](uml/Lab2/binding.svg) · [Групповая правка](uml/Lab2/observer.svg) |
| ЛР3 | [Пакеты](uml/Lab3/structure.png) · [История и четыре команды](uml/Lab3/history.svg) | [Отмена удаления](uml/Lab3/undo.svg) · [Переходы между версиями](uml/Lab3/versions.svg) |
| ЛР4 | [Сцена и вывод](uml/Lab4/output.svg) · [MVC](uml/Lab4/components.svg) · [Доступ к модели](uml/Lab4/controller.svg) · [Сериализация и десериализация](uml/Lab4/files.svg) | [Экспорт PNG](uml/Lab4/export.svg) · [Открытие](uml/Lab4/open.svg) · [Ошибка сохранения](uml/Lab4/save.svg) · [Автомат приложения](uml/Lab4/states.svg) |
| ЛР5 | [Состав проекта](uml/Lab5/structure.png) · [Компоненты](uml/Lab5/components.svg) · [Инструмент и строитель](uml/Lab5/polygon.svg) | [Подтверждение и отмена](uml/Lab5/finish.svg) · [Загрузка контура](uml/Lab5/roundtrip.svg) |

ЛР5 объединяет [анализ](uml/Lab5/review.svg), [проектирование](uml/Lab5/classes.svg) и [реализацию](reports/05-credit.md). В каждой папке `uml/Lab2`–`uml/Lab5` есть редактируемый проект Astah. Схема 01 показывает состав пакетов. Для просмотра в браузере рядом лежат экспорт этой схемы в PNG и тематические диаграммы PlantUML в SVG.

## Как подключается новая фигура

[Регистрация](uml/Final/extension.svg) · [От кнопки до вывода](uml/Lab5/dispatch.svg) · [Устройство тестов](uml/Lab5/contracts.svg) · [Сценарий проверки](uml/Lab5/tool-check.svg) · [Разбор по шагам](reports/05-credit.md#подключение-новой-фигуры)

[Polygon](shapes/Polygon.java) проверяет геометрию. [PolygonTool](view/PolygonTool.java) создаёт черновик и выводит готовую фигуру через Ink. [Catalog](setup/Catalog.java) регистрирует инструмент вместе с тегом `poly` и правилами чтения и записи. Палитра получает кнопки из [Tools](view/Tools.java). Общая логика ввода и панель остаются прежними.

Отдельный [эксперимент с ромбом](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/compare/main...experiment-diamond) показывает полный объём изменений для ещё одной фигуры.

## Запуск

Требуется JDK 17 или новее.

Склонируйте репозиторий, откройте проект в IntelliJ IDEA, выберите JDK и отметьте корневую папку как `Sources Root`. Запустите класс `gui.DrawGUI`.

В PowerShell из корня репозитория запустите сборку и тесты, затем редактор.

```powershell
.\build.ps1
java -cp out gui.DrawGUI
```

В Linux и macOS для сборки выполните `sh build.sh`. Для проверки истории всех этапов в полной копии репозитория выполните `python verify.py`.

Многоугольник строится щелчками. Enter или правая кнопка мыши замыкают контур, Esc отменяет ввод.

Исходный редактор Draw — Alex Lagerstedt.

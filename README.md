# Паттерны проектирования — Draw

Векторный графический редактор на Java.

Проект по дисциплине «Паттерны проектирования».

## Лабораторные работы

| Работа | Содержание |
| --- | --- |
| [ЛР0](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab0) | Исходный проект и UML-диаграммы, выданные преподавателями |
| [ЛР1](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab1) | Анализ проектных ошибок · [Анализ](reports/01-analysis.md) · [Отчёт DOCX](reports/lab1_ermambetov.docx) |
| [ЛР2](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab2) | Отделение модели. Iterator и Observer · [Отчёт](reports/02-model.md) · [Astah](uml/Lab2/Lab2.asta) |
| [ЛР3](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab3) | Command. Undo/Redo · [Отчёт](reports/03-history.md) · [Astah](uml/Lab3/Lab3.asta) |
| [ЛР4](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab4) | MVC. State, Bridge и Tool |
| [ЛР5](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab5) | Зачётное задание. Проектирование и реализация многоугольника |

[Состав пакетов ЛР3](uml/Lab3/structure.png) · [Компоненты](uml/Lab3/components.svg) · [Иерархия команд](uml/Lab3/history.svg) · [Отмена группы](uml/Lab3/undo.svg) · [Версии](uml/Lab3/versions.svg)

[Геометрия фигур](uml/Lab2/geometry.svg) · [Команда переноса](reports/03-history.md)

## Запуск

Требуется JDK 17 или новее.

Склонируйте репозиторий, откройте проект в IntelliJ IDEA, выберите JDK и отметьте корневую папку как `Sources Root`. Запустите класс `gui.DrawGUI`.

Для сборки и запуска автоматических тестов в Windows выполните `.\build.ps1` в PowerShell из корня проекта.

Исходный редактор Draw — Alex Lagerstedt.

# Draw · Векторный редактор

Учебный проект по дисциплине «Паттерны проектирования» на основе векторного редактора Draw Алекса Лагерстедта (Alex Lagerstedt).

[Отчёты](reports/) · [Диаграммы UML](uml/)

## Лабораторные работы

| Ветка | Содержание |
|---|---|
| [ЛР0](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab0) | Исходный редактор и шесть сценариев UML |
| [ЛР1](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab1) | Словарь классов и анализ проектных ошибок |
| [ЛР2](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab2) | Модель рисунка, Iterator и Observer |
| [ЛР3](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab3) | Групповые команды, Undo и Redo |
| [ЛР4](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab4) | MVC, State, Bridge и инструменты |
| [ЛР5](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab5) | Проект расширения и итоги рефакторинга · только UML |
| [ЛР6](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab6) | Проект многоугольника и Builder · только UML |
| [ЛР7](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/lab7) | Многоугольник с произвольным числом вершин |

[Итоговая версия](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/main) совпадает с ЛР7. [Эксперимент с ромбом](https://github.com/GaiTimofeevych/DesignPatternsErmambetov2027/tree/experiment-diamond) показывает добавление примитива без правок существующего View.

## Запуск

Нужны JDK 17 или новее, команды `java` и `javac` в PATH и графическая среда для окна Swing. Внешних библиотек нет.

В этих версиях используется исходный редактор. Команды для PowerShell из корня проекта

```powershell
$src = (Get-ChildItem -Recurse -Filter *.java).FullName
javac --release 17 -encoding UTF-8 -d out $src
java -cp out gui.DrawGUI
```

Пример рисунка — [esimerkki.draw](examples/esimerkki.draw).

Ветки содержат версии работ для сдачи. Коммиты фиксируют публикацию этих версий. Исходная история разработки хранится отдельно.

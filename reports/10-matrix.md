# Матрица требований

Сопоставление заданий ЛР0–5 с кодом, диаграммами и проверками.

|Требование|Исходная проблема или риск|Решение|Доказательство|
|---|---|---|---|
|ЛР1, анализ исходного редактора|Связь модели с интерфейсом и ошибки истории|Словарь классов и разбор ошибок|[Отчёт ЛР1](lab1_ermambetov.docx), [схемы](01-analysis.md)|
|Модель без GUI|JPanel хранила слои|logic и shapes, отдельный Pt|verify.py, сборка java.base|
|Геометрия и перенос|Координаты и приращения легко перепутать|Pt, Shift, Bounds и именованные точки|GeometryTest, [схема](../uml/Lab2/geometry.svg)|
|Экспорт PNG|В файл могут попасть рамки выбора|PngExport, Scene, SwingInk и FilesStore|PanelCheck.exportSelection, [экспорт](../uml/Lab4/export.svg)|
|Состав UML|Стрелки расходятся с исходниками|Проверка полей, наследования и зависимостей пакетов|[Правила](12-uml.md), verify_uml.py|
|Итератор и события|Изменяемая коллекция, repaint без данных|Снимок, Subscriber и применение Diff к слоям|AllTests.projection, HistoryTest.replayGroup, Oracle|
|Версии и история|Потеря порядка при Undo|History, четыре команды и два стека|HistoryTest, Stress|
|Инкапсуляция, наследование, полиморфизм|Состояние заливки и поддержка смешиваются|Shape.fillable, filled, checkedCopy, неизменяемые точки|AllTests, PolygonTest, Boundaries|
|MVC, автомат и согласование|Обход через прямой запрос и старые индексы|Controller, Selection, Gesture, Read, Dialogs|AppTest.selection, PanelCheck.palette, [автомат](../uml/Lab4/states.svg)|
|Сериализация и ошибки|Неверный ввод, запись с заменой символов|DrawingWriter, DrawingReader, строгий UTF-8, установка после проверки|AppTest.fileRoundTrip, realDisk, badWriter, recovery|
|Замена интерфейса|Модель зависела от Swing|Ink, Dialogs, Png, FilesStore и headless-ядро|Trace и подмены AppTest. Полный второй GUI не реализован.|
|Инструменты, Builder, произвольные вершины|Кнопки знают типы, число точек фиксировано|Tools, Draft, PolygonTool, единый Catalog|ToolContractTest, PolygonTest, PanelCheck, experiment-diamond|
|Этапы анализа и проектирования ЛР5|Преждевременный перенос Polygon|Только PUML и SVG, итоги в [review](../uml/Lab5/review.svg)|git diff lab4 lab5-design, verify.py|
|Диаграммы классов, последовательностей и компонентов|Смешение исторических и новых имён|Схемы по этапам и итоговым связям|[Диаграммы](../uml/)|
|Все требуемые паттерны|Формальное обозначение без поведения|Роли и демонстрации по каждому паттерну|[Разбор](08-architecture.md)|

## SOLID

|Принцип|Конкретная проверка и граница применимости|
|---|---|
|SRP|ShapeList отвечает за порядок, Drawing за транзакцию, History за историю, DrawFormat за регистрацию, DrawingWriter за запись текста, DrawingReader за восстановление рисунка, FilesStore за доступ к диску. Падение чтения в AppTest не заменяет документ.|
|OCP|В ветке experiment-diamond добавлены два класса и одна регистрация. Существующие файлы view и gui не меняются. Новый графический эффект за пределами Ink может потребовать расширить его.|
|LSP|Обход через Shape сохраняет класс и стиль при переносе. Line и Text игнорируют неприменимую заливку. Ошибочная copy отвергается в Boundaries. Специфические поля проверяются отдельно.|
|ISP|Ink получает операции вывода, Read не даёт правок, ввод подписи нужен только TextTool. Пустые фазы Draft остаются компромиссом.|
|DIP|Controller зависит от Dialogs, FilesStore и Png. AppTest заменяет все три. Пакеты вне gui и тестов собираются без java.desktop.|

[Результаты и порядок проверки](09-tests.md) · [Разбор исправлений](11-review.md)

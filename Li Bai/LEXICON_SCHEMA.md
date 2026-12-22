# Схема словаря «Ли Бо» (`LEXICON_SCHEMA.md`)

Данный документ описывает точный формат файла словаря для приложения **Li Bai (李白)**, чтобы внешний Python-скрипт мог сгенерировать совместимую базу из 15 000–50 000+ слов.

## 1. Расположение и сжатие файла

При первом запуске (на потоке `Dispatchers.IO`, внутри единой транзакции Room пакетами по 500 записей) приложение ищет словарь в следующем порядке:

1. `app/src/main/assets/li_bai_lexicon.json.gz` *(предпочтительно для 15 000–50 000+ слов — читается потоково через `GZIPInputStream` + `JsonReader`)*
2. `app/src/main/assets/li_bai_lexicon.json` *(резервный несжатый вариант)*

Корневая структура файла:
- **JSON-массив объектов** `[ { ... }, { ... } ]` *(рекомендуется, соответствует текущему `li_bai_lexicon.json`)*, **либо**
- **JSON-объект-обёртка** `{ "words": [ { ... }, ... ] }` или `{ "data": [ { ... }, ... ] }`.

Кодировка: **UTF-8** (без BOM или с BOM).

---

## 2. Точная структура записи (`WordEntry`)

Каждая запись в массиве имеет следующие поля:

| Поле | Тип JSON | Обязательность | Описание |
| :--- | :--- | :--- | :--- |
| `id` | `string` | Рекомендуется (уникальный) | Уникальный первичный ключ (`"hsk1_006"`, `"hsk7_014"`). Если отсутствует или пусто, генерируется автоматически. |
| `simplified` | `string` | **Обязательно** | Упрощённое написание иероглифов (`"月"`, `"契合"`). Индексируется в SQLite. |
| `traditional` | `string` | Опционально | Традиционное написание (`"書"`, `"月"`). Если пусто/отсутствует, подставляется `simplified`. |
| `pinyin` | `string` | **Рекомендуется** | Пиньинь со знаками тонов (`"yuè"`, `"qìhé"`). Из него автоматически строится поисковый индекс `pinyinSearch` (без тонов и пробелов, `ü` -> `v`/`u`). |
| `pinyinNumeric` | `string` | Опционально | Пиньинь с цифрами тонов (`"yue4"`, `"qi4he2"`). Если отсутствует, копируется `pinyin`. |
| `hskLevel` | `string` | **Рекомендуется** | Уровень по стандарту HSK 3.0 (точные значения `HskLevel` см. ниже). Индексируется в SQLite. |
| `partOfSpeech` | `string` | Опционально | Часть речи на русском языке (`"сущ."`, `"гл."`, `"прил."`, `"нареч."`, `"мест."`, `"союз"`, `"чэнъюй"`, `"сущ. / гл."`). По умолчанию `"слово"`. |
| `measureWord` | `string \| null` | Опционально | Счётное слово (`"轮 (lún) / 个 (gè)"`) или `null`. |
| `russianTranslation` | `string` | **Обязательно** | Краткий основной перевод для списков и быстрых карточек (`"луна; месяц"`). |
| `detailedMeaning` | `string` | Опционально | Развёрнутое академическое толкование с нумерацией значений и примечаниями. Если отсутствует, подставляется `russianTranslation`. |
| `examples` | `array<ExampleSentence>` | Опционально (рек. 2–3) | Массив примеров употребления в контексте. |

### 2.1. Точные значения `hskLevel` (`enum HskLevel`)

| Значение в JSON | Отображаемая метка в UI |
| :--- | :--- |
| `"HSK_1"` | `HSK 1` |
| `"HSK_2"` | `HSK 2` |
| `"HSK_3"` | `HSK 3` |
| `"HSK_4"` | `HSK 4` |
| `"HSK_5"` | `HSK 5` |
| `"HSK_6"` | `HSK 6` |
| `"HSK_7_9"` | `HSK 7–9` |
| `"EXTRA"` | `Доп.` |

*(Допускаются также альтернативные входные строки вроде `"1"`, `"HSK 1"`, `"7-9"` — `HskLevel.fromString` приведёт их к каноническим значениям, однако для Python-генератора следует использовать точные enum-коды выше.)*

### 2.2. Структура объекта в массиве `examples` (`ExampleSentence`)

| Поле | Тип JSON | Обязательность | Описание |
| :--- | :--- | :--- | :--- |
| `zh` | `string` | **Обязательно** | Китайское предложение-пример. Для корректной работы режима тренировки с пропусками (`Cloze`) рекомендуется, чтобы строка `zh` содержала целевое слово `simplified`. |
| `pinyin` | `string` | Рекомендуется | Транскрипция пиньинь всего предложения. |
| `ru` | `string` | **Обязательно** | Литературный русский перевод предложения. |
| `contextTag` | `string` | Опционально | Тег стиля/сферы: `"Литературный"`, `"Повседневный"`, `"Разговорный"`, `"Деловой"`, `"Книжный"`. По умолчанию `"Контекст"`. |

---

## 3. JSON Schema (Draft 2020-12)

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "LiBaiLexicon",
  "type": "array",
  "items": {
    "type": "object",
    "required": ["id", "simplified", "traditional", "pinyin", "hskLevel", "russianTranslation"],
    "additionalProperties": false,
    "properties": {
      "id": {
        "type": "string",
        "minLength": 1,
        "description": "Уникальный идентификатор записи"
      },
      "simplified": {
        "type": "string",
        "minLength": 1,
        "description": "Упрощённые иероглифы"
      },
      "traditional": {
        "type": "string",
        "minLength": 1,
        "description": "Традиционные иероглифы"
      },
      "pinyin": {
        "type": "string",
        "description": "Пиньинь с диакритикой тонов"
      },
      "pinyinNumeric": {
        "type": "string",
        "description": "Пиньинь с цифровыми обозначениями тонов"
      },
      "hskLevel": {
        "type": "string",
        "enum": ["HSK_1", "HSK_2", "HSK_3", "HSK_4", "HSK_5", "HSK_6", "HSK_7_9", "EXTRA"]
      },
      "partOfSpeech": {
        "type": "string",
        "description": "Часть речи на русском языке"
      },
      "measureWord": {
        "type": ["string", "null"],
        "description": "Счётное слово или null"
      },
      "russianTranslation": {
        "type": "string",
        "minLength": 1,
        "description": "Краткий перевод для списков"
      },
      "detailedMeaning": {
        "type": "string",
        "description": "Подробное словарное толкование"
      },
      "examples": {
        "type": "array",
        "items": {
          "type": "object",
          "required": ["zh", "pinyin", "ru", "contextTag"],
          "additionalProperties": false,
          "properties": {
            "zh": { "type": "string", "minLength": 1 },
            "pinyin": { "type": "string" },
            "ru": { "type": "string", "minLength": 1 },
            "contextTag": { "type": "string" }
          }
        }
      }
    }
  }
}
```

---

## 4. Два эталонных примера из `assets/li_bai_lexicon.json`

```json
[
  {
    "id": "hsk1_006",
    "simplified": "月",
    "traditional": "月",
    "pinyin": "yuè",
    "pinyinNumeric": "yue4",
    "hskLevel": "HSK_1",
    "partOfSpeech": "сущ.",
    "measureWord": "轮 (lún) / 个 (gè)",
    "russianTranslation": "луна; месяц",
    "detailedMeaning": "1. Луна, ночное светило (в поэзии часто символизирует тоску по родине). 2. Календарный месяц.",
    "examples": [
      {
        "zh": "床前明月光，疑是地上霜。",
        "pinyin": "Chuáng qián míng yuè guāng, yí shì dìshàng shuāng.",
        "ru": "У изголовья кровати яркий свет луны — кажется, это иней на земле.",
        "contextTag": "Литературный"
      },
      {
        "zh": "下个月我要去北京旅行。",
        "pinyin": "Xià gè yuè wǒ yào qù Běijīng lǚxíng.",
        "ru": "В следующем месяце я собираюсь поехать в Пекин.",
        "contextTag": "Разговорный"
      }
    ]
  },
  {
    "id": "hsk7_014",
    "simplified": "契合",
    "traditional": "契合",
    "pinyin": "qìhé",
    "pinyinNumeric": "qi4he2",
    "hskLevel": "HSK_7_9",
    "partOfSpeech": "гл. / прил.",
    "measureWord": null,
    "russianTranslation": "гармонично совпадать; быть созвучным",
    "detailedMeaning": "Тонкое, глубокое соответствие душ, идей, формы и содержания (от древних бирок 契, сходящихся половинками).",
    "examples": [
      {
        "zh": "竹纸温和的色调与古诗词的典雅气质完美契合。",
        "pinyin": "Zhúzhǐ wēnhé de sèdiào yǔ gǔshīcí de diǎnyǎ qìzhì wánměi qìhé.",
        "ru": "Тёплый оттенок бамбуковой бумаги идеально созвучен благородному духу классической поэзии.",
        "contextTag": "Литературный"
      },
      {
        "zh": "两位译者在审美理念上高度契合，合作十分默契。",
        "pinyin": "Liǎng wèi yìzhě zài shěnměi lǐniàn shàng gāodù qìhé, hézuò shífēn mòqì.",
        "ru": "Два переводчика удивительно совпадают в эстетических взглядах, и их сотворчество полно взаимопонимания.",
        "contextTag": "Деловой"
      }
    ]
  }
]
```

> Для генерации сжатого файла в Python используйте `gzip.open("app/src/main/assets/li_bai_lexicon.json.gz", "wt", encoding="utf-8")` с `json.dump(entries, f, ensure_ascii=False, separators=(",", ":"))`.

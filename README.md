<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" alt="MYLIST Logo" width="110" />

# MYLIST

**Персональное Android-приложение для ведения списков, форматированных заметок, трекинга кино и аппаратно защищённого хранения паролей**

<p>
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=090B10" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-100%25-7C83FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-00E5FF?style=for-the-badge&logo=jetpackcompose&logoColor=090B10" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Security-AES--256--GCM-FF6B6B?style=for-the-badge&logo=letsencrypt&logoColor=white" alt="AES-256-GCM" />
  <img src="https://img.shields.io/badge/Offline-First-34E89E?style=for-the-badge" alt="Offline First" />
</p>

</div>

---

> [!IMPORTANT]
> **MYLIST** работает полностью автономно без серверов, рекламы и сторонних трекеров. Все данные хранятся локально на устройстве, а чувствительные записи шифруются аппаратным ключом Android KeyStore.

---

## Возможности и шаблоны

Приложение построено вокруг **4 специализированных шаблонов**, которые можно комбинировать на главном экране в виде интерактивной сетки плиток.

### 📝 Заметка (`NOTE`)
* **Режим чтения по умолчанию** — при открытии заметки холст защищён от случайного редактирования и появления клавиатуры; текст удобно читать, а ссылки открываются по нажатию.
* **Режим редактирования по кнопке** — переключатель с иконкой карандаша на верхней панели плавно раскрывает панель инструментов форматирования.
* **Посимвольное форматирование** — **Жирный**, *Курсив*, <u>Подчёркнутый</u>, **7 стилей шрифтов** (*По умолчанию, Cormorant Garamond, Unbounded, Каллиграфия, Узкий Высокий, Печатная машинка, Тонкий Элегант*) и **5 размеров текста** (14–26 пт).
* **Умная работа с текстом** — автоматическое распознавание URL-ссылок, история отмены действий (**Undo** до 35 шагов) и полная очистка с подтверждением.

### 🎬 Кинематограф (`CINEMA`)
* **Цветовые статусы просмотра** — фирменный цветовой индикатор на карточке:
  ![Не просмотрено](https://img.shields.io/badge/Не_просмотрено-EF6B56?style=flat-square&labelColor=EF6B56)
  ![Особый статус](https://img.shields.io/badge/Особый_статус-F7F086?style=flat-square&labelColor=F7F086)
  ![Просмотрено](https://img.shields.io/badge/Просмотрено-45B08C?style=flat-square&labelColor=45B08C)
* **10-звёздочный рейтинг** — быстрое выставление и сброс оценки прямо в карточке фильма.
* **Поиск и фильтрация** — мгновенный поиск по названию, фильтр по категориям (с возможностью добавлять свои) и фильтр по цвету статуса.
* **Интеграция с поиском** — кнопка быстрого поиска информации о фильме в Яндексе в одно касание и поддержка кликабельных ссылок в комментариях.

### 🔐 Пароли (`PASSWORDS`)
* **Аппаратное шифрование `AES-256-GCM`** — все поля шифруются через `AndroidKeyStore`.
* **Защита доступа** — опциональный **4-значный PIN-код** на открытие хранилища и системный запрет на создание скриншотов / запись экрана (`FLAG_SECURE`).
* **8 структурированных полей** — Логин, Почта, Пароль, Секретная фраза, Телефон, Сайт/Ссылка, 2FA/Резервный код, Секретный вопрос/Заметка.
* **Удобство использования** — маскировка секретных полей с переключением видимости, копирование любого поля в один клик с виброоткликом, поиск и фильтрация по категориям.

### ✅ Список (`CHECKLIST`)
* **Автоматическая сортировка** — приоритетные пункты с пометкой **«Важное»** всегда держатся сверху, а выполненные (зачёркнутые) плавно уходят вниз.
* **Быстрый ввод** — создание следующего пункта по кнопке `Enter / Далее` на клавиатуре без лишних нажатий; карточка редактирования целиком поднимается над клавиатурой.
* **Массовые действия** — режим выборочного удаления пунктов и сброс всех отметок в одно нажатие (`×`).

---

## Интерфейс, кастомизация и надёжность

| Модуль | Описание |
| :--- | :--- |
| **🎨 Темы и акценты** | 3 режима темы (**Тёмная** по умолчанию, Светлая, Системная) и 5 цветовых палитр: *Кибер Индиго*, *Изумруд*, *Аметист*, *Янтарь*, *Кобальт*. |
| **🌌 Динамические фоны** | 6 процедурных фонов на `Canvas`: *Волны* (по умолчанию), *Северное сияние*, *Созвездия*, *Кибер-пульс*, *Звёздный поток*, *Минимализм*. |
| **🖐️ Кастомный Drag-and-Drop** | Свободное перетаскивание плиток и ячеек с автопрокруткой у границ экрана и тактильным виброоткликом (`Vibrator`). |
| **💾 Надёжное хранилище** | Локальный JSON с атомарной записью (`.tmp` + автоматическая резервная копия `.bak`) для защиты от сбоев. |
| **📦 Экспорт и Импорт** | Полный перенос всех списков, заметок, категорий и настроек в один `.json`-файл и восстановление на другом устройстве. |

---

## Скриншоты

<table width="100%">
  <tr>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/6437e36a-4a00-4a25-a335-bd50a56bdecb" />
      <br />
    </td>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/02cc3da4-0e31-421b-901d-245ca8d606c3" />
      <br />
    </td>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/04bb8be8-d829-4da5-813d-11bea604cd4b" />
      <br />
    </td>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/cc34db8a-db4a-4910-ad2f-f91fec77d1fb" />
      <br />
    </td>
  </tr>
  
  <tr>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/ac26727e-1d99-4e24-a049-40eb6ffbb772" />
      <br />
    </td>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/9fa940ae-792d-4533-b17f-3cf1ad6293d2" />
      <br />
    </td>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/1fb11081-4f8d-4999-b689-c73927512722" />
      <br />
    </td>
    <td width="25%" align="center">
      <img width="574" height="1280" alt="image" src="https://github.com/user-attachments/assets/76a480a9-906d-43a7-81c4-650a65fd5f66" />
      <br />
    </td>
  </tr>
  
</table>

---

## Архитектура проекта

Весь проект написан на чистом **Kotlin + Jetpack Compose (Material 3)** с минималистичной векторной графикой на `Canvas` без тяжёлых сторонних библиотек:

```text
app/src/main/java/com/example/mylist/
├── MainActivity.kt        # Точка входа, навигация, главный экран, настройки и PIN-код
├── Templates.kt           # Реализация 4 шаблонов (Заметка, Кинематограф, Пароли, Список)
├── UiComponents.kt        # Движок Drag-and-Drop, динамические фоны, Canvas-иконки, диалоги
└── ModelsAndStorage.kt    # Модели данных, цветовые схемы, AES-256-GCM шифрование, JSON-бэкапы
```

---

## Сборка из исходного кода

> [!TIP]
> Для сборки потребуется **Android Studio** (актуальная версия) и **JDK 17+**.

1. Клонируйте репозиторий:
   ```bash
   git clone [https://github.com/USERNAME/MYLIST.git](https://github.com/USERNAME/MYLIST.git)
   ```
2. Откройте проект в **Android Studio** и дождитесь синхронизации Gradle.
3. Выберите устройство или эмулятор и нажмите **Run** (`Shift + F10`), либо соберите Release APK через `Build → Generate Signed Bundle / APK`.

---


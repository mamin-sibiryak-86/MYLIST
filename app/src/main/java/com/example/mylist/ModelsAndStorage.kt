package com.example.mylist

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.widget.Toast
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// ==========================================
// КАРКАС МЕТРИК И ОТСТУПОВ
// ==========================================

object UiSkeletonTokens {
    val ScreenHorizontalPadding = 16.dp
    val TopBarHeight = 64.dp
    val TopBarToContentSpacing = 12.dp
    val NavButtonSize = 44.dp
    val NavButtonSpacing = 8.dp
    val NavIconSize = 22.dp

    val GridColumns = 2
    val GridHorizontalSpacing = 12.dp
    val GridVerticalSpacing = 12.dp
    val GridBottomPadding = 28.dp
    val MainTileHeight = 132.dp
    val MainTileCornerRadius = 18.dp
    val MainTileInternalPadding = 16.dp

    val ListCellHeight = 60.dp
    val ListCellSpacing = 10.dp
    val ListCellCornerRadius = 14.dp
    val ListCellHorizontalPadding = 18.dp
    val ListBottomPadding = 88.dp

    val SearchBarHeight = 52.dp
    val SearchBarCornerRadius = 14.dp
    val SearchBarBottomSpacing = 12.dp
    val NoteToolbarCornerRadius = 14.dp
    val NoteToolbarButtonHeight = 38.dp
    val NoteToolbarButtonCornerRadius = 10.dp

    val DropdownVerticalOffset = 6.dp
    val DropdownCornerRadius = 14.dp
    val FilterDropdownWidth = 240.dp
    val FontDropdownWidth = 216.dp
    val SizeDropdownWidth = 114.dp
    val ContextMenuMinWidth = 196.dp
    val DropdownMaxHeight = 340.dp

    val DialogCornerRadius = 22.dp
    val DialogPadding = 22.dp
    val DialogMaxHeight = 620.dp
    val FieldSpacing = 10.dp
    val SectionSpacing = 12.dp
    val BorderWidthStandard = 1.dp
    val BorderWidthActive = 1.6.dp
}

// ==========================================
// ТЕМЫ, ПАЛИТРЫ И 6 РЕЖИМОВ ДИНАМИЧЕСКОГО ФОНА
// ==========================================

enum class AppThemeMode(val displayName: String) {
    DARK("Тёмная"),
    LIGHT("Светлая"),
    SYSTEM("Системная")
}

enum class AppAccentPalette(
    val displayName: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val glowDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color,
    val glowLight: Color
) {
    CYBER_INDIGO(
        displayName = "Кибер Индиго",
        primaryDark = Color(0xFF7C83FF),
        secondaryDark = Color(0xFF00E5FF),
        glowDark = Color(0xFF4E54C8),
        primaryLight = Color(0xFF434CE6),
        secondaryLight = Color(0xFF0097A7),
        glowLight = Color(0xFF9FA8DA)
    ),
    EMERALD_MATRIX(
        displayName = "Изумруд",
        primaryDark = Color(0xFF34E89E),
        secondaryDark = Color(0xFF00B4DB),
        glowDark = Color(0xFF0F9B6C),
        primaryLight = Color(0xFF0D8A5A),
        secondaryLight = Color(0xFF00838F),
        glowLight = Color(0xFF80CBC4)
    ),
    ROYAL_AMETHYST(
        displayName = "Аметист",
        primaryDark = Color(0xFFC471ED),
        secondaryDark = Color(0xFFF64F59),
        glowDark = Color(0xFF7F00FF),
        primaryLight = Color(0xFF8E24AA),
        secondaryLight = Color(0xFFD81B60),
        glowLight = Color(0xFFCE93D8)
    ),
    SUNSET_AMBER(
        displayName = "Янтарь",
        primaryDark = Color(0xFFFF9966),
        secondaryDark = Color(0xFFFF5E62),
        glowDark = Color(0xFFD35400),
        primaryLight = Color(0xFFE65100),
        secondaryLight = Color(0xFFC62828),
        glowLight = Color(0xFFFFCC80)
    ),
    NORDIC_SLATE(
        displayName = "Кобальт",
        primaryDark = Color(0xFF64B5F6),
        secondaryDark = Color(0xFF90A4AE),
        glowDark = Color(0xFF1E3C72),
        primaryLight = Color(0xFF1565C0),
        secondaryLight = Color(0xFF455A64),
        glowLight = Color(0xFF90CAF9)
    )
}

enum class DynamicBackgroundStyle(val displayName: String) {
    AURORA("Северное сияние"),
    CONSTELLATION("Созвездия"),
    WAVES("Волны"),
    CYBER_PULSE("Кибер-пульс"),
    STARDUST("Звёздный поток"),
    MINIMAL("Минимализм")
}

@Immutable
data class AppearanceSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentPalette: AppAccentPalette = AppAccentPalette.CYBER_INDIGO,
    val backgroundStyle: DynamicBackgroundStyle = DynamicBackgroundStyle.WAVES
)

@Composable
fun buildCustomColorScheme(
    isDark: Boolean,
    palette: AppAccentPalette
): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = Color(0xFF090B10),
            primaryContainer = palette.primaryDark.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFF2F4FF),
            secondary = palette.secondaryDark,
            onSecondary = Color(0xFF090B10),
            secondaryContainer = Color(0xFF191D28).copy(alpha = 0.88f),
            onSecondaryContainer = Color(0xFFEAEFF7),
            background = Color(0xFF0B0D14),
            onBackground = Color(0xFFF3F5FA),
            surface = Color(0xFF141824),
            onSurface = Color(0xFFF3F5FA),
            surfaceVariant = Color(0xFF1E2434),
            onSurfaceVariant = Color(0xFFA6B0C6),
            outline = palette.primaryDark.copy(alpha = 0.45f),
            outlineVariant = Color(0xFF2D354B),
            error = Color(0xFFFF6B6B),
            onError = Color(0xFF1A0505)
        )
    } else {
        lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = Color.White,
            primaryContainer = palette.primaryLight.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF121826),
            secondary = palette.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFFFFF).copy(alpha = 0.90f),
            onSecondaryContainer = Color(0xFF161B26),
            background = Color(0xFFF4F6FB),
            onBackground = Color(0xFF131824),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF131824),
            surfaceVariant = Color(0xFFE7ECF6),
            onSurfaceVariant = Color(0xFF525D73),
            outline = palette.primaryLight.copy(alpha = 0.45f),
            outlineVariant = Color(0xFFD0D8E8),
            error = Color(0xFFD32F2F),
            onError = Color.White
        )
    }
}

// ==========================================
// МОДУЛЬ АППАРАТНОГО ШИФРОВАНИЯ (AES-256-GCM)
// ==========================================

object PasswordCryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "MYLIST_AES_MASTER_KEY"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_SIZE = 12
    private const val TAG_BIT_LENGTH = 128

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingKey != null) {
            return existingKey.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            val combined = ByteArray(iv.size + encryptedBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encryptedBytes, 0, combined, iv.size, encryptedBytes.size)

            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    fun decrypt(encryptedBase64: String): String {
        if (encryptedBase64.isEmpty()) return ""
        return try {
            val combined = Base64.decode(encryptedBase64, Base64.NO_WRAP)
            if (combined.size <= IV_SIZE) return ""

            val iv = combined.copyOfRange(0, IV_SIZE)
            val encryptedBytes = combined.copyOfRange(IV_SIZE, combined.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(TAG_BIT_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)

            String(cipher.doFinal(encryptedBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }
}

// ==========================================
// МОДУЛЬ ЛОКАЛЬНОГО ХРАНЕНИЯ И БЭКАПОВ
// ==========================================

@Immutable
data class PersistedAppState(
    val allLists: List<AppList>,
    val cinemaCategories: List<String>,
    val passwordCategories: List<String>,
    val appearance: AppearanceSettings = AppearanceSettings(),
    val encryptedPinCode: String = ""
)

object LocalAppStorage {
    private const val FILE_NAME = "mylist_release_storage_v1.json"
    private const val TEMP_FILE_NAME = "mylist_release_storage_v1.json.tmp"
    private const val BACKUP_FILE_NAME = "mylist_release_storage_v1.json.bak"

    val defaultCinemaCategories = listOf("Комедия", "Серьезное", "Хоррор", "Триллер")
    val defaultPasswordCategories = listOf(
        "Соц. сети",
        "Почта",
        "Работа",
        "Игры",
        "Банки/ГОС",
        "Учёба",
        "Видео/Медиа",
        "Роутеры"
    )

    @Synchronized
    fun saveState(context: Context, state: PersistedAppState) {
        try {
            val jsonString = serializeState(state, includePlainBackup = false)
            val dir = context.filesDir
            val mainFile = File(dir, FILE_NAME)
            val tempFile = File(dir, TEMP_FILE_NAME)
            val backupFile = File(dir, BACKUP_FILE_NAME)

            FileOutputStream(tempFile).use { fos ->
                fos.write(jsonString.toByteArray(Charsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }

            if (mainFile.exists()) {
                mainFile.copyTo(backupFile, overwrite = true)
            }

            if (!tempFile.renameTo(mainFile)) {
                tempFile.copyTo(mainFile, overwrite = true)
                tempFile.delete()
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    fun loadState(context: Context): PersistedAppState {
        val dir = context.filesDir
        val mainFile = File(dir, FILE_NAME)
        val backupFile = File(dir, BACKUP_FILE_NAME)

        val primaryResult = readFromFile(mainFile)
        if (primaryResult != null) return primaryResult

        val backupResult = readFromFile(backupFile)
        if (backupResult != null) return backupResult

        return PersistedAppState(
            allLists = emptyList(),
            cinemaCategories = defaultCinemaCategories,
            passwordCategories = defaultPasswordCategories,
            appearance = AppearanceSettings(),
            encryptedPinCode = ""
        )
    }

    private fun readFromFile(file: File): PersistedAppState? {
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val raw = file.readText(Charsets.UTF_8)
            deserializeState(raw)
        } catch (_: Exception) {
            null
        }
    }

    fun serializeState(state: PersistedAppState, includePlainBackup: Boolean = false): String {
        val root = JSONObject()

        val appearanceObj = JSONObject().apply {
            put("themeMode", state.appearance.themeMode.name)
            put("accentPalette", state.appearance.accentPalette.name)
            put("backgroundStyle", state.appearance.backgroundStyle.name)
        }
        root.put("appearance", appearanceObj)
        root.put("encryptedPinCode", state.encryptedPinCode)
        if (includePlainBackup) {
            root.put("plainPinBackup", PasswordCryptoManager.decrypt(state.encryptedPinCode))
        }

        val cinemaCatArray = JSONArray()
        state.cinemaCategories.forEach { cinemaCatArray.put(it) }
        root.put("cinemaCategories", cinemaCatArray)

        val passCatArray = JSONArray()
        state.passwordCategories.forEach { passCatArray.put(it) }
        root.put("passwordCategories", passCatArray)

        val listsArray = JSONArray()
        state.allLists.forEach { list ->
            val listObj = JSONObject()
            listObj.put("id", list.id)
            listObj.put("title", list.title)
            listObj.put("template", list.template.name)
            listObj.put("isPinned", list.isPinned)

            val noteObj = JSONObject()
            noteObj.put("text", list.noteContent.text)
            val formatsArray = JSONArray()
            list.noteContent.charFormats.forEach { fmt ->
                val fmtObj = JSONObject()
                fmtObj.put("b", fmt.bold)
                fmtObj.put("i", fmt.italic)
                fmtObj.put("u", fmt.underline)
                fmtObj.put("f", fmt.fontOption.name)
                fmtObj.put("s", fmt.fontSizeSp)
                formatsArray.put(fmtObj)
            }
            noteObj.put("formats", formatsArray)
            listObj.put("noteContent", noteObj)

            val cinemaArray = JSONArray()
            list.cinemaEntries.forEach { entry ->
                val cObj = JSONObject()
                cObj.put("id", entry.id)
                cObj.put("title", entry.title)
                cObj.put("comment", entry.comment)
                cObj.put("color", entry.color.name)
                cObj.put("category", entry.category)
                cObj.put("rating", entry.rating)
                cinemaArray.put(cObj)
            }
            listObj.put("cinemaEntries", cinemaArray)

            val passArray = JSONArray()
            list.passwordEntries.forEach { entry ->
                val pObj = JSONObject()
                pObj.put("id", entry.id)
                pObj.put("title", entry.title)
                pObj.put("encryptedLogin", entry.encryptedLogin)
                pObj.put("encryptedEmail", entry.encryptedEmail)
                pObj.put("encryptedPassword", entry.encryptedPassword)
                pObj.put("encryptedSecretPhrase", entry.encryptedSecretPhrase)
                pObj.put("encryptedPhone", entry.encryptedPhone)
                pObj.put("encryptedWebsite", entry.encryptedWebsite)
                pObj.put("encryptedTwoFactorCode", entry.encryptedTwoFactorCode)
                pObj.put("encryptedSecretQuestion", entry.encryptedSecretQuestion)
                if (includePlainBackup) {
                    pObj.put("plainLogin", PasswordCryptoManager.decrypt(entry.encryptedLogin))
                    pObj.put("plainEmail", PasswordCryptoManager.decrypt(entry.encryptedEmail))
                    pObj.put("plainPassword", PasswordCryptoManager.decrypt(entry.encryptedPassword))
                    pObj.put("plainSecretPhrase", PasswordCryptoManager.decrypt(entry.encryptedSecretPhrase))
                    pObj.put("plainPhone", PasswordCryptoManager.decrypt(entry.encryptedPhone))
                    pObj.put("plainWebsite", PasswordCryptoManager.decrypt(entry.encryptedWebsite))
                    pObj.put("plainTwoFactorCode", PasswordCryptoManager.decrypt(entry.encryptedTwoFactorCode))
                    pObj.put("plainSecretQuestion", PasswordCryptoManager.decrypt(entry.encryptedSecretQuestion))
                }
                pObj.put("category", entry.category)
                passArray.put(pObj)
            }
            listObj.put("passwordEntries", passArray)

            val checkArray = JSONArray()
            list.checklistEntries.forEach { entry ->
                val chObj = JSONObject()
                chObj.put("id", entry.id)
                chObj.put("text", entry.text)
                chObj.put("isChecked", entry.isChecked)
                chObj.put("isImportant", entry.isImportant)
                checkArray.put(chObj)
            }
            listObj.put("checklistEntries", checkArray)

            listsArray.put(listObj)
        }
        root.put("allLists", listsArray)

        return root.toString()
    }

    fun deserializeState(raw: String): PersistedAppState {
        val root = JSONObject(raw)

        val appearanceObj = root.optJSONObject("appearance")
        val themeMode = runCatching {
            AppThemeMode.valueOf(appearanceObj?.optString("themeMode") ?: AppThemeMode.DARK.name)
        }.getOrDefault(AppThemeMode.DARK)
        val accentPalette = runCatching {
            AppAccentPalette.valueOf(
                appearanceObj?.optString("accentPalette") ?: AppAccentPalette.CYBER_INDIGO.name
            )
        }.getOrDefault(AppAccentPalette.CYBER_INDIGO)
        val bgStyle = runCatching {
            DynamicBackgroundStyle.valueOf(
                appearanceObj?.optString("backgroundStyle") ?: DynamicBackgroundStyle.WAVES.name
            )
        }.getOrDefault(DynamicBackgroundStyle.WAVES)

        val rawEncryptedPin = root.optString("encryptedPinCode", "")
        val plainPinBackup = root.optString("plainPinBackup", "")
        val resolvedEncryptedPin = when {
            rawEncryptedPin.isNotEmpty() && PasswordCryptoManager.decrypt(rawEncryptedPin).isNotEmpty() -> rawEncryptedPin
            plainPinBackup.isNotEmpty() -> PasswordCryptoManager.encrypt(plainPinBackup)
            else -> ""
        }

        val cinemaCats = mutableListOf<String>()
        val cinemaCatArray = root.optJSONArray("cinemaCategories")
        if (cinemaCatArray != null) {
            for (i in 0 until cinemaCatArray.length()) {
                val item = cinemaCatArray.optString(i)
                if (item.isNotBlank()) cinemaCats.add(item)
            }
        } else {
            cinemaCats.addAll(defaultCinemaCategories)
        }

        val passCats = mutableListOf<String>()
        val passCatArray = root.optJSONArray("passwordCategories")
        if (passCatArray != null) {
            for (i in 0 until passCatArray.length()) {
                val item = passCatArray.optString(i)
                if (item.isNotBlank()) passCats.add(item)
            }
        } else {
            passCats.addAll(defaultPasswordCategories)
        }

        val lists = mutableListOf<AppList>()
        val listsArray = root.optJSONArray("allLists")
        if (listsArray != null) {
            for (i in 0 until listsArray.length()) {
                val listObj = listsArray.getJSONObject(i)
                val templateName = listObj.optString("template", ListTemplate.CINEMA.name)
                val template = runCatching { ListTemplate.valueOf(templateName) }
                    .getOrDefault(ListTemplate.CINEMA)

                val noteObj = listObj.optJSONObject("noteContent")
                val noteText = noteObj?.optString("text", "") ?: ""
                val formatsList = mutableListOf<CharFormat>()
                val formatsArray = noteObj?.optJSONArray("formats")
                if (formatsArray != null) {
                    for (j in 0 until formatsArray.length()) {
                        val fObj = formatsArray.getJSONObject(j)
                        val fontName = fObj.optString("f", NoteFontOption.DEFAULT.name)
                        val fontOpt = runCatching { NoteFontOption.valueOf(fontName) }
                            .getOrDefault(NoteFontOption.DEFAULT)
                        formatsList.add(
                            CharFormat(
                                bold = fObj.optBoolean("b", false),
                                italic = fObj.optBoolean("i", false),
                                underline = fObj.optBoolean("u", false),
                                fontOption = fontOpt,
                                fontSizeSp = fObj.optInt("s", 16)
                            )
                        )
                    }
                }

                val cinemaEntries = mutableListOf<CinemaEntry>()
                val cinemaArray = listObj.optJSONArray("cinemaEntries")
                if (cinemaArray != null) {
                    for (j in 0 until cinemaArray.length()) {
                        val cObj = cinemaArray.getJSONObject(j)
                        val colorName = cObj.optString("color", CinemaCellColor.RED.name)
                        val color = runCatching { CinemaCellColor.valueOf(colorName) }
                            .getOrDefault(CinemaCellColor.RED)
                        cinemaEntries.add(
                            CinemaEntry(
                                id = cObj.getInt("id"),
                                title = cObj.optString("title", ""),
                                comment = cObj.optString("comment", ""),
                                color = color,
                                category = cObj.optString("category", NO_CATEGORY),
                                rating = cObj.optInt("rating", 0).coerceIn(0, 10)
                            )
                        )
                    }
                }

                fun resolveField(pObj: JSONObject, encKey: String, plainKey: String): String {
                    val enc = pObj.optString(encKey, "")
                    if (enc.isNotEmpty() && PasswordCryptoManager.decrypt(enc).isNotEmpty()) {
                        return enc
                    }
                    val plain = pObj.optString(plainKey, "")
                    return if (plain.isNotEmpty()) PasswordCryptoManager.encrypt(plain) else ""
                }

                val passEntries = mutableListOf<PasswordEntry>()
                val passArray = listObj.optJSONArray("passwordEntries")
                if (passArray != null) {
                    for (j in 0 until passArray.length()) {
                        val pObj = passArray.getJSONObject(j)
                        passEntries.add(
                            PasswordEntry(
                                id = pObj.getInt("id"),
                                title = pObj.optString("title", ""),
                                encryptedLogin = resolveField(pObj, "encryptedLogin", "plainLogin"),
                                encryptedEmail = resolveField(pObj, "encryptedEmail", "plainEmail"),
                                encryptedPassword = resolveField(pObj, "encryptedPassword", "plainPassword"),
                                encryptedSecretPhrase = resolveField(pObj, "encryptedSecretPhrase", "plainSecretPhrase"),
                                encryptedPhone = resolveField(pObj, "encryptedPhone", "plainPhone"),
                                encryptedWebsite = resolveField(pObj, "encryptedWebsite", "plainWebsite"),
                                encryptedTwoFactorCode = resolveField(pObj, "encryptedTwoFactorCode", "plainTwoFactorCode"),
                                encryptedSecretQuestion = resolveField(pObj, "encryptedSecretQuestion", "plainSecretQuestion"),
                                category = pObj.optString("category", NO_CATEGORY)
                            )
                        )
                    }
                }

                val checkEntries = mutableListOf<ChecklistEntry>()
                val checkArray = listObj.optJSONArray("checklistEntries")
                if (checkArray != null) {
                    for (j in 0 until checkArray.length()) {
                        val chObj = checkArray.getJSONObject(j)
                        checkEntries.add(
                            ChecklistEntry(
                                id = chObj.getInt("id"),
                                text = chObj.optString("text", ""),
                                isChecked = chObj.optBoolean("isChecked", false),
                                isImportant = chObj.optBoolean("isImportant", false)
                            )
                        )
                    }
                }

                lists.add(
                    AppList(
                        id = listObj.getInt("id"),
                        title = listObj.optString("title", ""),
                        template = template,
                        isPinned = listObj.optBoolean("isPinned", false),
                        noteContent = NoteContent(
                            text = noteText,
                            charFormats = if (formatsList.size == noteText.length) {
                                formatsList
                            } else {
                                List(noteText.length) { CharFormat() }
                            }
                        ),
                        cinemaEntries = cinemaEntries,
                        passwordEntries = passEntries,
                        checklistEntries = checkEntries
                    )
                )
            }
        }

        return PersistedAppState(
            allLists = lists,
            cinemaCategories = cinemaCats,
            passwordCategories = passCats,
            appearance = AppearanceSettings(
                themeMode = themeMode,
                accentPalette = accentPalette,
                backgroundStyle = bgStyle
            ),
            encryptedPinCode = resolvedEncryptedPin
        )
    }
}

// ==========================================
// МОДЕЛИ ДАННЫХ И ШАБЛОНОВ (@Immutable)
// ==========================================

const val NO_CATEGORY = "Без категории"
const val ALL_CATEGORIES_FILTER = "Все категории"
const val MAX_LIST_TITLE_LENGTH = 15

enum class ListTemplate(val displayName: String, val supportsFilterAndSearch: Boolean) {
    NOTE("Заметка", false),
    CINEMA("Кинематограф", true),
    PASSWORDS("Пароли", true),
    CHECKLIST("Список", false)
}

enum class CinemaCellColor(
    val displayName: String,
    val backgroundColor: Color,
    val contentColor: Color,
    val borderAccent: Color
) {
    RED("Не просмотрено", Color(0xFFEF6B56), Color(0xFF2B0E0A), Color(0xFFFF9E8D)),
    YELLOW("В процессе", Color(0xFFF7F086), Color(0xFF2E2B06), Color(0xFFFFF9B8)),
    GREEN("Просмотрено", Color(0xFF45B08C), Color(0xFF07261B), Color(0xFF7BE3BE))
}

enum class NoteFontOption(
    val label: String,
    val fontFamily: FontFamily,
    val baseScaleX: Float,
    val letterSpacingSp: Float,
    val baseWeight: FontWeight,
    val forceItalicGlyphs: Boolean = false
) {
    DEFAULT(
        label = "По умолчанию",
        fontFamily = FontFamily.SansSerif,
        baseScaleX = 1.0f,
        letterSpacingSp = 0.0f,
        baseWeight = FontWeight.Normal
    ),
    CORMORANT_GARAMOND(
        label = "Cormorant Garamond",
        fontFamily = FontFamily(Typeface.create("serif", Typeface.NORMAL)),
        baseScaleX = 0.93f,
        letterSpacingSp = 0.25f,
        baseWeight = FontWeight.Normal
    ),
    UNBOUNDED(
        label = "Unbounded",
        fontFamily = FontFamily(Typeface.create("sans-serif-medium", Typeface.BOLD)),
        baseScaleX = 1.18f,
        letterSpacingSp = 1.3f,
        baseWeight = FontWeight.ExtraBold
    ),
    CALLIGRAPHY(
        label = "Каллиграфия",
        fontFamily = FontFamily(Typeface.create("serif", Typeface.ITALIC)),
        baseScaleX = 0.97f,
        letterSpacingSp = 0.35f,
        baseWeight = FontWeight.Normal,
        forceItalicGlyphs = true
    ),
    OSWALD_CONDENSED(
        label = "Узкий Высокий",
        fontFamily = FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD)),
        baseScaleX = 0.78f,
        letterSpacingSp = 0.65f,
        baseWeight = FontWeight.Bold
    ),
    COURIER_MONO(
        label = "Печатная машинка",
        fontFamily = FontFamily(Typeface.create("monospace", Typeface.BOLD)),
        baseScaleX = 1.05f,
        letterSpacingSp = 0.9f,
        baseWeight = FontWeight.Medium
    ),
    THIN_MODERN(
        label = "Тонкий Элегант",
        fontFamily = FontFamily(Typeface.create("sans-serif-thin", Typeface.NORMAL)),
        baseScaleX = 1.08f,
        letterSpacingSp = 1.9f,
        baseWeight = FontWeight.Thin
    )
}

val NOTE_FONT_SIZES = listOf(14, 16, 18, 22, 26)

@Immutable
data class CharFormat(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val fontOption: NoteFontOption = NoteFontOption.DEFAULT,
    val fontSizeSp: Int = 16
)

@Immutable
data class NoteContent(
    val text: String = "",
    val charFormats: List<CharFormat> = emptyList()
)

@Immutable
data class CinemaEntry(
    val id: Int,
    val title: String,
    val comment: String = "",
    val color: CinemaCellColor = CinemaCellColor.RED,
    val category: String = NO_CATEGORY,
    val rating: Int = 0
)

@Immutable
data class PasswordEntry(
    val id: Int,
    val title: String,
    val encryptedLogin: String = "",
    val encryptedEmail: String = "",
    val encryptedPassword: String = "",
    val encryptedSecretPhrase: String = "",
    val encryptedPhone: String = "",
    val encryptedWebsite: String = "",
    val encryptedTwoFactorCode: String = "",
    val encryptedSecretQuestion: String = "",
    val category: String = NO_CATEGORY
)

@Immutable
data class ChecklistEntry(
    val id: Int,
    val text: String,
    val isChecked: Boolean = false,
    val isImportant: Boolean = false
)

@Immutable
data class AppList(
    val id: Int,
    val title: String,
    val template: ListTemplate,
    val isPinned: Boolean = false,
    val noteContent: NoteContent = NoteContent(),
    val cinemaEntries: List<CinemaEntry> = emptyList(),
    val passwordEntries: List<PasswordEntry> = emptyList(),
    val checklistEntries: List<ChecklistEntry> = emptyList()
)

// ==========================================
// УТИЛИТЫ ПОИСКА, ССЫЛОК И ПЕРЕМЕЩЕНИЯ ЯЧЕЕК
// ==========================================

private val WHITESPACE_DELIMITERS = charArrayOf(' ', '\t', '\n')

fun matchesSearchQuery(title: String, query: String): Boolean {
    if (query.isBlank()) return true
    val tokens = query.trim().split(*WHITESPACE_DELIMITERS)
    for (i in tokens.indices) {
        val token = tokens[i]
        if (token.isNotEmpty() && !title.contains(token, ignoreCase = true)) {
            return false
        }
    }
    return true
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label скопирован", Toast.LENGTH_SHORT).show()
}

fun openYandexMovieSearch(context: Context, movieTitle: String) {
    val query = movieTitle.trim()
    if (query.isEmpty()) return
    val encoded = Uri.encode(query)
    val url = "https://ya.ru/search/?text=$encoded"
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}

private val WEB_URL_REGEX = Regex(
    pattern = """(?i)\b((?:https?://|www\.)[^\s<>()]+|[a-z0-9.-]+\.(?:ru|com|org|net|io|me|su|рф|info|dev|app|tv|co|ly|gg|xyz)(?:/[^\s<>()]*)?)"""
)

@Immutable
data class DetectedUrlSpan(
    val start: Int,
    val end: Int,
    val url: String
)

fun detectUrlsInText(text: String): List<DetectedUrlSpan> {
    if (text.isEmpty() || (!text.contains('.') && !text.contains("://"))) return emptyList()
    return WEB_URL_REGEX.findAll(text).map { match ->
        val raw = match.value.trimEnd('.', ',', ';', '!', '?', ')', ']', '"', '\'')
        val cleanEnd = match.range.first + raw.length
        DetectedUrlSpan(
            start = match.range.first,
            end = cleanEnd,
            url = raw
        )
    }.filter { it.end > it.start }.toList()
}

fun openWebLink(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return
    val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
    }
}

fun <T> List<T>.swapByIds(fromId: Int, toId: Int, idSelector: (T) -> Int): List<T> {
    if (fromId == toId) return this
    val fromIdx = indexOfFirst { idSelector(it) == fromId }
    val toIdx = indexOfFirst { idSelector(it) == toId }
    if (fromIdx == -1 || toIdx == -1) return this
    val mutable = toMutableList()
    val item = mutable.removeAt(fromIdx)
    mutable.add(toIdx, item)
    return mutable
}

// ==========================================
// МОДУЛЬ ПРЯМОГО ВИБРООТКЛИКА (Vibrator)
// ==========================================

object AppHaptics {
    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    fun tick(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(18L, 150))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        } catch (_: Exception) {
        }
    }

    fun heavy(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(36L, 220))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(36L)
            }
        } catch (_: Exception) {
        }
    }
}
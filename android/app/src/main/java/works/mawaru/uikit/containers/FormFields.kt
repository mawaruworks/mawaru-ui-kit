package works.mawaru.uikit.containers

import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import works.mawaru.uikit.theme.Calendar
import works.mawaru.uikit.theme.CreditCard
import works.mawaru.uikit.theme.Eye
import works.mawaru.uikit.theme.EyeOff
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw
import java.text.DecimalFormatSymbols
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth
import java.util.Currency
import java.util.Locale

/*
 * 用途別の入力欄（spec/README.md の 5.7）。アプリはここから「メールの欄」「パスワードの欄」を選ぶだけでよい。
 * 見た目はどれも MawaruTextField のまま（静けさは iOS）。用途ごとに次のものを、両 OS の決まりに合わせて先に決めてある：
 *   - キーボードの種類と右下のボタン（Next で次の欄へ、最後は Done）
 *   - 自動入力の種類（Android の Autofill。iOS の textContentType に当たる）
 *   - 自動の大文字・自動修正のあり・なし
 *   - 打てる文字の制限と、見た目だけの区切り（電話・カード・金額。値そのものは数字だけのまま）
 *   - 確かめ方とエラーの文（欄を離れたあとに出す。直したらすぐ消える）
 * 値は TextFieldState で持つ（rememberTextFieldState()）。送るときは FormRules で全体を確かめる。
 */

/** 用途ごとの確かめ方。欄が出すエラーと同じ文を返す（null なら OK）。送信ボタンで全体を確かめるのにも使う */
object FormRules {
    fun required(s: String, what: String): String? = if (s.isBlank()) "Enter $what" else null

    fun email(s: String): String? = when {
        s.isBlank() -> "Enter your email"
        !Patterns.EMAIL_ADDRESS.matcher(s.trim()).matches() -> "Enter a full email address, like name@example.com"
        else -> null
    }

    fun newPassword(s: String): String? = when {
        s.isEmpty() -> "Create a password"
        s.length < 8 -> "Use at least 8 characters"
        else -> null
    }

    fun password(s: String): String? = if (s.isEmpty()) "Enter your password" else null

    fun phone(s: String, required: Boolean = true): String? {
        val digits = s.count { it.isDigit() }
        return when {
            digits == 0 -> if (required) "Enter your phone number" else null
            digits < 7 -> "Enter a full phone number"
            else -> null
        }
    }

    fun url(s: String): String? = when {
        s.isBlank() -> "Enter a web address"
        !Patterns.WEB_URL.matcher(s.trim()).matches() -> "Enter a web address, like example.com"
        else -> null
    }

    fun cardNumber(digits: String): String? = when {
        digits.isEmpty() -> "Enter your card number"
        digits.length < 13 || !luhn(digits) -> "Check your card number"
        else -> null
    }

    fun cardExpiry(digits: String, today: LocalDate = LocalDate.now()): String? {
        if (digits.isEmpty()) return "Enter the expiry date"
        if (digits.length < 4) return "Enter the month and year, like 08/29"
        val month = digits.take(2).toInt()
        if (month !in 1..12) return "Enter a month from 01 to 12"
        val ym = YearMonth.of(2000 + digits.drop(2).toInt(), month)
        return if (ym.isBefore(YearMonth.from(today))) "This card has expired" else null
    }

    fun cardCvc(digits: String, length: Int): String? = when {
        digits.isEmpty() -> "Enter the security code"
        digits.length < length -> "Enter all $length digits"
        else -> null
    }

    fun birthDate(digits: String, today: LocalDate = LocalDate.now()): String? {
        if (digits.isEmpty()) return "Enter your date of birth"
        val date = parseBirthDate(digits) ?: return "Enter a real date, like 04/18/1990"
        return when {
            date.isAfter(today) -> "Date of birth can’t be in the future"
            date.isBefore(today.minusYears(120)) -> "Enter a real date, like 04/18/1990"
            else -> null
        }
    }

    fun luhn(digits: String): Boolean {
        var sum = 0
        digits.reversed().forEachIndexed { i, ch ->
            var d = ch - '0'
            if (i % 2 == 1) { d *= 2; if (d > 9) d -= 9 }
            sum += d
        }
        return sum % 10 == 0
    }
}

/* ---------- 共通のしくみ ---------- */

/** 数字だけ残す（貼り付けた「4242 4242 …」や「(555) 123-4567」も数字だけになる）。[extra] の文字も残す */
private fun digitsOnly(max: Int, extra: String = ""): InputTransformation = InputTransformation {
    val raw = asCharSequence()
    val kept = buildString { raw.forEach { if (it.isDigit() || it in extra) append(it) } }.take(max)
    if (kept != raw.toString()) replace(0, length, kept)
}

/** 見た目だけの区切りを入れる。[formatted] から区切りを抜いたものが今の値と同じときだけ（違えば何もしない） */
private fun TextFieldBuffer.insertSeparators(formatted: String, keep: (Char) -> Boolean = { it.isDigit() || it == '+' }) {
    val raw = asCharSequence().toString()
    if (formatted.filter(keep) != raw) return
    var i = 0
    for (ch in formatted) {
        if (i < length && asCharSequence()[i] == ch) i++ else { insert(i, ch.toString()); i++ }
    }
}

/** 区切りを決まった位置に入れる（4-4-4-4、MM/YY など）。[groups] は区切るまでの桁数 */
private fun TextFieldBuffer.groupBy(groups: List<Int>, separator: String) {
    var pos = 0
    var inserted = 0
    for (g in groups.dropLast(1)) {
        pos += g
        val at = pos + inserted
        if (at < length) { insert(at, separator); inserted += separator.length } else break
    }
}

private fun keyboard(
    type: KeyboardType,
    ime: ImeAction,
    caps: KeyboardCapitalization = KeyboardCapitalization.None,
    autoCorrect: Boolean = false,
) = KeyboardOptions(capitalization = caps, autoCorrectEnabled = autoCorrect, keyboardType = type, imeAction = ime)

/** 欄の右の小さな丸いアイコンボタン（パスワードを見せる・カレンダーを開く） */
@Composable
private fun FieldIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(MawaruTokens.Layout.iconButton)) {
        Icon(icon, contentDescription = label, tint = Mw.colors.inkSub, modifier = Modifier.size(MawaruTokens.Layout.buttonIcon))
    }
}

@Composable
private fun FieldLeadingIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = Mw.colors.inkSub, modifier = Modifier.size(MawaruTokens.Layout.buttonIcon))
}

/* ---------- メール ---------- */

/**
 * メールアドレス。@ のあるキーボード、自動修正・自動の大文字なし。
 * 自動入力は「メール」＋「ログインの名前」（[newAccount] なら新しいアカウントの名前として保存される）
 */
@Composable
fun EmailField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Email",
    supporting: String? = null,
    newAccount: Boolean = false,
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onKeyboardAction: KeyboardActionHandler? = null,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = "name@example.com",
    supporting = supporting,
    validate = FormRules::email,
    showErrors = showErrors,
    keyboardOptions = keyboard(KeyboardType.Email, imeAction),
    onKeyboardAction = onKeyboardAction,
    inputTransformation = InputTransformation { if (asCharSequence().any { it.isWhitespace() }) replace(0, length, asCharSequence().filterNot { it.isWhitespace() }.toString()) },
    contentType = ContentType.EmailAddress + if (newAccount) ContentType.NewUsername else ContentType.Username,
)

/* ---------- パスワード ---------- */

/**
 * パスワード。伏せ字は Android 標準（打った最後の1文字だけ一瞬見える）、右の目のアイコンで見せる・隠す（M3。iOS にはない）。
 * [new] = 新しく作るパスワード：自動入力は「新しいパスワード」（パスワード管理が強いものを提案できる）、
 * 下に強さの目盛り（4段、文字色）と「8文字以上」の説明。× の消すボタンは付けない（iOS と同じ）
 */
@Composable
fun PasswordField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    new: Boolean = false,
    label: String = "Password",
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val text = state.text.toString()
    MawaruTextField(
        state, modifier,
        label = label,
        placeholder = if (new) "At least 8 characters" else null,
        supporting = if (new && text.isEmpty()) "Use 8 or more characters. A mix of letters, numbers and symbols is stronger." else null,
        validate = if (new) FormRules::newPassword else FormRules::password,
        showErrors = showErrors,
        keyboardOptions = keyboard(KeyboardType.Password, imeAction),
        onKeyboardAction = onKeyboardAction,
        contentType = if (new) ContentType.NewPassword else ContentType.Password,
        secure = true,
        revealed = revealed,
        clearable = false,
        trailing = {
            FieldIconButton(
                if (revealed) MawaruIcons.EyeOff else MawaruIcons.Eye,
                if (revealed) "Hide password" else "Show password",
            ) { revealed = !revealed }
        },
        below = if (new && text.isNotEmpty()) ({ PasswordStrength(text) }) else null,
    )
}

/** 0〜4。長さ（8・12）、大文字と小文字、数字、記号で数える */
fun passwordStrength(s: String): Int {
    if (s.length < 8) return if (s.isEmpty()) 0 else 1
    var score = 1
    if (s.length >= 12) score++
    if (s.any { it.isUpperCase() } && s.any { it.isLowerCase() }) score++
    if (s.any { it.isDigit() } && s.any { !it.isLetterOrDigit() }) score++
    return score.coerceAtMost(4)
}

/** 強さの目盛り：4本の細い棒（入っている分は文字色、残りは track）と、右に言葉。赤・緑は使わない */
@Composable
private fun PasswordStrength(password: String) {
    val c = Mw.colors
    val score = passwordStrength(password)
    val word = listOf("", "Weak", "Fair", "Good", "Strong")[score]
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = MawaruTokens.Space.l, end = MawaruTokens.Space.l, top = MawaruTokens.Space.s)
            .semantics(mergeDescendants = true) { contentDescription = "Password strength: $word" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.xs),
    ) {
        repeat(4) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(MawaruTokens.Space.xs)
                    .clip(CircleShape)
                    .background(if (i < score) c.ink else c.track),
            )
        }
        Text(word, style = MaterialTheme.typography.bodyMedium, color = c.inkSub, modifier = Modifier.padding(start = MawaruTokens.Space.s))
    }
}

/* ---------- 電話 ---------- */

/** 電話番号の区切りに使う国（SIM・回線の国、なければ端末の地域） */
@Composable
private fun phoneCountry(): String {
    val context = LocalContext.current
    return remember {
        val tm = context.getSystemService(TelephonyManager::class.java)
        (tm?.networkCountryIso?.takeIf { it.isNotBlank() } ?: tm?.simCountryIso?.takeIf { it.isNotBlank() } ?: Locale.getDefault().country)
            .ifBlank { "US" }.uppercase(Locale.ROOT)
    }
}

/**
 * 電話番号。数字のキーボード、自動入力は「電話番号」。
 * 区切り（090-1234-5678、(555) 123-4567 など）は Android 標準の PhoneNumberUtils でその国の書き方に。値は数字と + だけ
 */
@Composable
fun PhoneField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Phone",
    required: Boolean = true,
    supporting: String? = null,
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val country = phoneCountry()
    MawaruTextField(
        state, modifier,
        label = if (required) label else "$label (optional)",
        placeholder = PhoneNumberUtils.formatNumber(if (country == "JP") "09012345678" else "2015550123", country) ?: "Phone number",
        supporting = supporting,
        validate = { FormRules.phone(it, required) },
        showErrors = showErrors,
        keyboardOptions = keyboard(KeyboardType.Phone, imeAction),
        onKeyboardAction = onKeyboardAction,
        inputTransformation = digitsOnly(16, extra = "+"),
        outputTransformation = OutputTransformation {
            val raw = asCharSequence().toString()
            if (raw.count { it.isDigit() } >= 4) {
                PhoneNumberUtils.formatNumber(raw, country)?.let { insertSeparators(it) }
            }
        },
        contentType = ContentType.PhoneNumber,
    )
}

/* ---------- 名前 ---------- */

enum class NamePart(val label: String, val placeholder: String, val type: ContentType) {
    Full("Full name", "Your name", ContentType.PersonFullName),
    First("First name", "First", ContentType.PersonFirstName),
    Last("Last name", "Last", ContentType.PersonLastName),
}

/** 名前。単語の頭を自動で大文字、自動修正なし（名前を別の単語に直さない）。自動入力は名前の部分ごと */
@Composable
fun NameField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    part: NamePart = NamePart.Full,
    label: String = part.label,
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = part.placeholder,
    validate = { FormRules.required(it, "your ${part.label.lowercase()}") },
    showErrors = showErrors,
    keyboardOptions = keyboard(KeyboardType.Text, imeAction, KeyboardCapitalization.Words),
    contentType = part.type,
)

/* ---------- 住所 ---------- */

enum class AddressPart(val label: String, val placeholder: String, val type: ContentType, val required: Boolean = true) {
    Street("Address", "Street and number", ContentType.AddressStreet),
    Line2("Apartment, suite", "Optional", ContentType.AddressAuxiliaryDetails, required = false),
    City("City", "City", ContentType.AddressLocality),
    Region("State", "State or province", ContentType.AddressRegion),
    PostalCode("Postal code", "ZIP", ContentType.PostalCode),
}

/** 住所の1行。郵便番号は英字も打てるキーボードで、すべて大文字（英国・カナダの形にも合う） */
@Composable
fun AddressField(
    state: TextFieldState,
    part: AddressPart,
    modifier: Modifier = Modifier,
    label: String = part.label,
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = part.placeholder,
    validate = if (part.required) ({ FormRules.required(it, part.label.lowercase()) }) else null,
    showErrors = showErrors,
    keyboardOptions = keyboard(
        KeyboardType.Text, imeAction,
        if (part == AddressPart.PostalCode) KeyboardCapitalization.Characters else KeyboardCapitalization.Words,
    ),
    inputTransformation = if (part == AddressPart.PostalCode) InputTransformation.maxLength(10) else null,
    contentType = part.type,
)

/* ---------- 数値・金額 ---------- */

/**
 * 数値。[decimals] が 0 なら整数のキーボード、1 以上なら小数点つき。前に [prefix]（$ など）、後ろに [suffix]（kg など）。
 * 3桁ごとの区切りと小数点は端末の地域の書き方（見た目だけ。値は区切りなし）
 */
@Composable
fun NumberField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = "0",
    prefix: String? = null,
    suffix: String? = null,
    decimals: Int = 0,
    maxDigits: Int = 9,
    supporting: String? = null,
    validate: ((String) -> String?)? = null,
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) {
    val symbols = remember { DecimalFormatSymbols.getInstance() }
    val point = symbols.decimalSeparator
    val group = symbols.groupingSeparator
    MawaruTextField(
        state, modifier,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        validate = validate,
        showErrors = showErrors,
        keyboardOptions = keyboard(if (decimals > 0) KeyboardType.Decimal else KeyboardType.Number, imeAction),
        inputTransformation = InputTransformation {
            val raw = asCharSequence().toString()
            val sb = StringBuilder()
            var seenPoint = false
            var intDigits = 0
            var fracDigits = 0
            for (ch in raw) {
                when {
                    ch.isDigit() && !seenPoint && intDigits < maxDigits -> { sb.append(ch); intDigits++ }
                    ch.isDigit() && seenPoint && fracDigits < decimals -> { sb.append(ch); fracDigits++ }
                    (ch == point || ch == '.' || ch == ',') && decimals > 0 && !seenPoint && ch != group -> {
                        seenPoint = true; sb.append(if (intDigits == 0) "0$point" else point.toString())
                    }
                }
            }
            if (sb.toString() != raw) replace(0, length, sb.toString())
        },
        outputTransformation = OutputTransformation {
            val raw = asCharSequence().toString()
            val intLen = raw.indexOf(point).let { if (it < 0) raw.length else it }
            var i = intLen - 3
            while (i > 0) { insert(i, group.toString()); i -= 3 }
        },
        prefix = prefix,
        suffix = suffix,
    )
}

/** 金額。通貨の記号と小数の桁は端末の地域の通貨から（$ と 2桁、¥ と 0桁 など） */
@Composable
fun AmountField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Amount",
    currency: Currency = remember { runCatching { Currency.getInstance(Locale.getDefault()) }.getOrElse { Currency.getInstance("USD") } },
    supporting: String? = null,
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = NumberField(
    state, modifier,
    label = label,
    prefix = currency.symbol,
    decimals = currency.defaultFractionDigits.coerceAtLeast(0),
    supporting = supporting,
    validate = { if (it.isEmpty() || it.trimEnd('0', '.', ',').isEmpty()) "Enter an amount" else null },
    showErrors = showErrors,
    imeAction = imeAction,
)

/* ---------- URL ---------- */

/** ウェブのアドレス。/ と .com のあるキーボード、自動修正・自動の大文字なし */
@Composable
fun UrlField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Website",
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = "example.com",
    validate = FormRules::url,
    showErrors = showErrors,
    keyboardOptions = keyboard(KeyboardType.Uri, imeAction),
)

/* ---------- ワンタイムコード ---------- */

/**
 * SMS やメールで届く確認コード。見た目は1桁ずつの箱（どちらの OS にも標準はないが、よく見る形）、
 * 中身は1つの欄なので、貼り付け・SMS からの自動入力（Android の Autofill。iOS の oneTimeCode に当たる）がそのまま効く。
 * 全部そろったら [onComplete]
 */
@Composable
fun OneTimeCodeField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    length: Int = 6,
    error: String? = null,
    onComplete: (String) -> Unit = {},
) {
    val c = Mw.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(state, length) {
        snapshotFlow { state.text.toString() }.collect { if (it.length == length) onComplete(it) }
    }
    FieldColumn(modifier, label = null, below = error, isError = error != null) {
        BasicTextField(
            state = state,
            inputTransformation = digitsOnly(length),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interaction,
            cursorBrush = SolidColor(c.accent.copy(alpha = 0f)),
            textStyle = MaterialTheme.typography.titleLarge.copy(color = c.ink.copy(alpha = 0f)),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentType = ContentType.SmsOtpCode },
            decorator = { inner ->
                val text = state.text
                Box {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.s)) {
                        repeat(length) { i ->
                            val current = focused && (i == text.length || (i == length - 1 && text.length == length))
                            val shape = RoundedCornerShape(MawaruTokens.Radius.row)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = MawaruTokens.Layout.fieldHeight + MawaruTokens.Space.xs)
                                    .clip(shape)
                                    .background(c.card)
                                    .border(
                                        MawaruTokens.Layout.fieldBorder,
                                        when { error != null -> c.danger; current -> c.ink; else -> c.card },
                                        shape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (i < text.length) {
                                    Text(text[i].toString(), style = MaterialTheme.typography.titleLarge, color = c.ink, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                    // 本当の欄は透明にして重ねる（カーソル・選択・貼り付けのメニューは Android 標準）
                    Box(Modifier.matchParentSize().alpha(0f), contentAlignment = Alignment.CenterStart) { inner() }
                }
            },
        )
    }
}

/* ---------- カード ---------- */

enum class CardBrand(val label: String, val groups: List<Int>, val cvc: Int = 3) {
    Visa("Visa", listOf(4, 4, 4, 4, 3)),
    Mastercard("Mastercard", listOf(4, 4, 4, 4)),
    Amex("American Express", listOf(4, 6, 5), cvc = 4),
    Discover("Discover", listOf(4, 4, 4, 4, 3)),
    Jcb("JCB", listOf(4, 4, 4, 4, 3)),
    Unknown("", listOf(4, 4, 4, 4, 3)),
    ;

    companion object {
        fun of(digits: String): CardBrand {
            val two = digits.take(2).toIntOrNull() ?: -1
            val four = digits.take(4).toIntOrNull() ?: -1
            return when {
                digits.startsWith("4") -> Visa
                two in 51..55 || four in 2221..2720 -> Mastercard
                two == 34 || two == 37 -> Amex
                digits.startsWith("6011") || two == 65 -> Discover
                two == 35 -> Jcb
                else -> Unknown
            }
        }
    }
}

/**
 * カード番号。数字のキーボード、自動入力は「カード番号」（Google Pay などに保存したカードが出る）。
 * 4桁ずつの区切り（American Express は 4-6-5）、右に会社の名前（ロゴは使わない）、Luhn で打ち間違いを見つける
 */
@Composable
fun CardNumberField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Card number",
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) {
    val brand = CardBrand.of(state.text.toString())
    MawaruTextField(
        state, modifier,
        label = label,
        placeholder = "1234 5678 9012 3456",
        validate = FormRules::cardNumber,
        showErrors = showErrors,
        keyboardOptions = keyboard(KeyboardType.Number, imeAction),
        inputTransformation = digitsOnly(19),
        outputTransformation = OutputTransformation { groupBy(CardBrand.of(asCharSequence().toString()).groups, " ") },
        contentType = ContentType.CreditCardNumber,
        clearable = false,
        leading = { FieldLeadingIcon(MawaruIcons.CreditCard) },
        suffix = brand.label.takeIf { it.isNotEmpty() },
    )
}

/** 有効期限。MM/YY の形で、/ は自動で入る。過ぎた月はエラー */
@Composable
fun CardExpiryField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Expiry",
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = "MM/YY",
    validate = { FormRules.cardExpiry(it) },
    showErrors = showErrors,
    keyboardOptions = keyboard(KeyboardType.Number, imeAction),
    inputTransformation = digitsOnly(4),
    outputTransformation = OutputTransformation { groupBy(listOf(2, 2), "/") },
    contentType = ContentType.CreditCardExpirationDate,
    clearable = false,
)

/** セキュリティコード。桁数はカードの会社に合わせる（American Express は 4、ほかは 3） */
@Composable
fun CardCvcField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    brand: CardBrand = CardBrand.Unknown,
    label: String = "Security code",
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = if (brand.cvc == 4) "4 digits" else "3 digits",
    validate = { FormRules.cardCvc(it, brand.cvc) },
    showErrors = showErrors,
    keyboardOptions = keyboard(KeyboardType.NumberPassword, imeAction),
    inputTransformation = digitsOnly(brand.cvc),
    contentType = ContentType.CreditCardSecurityCode,
    clearable = false,
)

/* ---------- 生年月日 ---------- */

/** MMDDYYYY の数字から日付へ（ありえない日なら null） */
fun parseBirthDate(digits: String): LocalDate? {
    if (digits.length != 8) return null
    return try {
        LocalDate.of(digits.substring(4).toInt(), digits.take(2).toInt(), digits.substring(2, 4).toInt())
    } catch (_: DateTimeException) {
        null
    }
}

fun LocalDate.toBirthDigits(): String = "%02d%02d%04d".format(monthValue, dayOfMonth, year)

/**
 * 生年月日。数字を打つと MM/DD/YYYY の / が自動で入る（M3 の日付の入力欄と同じ考え方。何十年も前の日はカレンダーより打つ方が速い）。
 * 右のカレンダーのアイコンで [onOpenCalendar]（ピッカーの DatePickerSheet を開く）。自動入力は「生年月日」
 */
@Composable
fun DateOfBirthField(
    state: TextFieldState,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Date of birth",
    showErrors: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = "MM/DD/YYYY",
    validate = { FormRules.birthDate(it) },
    showErrors = showErrors,
    keyboardOptions = keyboard(KeyboardType.Number, imeAction),
    inputTransformation = digitsOnly(8),
    outputTransformation = OutputTransformation { groupBy(listOf(2, 2, 4), "/") },
    contentType = ContentType.BirthDateFull,
    clearable = false,
    trailing = { FieldIconButton(MawaruIcons.Calendar, "Choose from calendar", onOpenCalendar) },
)

/* ---------- メモ ---------- */

/** 複数行のメモ。文の頭を自動で大文字・自動修正あり、[maxLength] まで。右下に文字数（M3。iOS にはない） */
@Composable
fun NoteField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Note",
    placeholder: String = "Write something…",
    maxLength: Int = 280,
    minLines: Int = 4,
) = MawaruTextField(
    state, modifier,
    label = label,
    placeholder = placeholder,
    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = minLines),
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = true, keyboardType = KeyboardType.Text),
    inputTransformation = InputTransformation.maxLength(maxLength),
    counter = "${state.text.length} / $maxLength",
)

/* ---------- 検索 ---------- */

/** 検索。左に虫めがね、キーボードの右下は「検索」。押すと [onSearch]（キーボードは閉じる） */
@Composable
fun SearchField(
    state: TextFieldState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
) = MawaruTextField(
    state, modifier,
    placeholder = placeholder,
    keyboardOptions = keyboard(KeyboardType.Text, ImeAction.Search, autoCorrect = true),
    onKeyboardAction = { performDefault -> onSearch(state.text.toString()); performDefault() },
    leading = { FieldLeadingIcon(MawaruIcons.Search) },
)

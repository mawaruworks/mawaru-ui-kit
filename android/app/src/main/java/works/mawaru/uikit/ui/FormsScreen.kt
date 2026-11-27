package works.mawaru.uikit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import works.mawaru.uikit.containers.AddressField
import works.mawaru.uikit.containers.AddressPart
import works.mawaru.uikit.containers.AmountField
import works.mawaru.uikit.containers.ButtonKind
import works.mawaru.uikit.containers.ButtonSize
import works.mawaru.uikit.containers.CardBrand
import works.mawaru.uikit.containers.CardCvcField
import works.mawaru.uikit.containers.CardExpiryField
import works.mawaru.uikit.containers.CardNumberField
import works.mawaru.uikit.containers.DateOfBirthField
import works.mawaru.uikit.containers.EmailField
import works.mawaru.uikit.containers.FormRules
import works.mawaru.uikit.containers.MawaruButton
import works.mawaru.uikit.containers.MawaruEmptyState
import works.mawaru.uikit.containers.MawaruFrame
import works.mawaru.uikit.containers.NameField
import works.mawaru.uikit.containers.NamePart
import works.mawaru.uikit.containers.NoteField
import works.mawaru.uikit.containers.NumberField
import works.mawaru.uikit.containers.OneTimeCodeField
import works.mawaru.uikit.containers.PasswordField
import works.mawaru.uikit.containers.PhoneField
import works.mawaru.uikit.containers.SearchField
import works.mawaru.uikit.containers.UrlField
import works.mawaru.uikit.containers.parseBirthDate
import works.mawaru.uikit.containers.toBirthDigits
import works.mawaru.uikit.theme.Lock
import works.mawaru.uikit.theme.MawaruIcons
import works.mawaru.uikit.theme.MawaruTokens
import works.mawaru.uikit.theme.Mw

val SampleCountries = listOf(
    "Australia", "Brazil", "Canada", "China", "France", "Germany", "India", "Indonesia", "Italy", "Japan",
    "Mexico", "Netherlands", "New Zealand", "Singapore", "South Korea", "Spain", "Sweden", "Switzerland",
    "Taiwan", "Thailand", "United Kingdom", "United States", "Vietnam",
)

/**
 * 入力欄の形の「一覧から選ぶ」入口（国など、8個以上）。見た目はキットの入力欄と同じ面で、右に ›。
 * 押すとピッカーの ListPickerSheet を開く（選んだらすぐ閉じる）
 */
@Composable
fun PickerField(label: String, value: String?, placeholder: String, onClick: () -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    val c = Mw.colors
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = c.inkSub, modifier = Modifier.padding(start = MawaruTokens.Space.l, bottom = MawaruTokens.Space.s))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = MawaruTokens.Layout.fieldHeight)
                .clip(RoundedCornerShape(MawaruTokens.Radius.field))
                .background(c.card)
                .border(MawaruTokens.Layout.fieldBorder, if (error != null) c.danger else c.card, RoundedCornerShape(MawaruTokens.Radius.field))
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                .padding(horizontal = MawaruTokens.Space.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value ?: placeholder, style = MaterialTheme.typography.bodyLarge, color = if (value != null) c.ink else c.inkSub, modifier = Modifier.weight(1f), maxLines = 1)
            Icon(MawaruIcons.ChevronRight, contentDescription = null, tint = c.inkSub, modifier = Modifier.size(MawaruTokens.Layout.buttonIcon))
        }
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodyMedium, color = c.danger, modifier = Modifier.padding(start = MawaruTokens.Space.l, top = MawaruTokens.Space.s))
        }
    }
}

/** 生年月日の欄と、カレンダーのシート（ピッカーの DatePickerSheet）をつないだもの */
@Composable
fun DateOfBirthInput(state: TextFieldState, modifier: Modifier = Modifier, showErrors: Boolean = false, imeAction: ImeAction = ImeAction.Next) {
    var open by remember { mutableStateOf(false) }
    DateOfBirthField(state, onOpenCalendar = { open = true }, modifier = modifier, showErrors = showErrors, imeAction = imeAction)
    if (open) {
        DatePickerSheet(
            "Date of birth",
            parseBirthDate(state.text.toString()),
            { d -> state.setTextAndPlaceCursorAtEnd(d.toBirthDigits()) },
            onDismiss = { open = false },
        )
    }
}

/** Forms のページ：用途別の入力欄の見本（Components タブの最後の行から開く） */
@Composable
fun FormsScreen(onBack: () -> Unit, onOpenSignUp: () -> Unit = {}, onOpenCheckout: () -> Unit = {}, startAt: Int = 0) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = startAt)
    val gutter = Modifier.padding(horizontal = MawaruTokens.Space.l)
    val email = rememberTextFieldState()
    val password = rememberTextFieldState()
    val newPassword = rememberTextFieldState()
    val name = rememberTextFieldState()
    val phone = rememberTextFieldState()
    val website = rememberTextFieldState()
    val street = rememberTextFieldState()
    val city = rememberTextFieldState()
    val region = rememberTextFieldState()
    val postal = rememberTextFieldState()
    val amount = rememberTextFieldState()
    val weight = rememberTextFieldState()
    val code = rememberTextFieldState()
    val card = rememberTextFieldState()
    val expiry = rememberTextFieldState()
    val cvc = rememberTextFieldState()
    val birth = rememberTextFieldState()
    val note = rememberTextFieldState()
    val search = rememberTextFieldState()
    var searched by rememberSaveable { mutableStateOf<String?>(null) }
    var codeDone by rememberSaveable { mutableStateOf(false) }

    MawaruFrame(
        title = "Forms",
        topBar = { BarIcon(MawaruIcons.ArrowBack, "Back", onClick = onBack) },
    ) {
        LazyColumn(Modifier.fillMaxSize().imePadding(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
            // ---------- 組み合わせた見本 ----------
            item { SectionLabel("Sample forms") }
            item { PlainRow("Sign up", supporting = "Name, email, password, phone, birthday, country", trailing = { RowValue(null) }, shape = groupShape(0, 2), onClick = onOpenSignUp) }
            item { GapItem { PlainRow("Checkout", supporting = "Contact, shipping address, card", trailing = { RowValue(null) }, shape = groupShape(1, 2), onClick = onOpenCheckout) } }
            item { SectionFooter("Each field below is a ready-made preset. Pick one by what it’s for.") }

            // ---------- アカウント ----------
            item { SectionLabel("Account") }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    EmailField(email)
                    PasswordField(password, imeAction = ImeAction.Next)
                    PasswordField(newPassword, new = true, label = "New password")
                }
            }
            item { SectionFooter("Password managers fill these in. New passwords show a strength meter instead of rules in red.") }

            // ---------- 連絡先 ----------
            item { SectionLabel("Contact") }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    NameField(name)
                    PhoneField(phone)
                    UrlField(website, imeAction = ImeAction.Done)
                }
            }
            item { SectionFooter("Phone numbers are grouped the way your country writes them.") }

            // ---------- 住所 ----------
            item { SectionLabel("Address") }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    AddressField(street, AddressPart.Street)
                    AddressField(city, AddressPart.City)
                    Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                        AddressField(region, AddressPart.Region, Modifier.weight(1f))
                        AddressField(postal, AddressPart.PostalCode, Modifier.weight(1f), imeAction = ImeAction.Done)
                    }
                }
            }

            // ---------- 数値 ----------
            item { SectionLabel("Numbers") }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    AmountField(amount)
                    NumberField(weight, label = "Weight", suffix = "kg", decimals = 1, imeAction = ImeAction.Done)
                }
            }
            item { SectionFooter("Thousands separators and the currency follow your region.") }

            // ---------- 確認コード ----------
            item { SectionLabel("Verification code") }
            item {
                OneTimeCodeField(code, gutter, onComplete = { codeDone = true })
            }
            item { SectionFooter(if (codeDone) "Code complete." else "One real field under the boxes, so paste and SMS autofill just work.") }

            // ---------- 支払い ----------
            item { SectionLabel("Payment") }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    CardNumberField(card)
                    Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                        CardExpiryField(expiry, Modifier.weight(1f))
                        CardCvcField(cvc, Modifier.weight(1f), brand = CardBrand.of(card.text.toString()), imeAction = ImeAction.Done)
                    }
                }
            }
            item { SectionFooter("Spaces and the slash are added for you. The card company shows on the right.") }

            // ---------- 日付 ----------
            item { SectionLabel("Date of birth") }
            item { DateOfBirthInput(birth, gutter, imeAction = ImeAction.Done) }
            item { SectionFooter("Type it, or open the calendar. Typing is faster for dates long ago.") }

            // ---------- メモと検索 ----------
            item { SectionLabel("Note") }
            item { NoteField(note, gutter) }
            item { SectionLabel("Search") }
            item { SearchField(search, onSearch = { searched = it }, modifier = gutter) }
            item { SectionFooter(searched?.let { "Searched for “$it”." } ?: "The keyboard’s action key says Search.") }
        }
    }
}

/* ---------- 見本：アカウントを作る ---------- */

private enum class SignUpStep { Form, Verify, Done }

/**
 * 登録の見本。入力 → 確認コード → 完了 を、同じ面の中で入れ替える（画面を移らない）。
 * 送るときに全体を確かめ、まだのエラーをまとめて出して、最初のエラーの欄へは移らずに上から読める形にする
 */
@Composable
fun SignUpScreen(onBack: () -> Unit, showErrorsAtStart: Boolean = false) {
    val first = rememberTextFieldState()
    val last = rememberTextFieldState()
    val email = rememberTextFieldState()
    val password = rememberTextFieldState()
    val phone = rememberTextFieldState()
    val birth = rememberTextFieldState()
    val code = rememberTextFieldState()
    var country by rememberSaveable { mutableStateOf<Int?>(null) }
    var picking by remember { mutableStateOf(false) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(showErrorsAtStart) }
    var step by rememberSaveable { mutableStateOf(SignUpStep.Form) }
    val autofill = LocalAutofillManager.current
    val focus = LocalFocusManager.current

    val valid = listOf(
        FormRules.required(first.text.toString(), "x"),
        FormRules.required(last.text.toString(), "x"),
        FormRules.email(email.text.toString()),
        FormRules.newPassword(password.text.toString()),
        FormRules.phone(phone.text.toString(), required = false),
        FormRules.birthDate(birth.text.toString()),
    ).all { it == null } && country != null && agreed

    MawaruFrame(
        title = when (step) { SignUpStep.Form -> "Create account"; SignUpStep.Verify -> "Verify email"; SignUpStep.Done -> null },
        topBar = { BarIcon(MawaruIcons.ArrowBack, "Back", onClick = { if (step == SignUpStep.Verify) step = SignUpStep.Form else onBack() }) },
    ) {
        AnimatedContent(
            step,
            transitionSpec = { fadeIn(spring(stiffness = MawaruTokens.Spring.spatialDefaultStiffness)) togetherWith fadeOut(spring(stiffness = MawaruTokens.Spring.spatialFastStiffness)) },
            label = "signup",
        ) { s ->
            when (s) {
                SignUpStep.Form -> Column(
                    Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = MawaruTokens.Space.l)
                        .padding(top = MawaruTokens.Space.s, bottom = MawaruTokens.Space.xxxl),
                    verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                        NameField(first, Modifier.weight(1f), part = NamePart.First, showErrors = showErrors)
                        NameField(last, Modifier.weight(1f), part = NamePart.Last, showErrors = showErrors)
                    }
                    EmailField(email, newAccount = true, supporting = "We’ll send a code to confirm it", showErrors = showErrors)
                    PasswordField(password, new = true, showErrors = showErrors, imeAction = ImeAction.Next)
                    PhoneField(phone, required = false, showErrors = showErrors)
                    DateOfBirthInput(birth, showErrors = showErrors)
                    PickerField(
                        "Country or region",
                        country?.let { SampleCountries[it] },
                        "Choose",
                        onClick = { focus.clearFocus(); picking = true },
                        error = if (showErrors && country == null) "Choose your country or region" else null,
                    )
                    Column {
                        CheckRow("I agree to the Terms and Privacy Policy", agreed, { agreed = it }, shape = groupShape(0, 1))
                        if (showErrors && !agreed) {
                            Text("Agree to continue", style = MaterialTheme.typography.bodyMedium, color = Mw.colors.danger, modifier = Modifier.padding(start = MawaruTokens.Space.l, top = MawaruTokens.Space.s))
                        }
                    }
                    MawaruButton(
                        "Create account",
                        onClick = {
                            showErrors = true
                            if (valid) {
                                // パスワード管理に「保存しますか？」を出してもらう（Android の Autofill）
                                autofill?.commit()
                                focus.clearFocus()
                                step = SignUpStep.Verify
                            }
                        },
                        size = ButtonSize.Large,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SignUpStep.Verify -> Column(
                    Modifier
                        .fillMaxSize()
                        .imePadding()
                        .padding(horizontal = MawaruTokens.Space.l, vertical = MawaruTokens.Space.s),
                    verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l),
                ) {
                    Text(
                        "Enter the 6-digit code we sent to ${email.text.ifEmpty { "your email" }}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Mw.colors.inkSub,
                        modifier = Modifier.padding(horizontal = MawaruTokens.Space.l),
                    )
                    OneTimeCodeField(code, onComplete = { step = SignUpStep.Done })
                    MawaruButton("Resend code", onClick = { code.setTextAndPlaceCursorAtEnd("") }, kind = ButtonKind.Plain)
                }
                SignUpStep.Done -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MawaruEmptyState(
                        MawaruIcons.Check,
                        title = "You’re all set",
                        body = "Your account is ready.",
                        actionLabel = "Done",
                        onAction = onBack,
                    )
                }
            }
        }
    }

    if (picking) {
        ListPickerSheet("Country or region", SampleCountries, country ?: -1, { country = it }, onDismiss = { picking = false })
    }
}

/* ---------- 見本：支払い ---------- */

/** 支払いの見本。連絡先・届け先・カードの3つのまとまり。カードの会社に合わせてセキュリティコードの桁が変わる */
@Composable
fun CheckoutScreen(onBack: () -> Unit, showErrorsAtStart: Boolean = false) {
    val email = rememberTextFieldState()
    val name = rememberTextFieldState()
    val street = rememberTextFieldState()
    val line2 = rememberTextFieldState()
    val city = rememberTextFieldState()
    val region = rememberTextFieldState()
    val postal = rememberTextFieldState()
    val card = rememberTextFieldState()
    val expiry = rememberTextFieldState()
    val cvc = rememberTextFieldState()
    val cardName = rememberTextFieldState()
    var country by rememberSaveable { mutableIntStateOf(SampleCountries.indexOf("United States")) }
    var picking by remember { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(showErrorsAtStart) }
    var paid by rememberSaveable { mutableStateOf(false) }
    val brand = CardBrand.of(card.text.toString())
    val focus = LocalFocusManager.current
    val autofill = LocalAutofillManager.current

    val valid = listOf(
        FormRules.email(email.text.toString()),
        FormRules.required(name.text.toString(), "x"),
        FormRules.required(street.text.toString(), "x"),
        FormRules.required(city.text.toString(), "x"),
        FormRules.required(region.text.toString(), "x"),
        FormRules.required(postal.text.toString(), "x"),
        FormRules.cardNumber(card.text.toString()),
        FormRules.cardExpiry(expiry.text.toString()),
        FormRules.cardCvc(cvc.text.toString(), brand.cvc),
        FormRules.required(cardName.text.toString(), "x"),
    ).all { it == null }

    MawaruFrame(
        title = if (paid) null else "Checkout",
        topBar = { BarIcon(MawaruIcons.ArrowBack, "Back", onClick = onBack) },
    ) {
        if (paid) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MawaruEmptyState(MawaruIcons.Check, title = "Order placed", body = "We’ve emailed your receipt to ${email.text}.", actionLabel = "Done", onAction = onBack)
            }
            return@MawaruFrame
        }
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = MawaruTokens.Space.xxxl),
        ) {
            val group = Modifier.padding(horizontal = MawaruTokens.Space.l)
            SectionLabel("Contact")
            EmailField(email, group, supporting = "For your receipt", showErrors = showErrors)

            SectionLabel("Shipping address")
            Column(group, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                NameField(name, showErrors = showErrors)
                AddressField(street, AddressPart.Street, showErrors = showErrors)
                AddressField(line2, AddressPart.Line2)
                AddressField(city, AddressPart.City, showErrors = showErrors)
                Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                    AddressField(region, AddressPart.Region, Modifier.weight(1f), showErrors = showErrors)
                    AddressField(postal, AddressPart.PostalCode, Modifier.weight(1f), showErrors = showErrors)
                }
                PickerField("Country or region", SampleCountries[country], "Choose", onClick = { focus.clearFocus(); picking = true })
            }

            SectionLabel("Payment")
            Column(group, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                CardNumberField(card, showErrors = showErrors)
                Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                    CardExpiryField(expiry, Modifier.weight(1f), showErrors = showErrors)
                    CardCvcField(cvc, Modifier.weight(1f), brand = brand, showErrors = showErrors)
                }
                NameField(cardName, label = "Name on card", showErrors = showErrors, imeAction = ImeAction.Done)
                MawaruButton(
                    "Pay $24.00",
                    onClick = {
                        showErrors = true
                        if (valid) {
                            autofill?.commit()
                            focus.clearFocus()
                            paid = true
                        }
                    },
                    size = ButtonSize.Large,
                    icon = MawaruIcons.Lock,
                    modifier = Modifier.fillMaxWidth().padding(top = MawaruTokens.Space.s),
                )
            }
        }
    }

    if (picking) {
        ListPickerSheet("Country or region", SampleCountries, country, { country = it }, onDismiss = { picking = false })
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun GapItem(content: @Composable () -> Unit) {
    Column(Modifier.padding(top = MawaruTokens.Layout.groupGap)) { content() }
}

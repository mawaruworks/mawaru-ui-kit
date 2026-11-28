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
import works.mawaru.uikit.containers.rememberFormRules
import works.mawaru.uikit.R
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource

// 見本の国の一覧（res/values*/strings.xml の string-array。日本語では日本語の名前になる）
val SampleCountries: List<String>
    @Composable get() = stringArrayResource(R.array.sample_countries).toList()

/** SampleCountries の「United States」の番号 */
private const val UnitedStates = 21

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
            stringResource(R.string.date_of_birth),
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
        title = stringResource(R.string.forms),
        topBar = { BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack) },
    ) {
        LazyColumn(Modifier.fillMaxSize().imePadding(), state = list, contentPadding = PaddingValues(bottom = MawaruTokens.Space.xxxl)) {
            // ---------- 組み合わせた見本 ----------
            item { SectionLabel(stringResource(R.string.sample_forms)) }
            item { PlainRow(stringResource(R.string.sign_up), supporting = stringResource(R.string.sign_up_supporting), trailing = { RowValue(null) }, shape = groupShape(0, 2), onClick = onOpenSignUp) }
            item { GapItem { PlainRow(stringResource(R.string.checkout), supporting = stringResource(R.string.checkout_supporting), trailing = { RowValue(null) }, shape = groupShape(1, 2), onClick = onOpenCheckout) } }
            item { SectionFooter(stringResource(R.string.forms_footer)) }

            // ---------- アカウント ----------
            item { SectionLabel(stringResource(R.string.account_section)) }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    EmailField(email)
                    PasswordField(password, imeAction = ImeAction.Next)
                    PasswordField(newPassword, new = true, label = stringResource(R.string.new_password))
                }
            }
            item { SectionFooter(stringResource(R.string.account_footer)) }

            // ---------- 連絡先 ----------
            item { SectionLabel(stringResource(R.string.contact)) }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    NameField(name)
                    PhoneField(phone)
                    UrlField(website, imeAction = ImeAction.Done)
                }
            }
            item { SectionFooter(stringResource(R.string.contact_footer)) }

            // ---------- 住所 ----------
            item { SectionLabel(stringResource(R.string.address)) }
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
            item { SectionLabel(stringResource(R.string.numbers)) }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    AmountField(amount)
                    NumberField(weight, label = stringResource(R.string.weight), suffix = "kg", decimals = 1, imeAction = ImeAction.Done)
                }
            }
            item { SectionFooter(stringResource(R.string.numbers_footer)) }

            // ---------- 確認コード ----------
            item { SectionLabel(stringResource(R.string.verification_code)) }
            item {
                OneTimeCodeField(code, gutter, onComplete = { codeDone = true })
            }
            item { SectionFooter(if (codeDone) stringResource(R.string.code_complete) else stringResource(R.string.code_footer)) }

            // ---------- 支払い ----------
            item { SectionLabel(stringResource(R.string.payment)) }
            item {
                Column(gutter, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                    CardNumberField(card)
                    Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                        CardExpiryField(expiry, Modifier.weight(1f))
                        CardCvcField(cvc, Modifier.weight(1f), brand = CardBrand.of(card.text.toString()), imeAction = ImeAction.Done)
                    }
                }
            }
            item { SectionFooter(stringResource(R.string.payment_footer)) }

            // ---------- 日付 ----------
            item { SectionLabel(stringResource(R.string.date_of_birth)) }
            item { DateOfBirthInput(birth, gutter, imeAction = ImeAction.Done) }
            item { SectionFooter(stringResource(R.string.birth_footer)) }

            // ---------- メモと検索 ----------
            item { SectionLabel(stringResource(R.string.note)) }
            item { NoteField(note, gutter) }
            item { SectionLabel(stringResource(R.string.search)) }
            item { SearchField(search, onSearch = { searched = it }, modifier = gutter) }
            item { SectionFooter(searched?.let { stringResource(R.string.searched_for, it) } ?: stringResource(R.string.search_footer)) }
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

    val rules = rememberFormRules()
    val valid = listOf(
        FormRules.required(first.text.toString(), "x"),
        rules.required(last.text.toString(), "x"),
        rules.email(email.text.toString()),
        rules.newPassword(password.text.toString()),
        rules.phone(phone.text.toString(), required = false),
        rules.birthDate(birth.text.toString()),
    ).all { it == null } && country != null && agreed

    MawaruFrame(
        title = when (step) { SignUpStep.Form -> stringResource(R.string.create_account); SignUpStep.Verify -> stringResource(R.string.verify_email); SignUpStep.Done -> null },
        topBar = { BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = { if (step == SignUpStep.Verify) step = SignUpStep.Form else onBack() }) },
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
                    EmailField(email, newAccount = true, supporting = stringResource(R.string.email_code_supporting), showErrors = showErrors)
                    PasswordField(password, new = true, showErrors = showErrors, imeAction = ImeAction.Next)
                    PhoneField(phone, required = false, showErrors = showErrors)
                    DateOfBirthInput(birth, showErrors = showErrors)
                    PickerField(
                        stringResource(R.string.country_or_region),
                        country?.let { SampleCountries[it] },
                        stringResource(R.string.choose),
                        onClick = { focus.clearFocus(); picking = true },
                        error = if (showErrors && country == null) stringResource(R.string.err_country) else null,
                    )
                    Column {
                        CheckRow(stringResource(R.string.agree_terms), agreed, { agreed = it }, shape = groupShape(0, 1))
                        if (showErrors && !agreed) {
                            Text(stringResource(R.string.agree_to_continue), style = MaterialTheme.typography.bodyMedium, color = Mw.colors.danger, modifier = Modifier.padding(start = MawaruTokens.Space.l, top = MawaruTokens.Space.s))
                        }
                    }
                    MawaruButton(
                        stringResource(R.string.create_account),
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
                        stringResource(R.string.enter_code_sent, email.text.ifEmpty { stringResource(R.string.your_email) }),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Mw.colors.inkSub,
                        modifier = Modifier.padding(horizontal = MawaruTokens.Space.l),
                    )
                    OneTimeCodeField(code, onComplete = { step = SignUpStep.Done })
                    MawaruButton(stringResource(R.string.resend_code), onClick = { code.setTextAndPlaceCursorAtEnd("") }, kind = ButtonKind.Plain)
                }
                SignUpStep.Done -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MawaruEmptyState(
                        MawaruIcons.Check,
                        title = stringResource(R.string.all_set),
                        body = stringResource(R.string.account_ready),
                        actionLabel = stringResource(R.string.done),
                        onAction = onBack,
                    )
                }
            }
        }
    }

    if (picking) {
        ListPickerSheet(stringResource(R.string.country_or_region), SampleCountries, country ?: -1, { country = it }, onDismiss = { picking = false })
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
    var country by rememberSaveable { mutableIntStateOf(UnitedStates) }
    var picking by remember { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(showErrorsAtStart) }
    var paid by rememberSaveable { mutableStateOf(false) }
    val brand = CardBrand.of(card.text.toString())
    val focus = LocalFocusManager.current
    val autofill = LocalAutofillManager.current

    val rules = rememberFormRules()
    val valid = listOf(
        FormRules.email(email.text.toString()),
        rules.required(name.text.toString(), "x"),
        rules.required(street.text.toString(), "x"),
        rules.required(city.text.toString(), "x"),
        rules.required(region.text.toString(), "x"),
        rules.required(postal.text.toString(), "x"),
        rules.cardNumber(card.text.toString()),
        rules.cardExpiry(expiry.text.toString()),
        rules.cardCvc(cvc.text.toString(), brand.cvc),
        rules.required(cardName.text.toString(), "x"),
    ).all { it == null }

    MawaruFrame(
        title = if (paid) null else stringResource(R.string.checkout),
        topBar = { BarIcon(MawaruIcons.ArrowBack, stringResource(R.string.back), onClick = onBack) },
    ) {
        if (paid) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                MawaruEmptyState(MawaruIcons.Check, title = stringResource(R.string.order_placed), body = stringResource(R.string.receipt_sent, email.text), actionLabel = stringResource(R.string.done), onAction = onBack)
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
            SectionLabel(stringResource(R.string.contact))
            EmailField(email, group, supporting = stringResource(R.string.for_receipt), showErrors = showErrors)

            SectionLabel(stringResource(R.string.shipping_address))
            Column(group, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                NameField(name, showErrors = showErrors)
                AddressField(street, AddressPart.Street, showErrors = showErrors)
                AddressField(line2, AddressPart.Line2)
                AddressField(city, AddressPart.City, showErrors = showErrors)
                Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                    AddressField(region, AddressPart.Region, Modifier.weight(1f), showErrors = showErrors)
                    AddressField(postal, AddressPart.PostalCode, Modifier.weight(1f), showErrors = showErrors)
                }
                PickerField(stringResource(R.string.country_or_region), SampleCountries[country], stringResource(R.string.choose), onClick = { focus.clearFocus(); picking = true })
            }

            SectionLabel(stringResource(R.string.payment))
            Column(group, verticalArrangement = Arrangement.spacedBy(MawaruTokens.Space.l)) {
                CardNumberField(card, showErrors = showErrors)
                Row(horizontalArrangement = Arrangement.spacedBy(MawaruTokens.Space.m)) {
                    CardExpiryField(expiry, Modifier.weight(1f), showErrors = showErrors)
                    CardCvcField(cvc, Modifier.weight(1f), brand = brand, showErrors = showErrors)
                }
                NameField(cardName, label = stringResource(R.string.name_on_card), showErrors = showErrors, imeAction = ImeAction.Done)
                MawaruButton(
                    stringResource(R.string.pay_amount),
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
        ListPickerSheet(stringResource(R.string.country_or_region), SampleCountries, country, { country = it }, onDismiss = { picking = false })
    }
}

/** カード同士の 2 の隙間（設定アプリと同じ） */
@Composable
private fun GapItem(content: @Composable () -> Unit) {
    Column(Modifier.padding(top = MawaruTokens.Layout.groupGap)) { content() }
}

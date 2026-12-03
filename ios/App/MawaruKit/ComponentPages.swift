import MawaruUI
import SwiftUI

/*
 * Components タブの各ページ。部品はすべて iOS 標準をそのまま置く（見た目・押した反応・触覚は OS のまま）。
 * キットから渡すのは文字（.mawaruFont）・色（Mw）・アイコン（MawaruIcon.image）だけ。
 * iOS に標準がない Android だけの部品（FAB・FAB メニュー・ツールチップ）は一覧に出さない。
 */
enum ComponentPages {
    static let keys: Set<String> = [
        "buttons", "icon-buttons", "switches", "checkboxes", "radio-buttons", "segmented", "tabs", "chips",
        "sliders", "pickers", "text-fields", "forms", "list-rows", "swipe-rows", "avatars", "badges",
        "loading", "skeleton", "empty",
    ]

    @ViewBuilder static func page(_ key: String) -> some View {
        switch key {
        case "buttons": ButtonsPage()
        case "icon-buttons": IconButtonsPage()
        case "switches": SwitchesPage()
        case "checkboxes": CheckboxesPage()
        case "radio-buttons": RadioPage()
        case "segmented", "tabs": SegmentedPage()
        case "chips": ChipsPage()
        case "sliders": SlidersPage()
        case "pickers": PickersPage()
        case "text-fields": TextFieldsPage()
        case "forms": FormsPage()
        case "list-rows": ListRowsPage()
        case "swipe-rows": SwipeRowsPage()
        case "avatars": AvatarsPage()
        case "badges": BadgesPage()
        case "loading": LoadingPage()
        case "skeleton": SkeletonPage()
        default: EmptyStatePage()
        }
    }
}

/// 標準の Form にキットの地の色をしく
struct KitForm<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        Form { content }
            .scrollContentBackground(.hidden)
            .background(Mw.frame)
    }
}

func header(_ key: String) -> some View { Text(t(key)).mawaruFont(.label) }

// MARK: - Actions

private struct ButtonsPage: View {
    var body: some View {
        KitForm {
            Section {
                VStack(spacing: MawaruTokens.Space.m) {
                    Button(t("save")) {}.buttonStyle(.glassProminent).controlSize(.large).foregroundStyle(Mw.onInverse)
                    Button(t("cancel")) {}.buttonStyle(.glass).controlSize(.large)
                    Button(t("delete"), role: .destructive) {}.buttonStyle(.glass).controlSize(.large).tint(Mw.danger)
                    Button(t("learn_more")) {}.buttonStyle(.borderless)
                    Button(t("disabled")) {}.buttonStyle(.glassProminent).controlSize(.large).disabled(true)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, MawaruTokens.Space.s)
            }
            .listRowBackground(Mw.card)
        }
    }
}

private struct IconButtonsPage: View {
    var body: some View {
        KitForm {
            Section {
                HStack(spacing: MawaruTokens.Space.m) {
                    ForEach([MawaruIcon.share, .pencil, .trash, .moreVert], id: \.self) { icon in
                        Button {} label: { icon.image }
                            .buttonStyle(.glass)
                            .buttonBorderShape(.circle)
                            .controlSize(.large)
                            .accessibilityLabel(icon.rawValue)
                    }
                }
                .frame(maxWidth: .infinity)
            } header: { header("icon_buttons_alone") }
            .listRowBackground(Mw.card)
            Section {
                ControlGroup {
                    Button {} label: { MawaruIcon.minus.image }
                    Button {} label: { MawaruIcon.add.image }
                }
                .controlGroupStyle(.navigation)
                .frame(maxWidth: .infinity)
            } header: { header("icon_buttons_joined") }
            .listRowBackground(Mw.card)
        }
    }
}

// MARK: - Choose

private struct SwitchesPage: View {
    @State private var wifi = true
    @State private var dark = false
    @State private var sync = true
    var body: some View {
        KitForm {
            Section {
                Toggle(isOn: $wifi) { Label { Text("Wi-Fi") } icon: { MawaruIcon.wifi.image } }
                Toggle(isOn: $dark) {
                    Text(t("dark_theme"))
                    Text(t("dark_theme_supporting"))
                }
                Toggle(t("sync"), isOn: $sync)
                Toggle(t("disabled"), isOn: .constant(false)).disabled(true)
            }
            .listRowBackground(Mw.card)
        }
    }
}

/// iOS にチェックボックスはないので、標準どおり「行を押すと右にチェック」で複数選ぶ
private struct CheckboxesPage: View {
    @State private var picked: Set<String> = ["chip_unread"]
    private let options = ["chip_unread", "chip_starred", "chip_has_files", "chip_offline"]
    var body: some View {
        KitForm {
            Section {
                ForEach(options, id: \.self) { k in
                    Button {
                        if picked.contains(k) { picked.remove(k) } else { picked.insert(k) }
                    } label: {
                        HStack {
                            Text(t(k)).foregroundStyle(Mw.ink)
                            Spacer()
                            if picked.contains(k) { MawaruIcon.check.image.foregroundStyle(Mw.ink) }
                        }
                    }
                    .accessibilityAddTraits(picked.contains(k) ? .isSelected : [])
                }
            } header: { header("pick_several") }
            .listRowBackground(Mw.card)
        }
    }
}

private struct RadioPage: View {
    @State private var repeatValue = "repeat_weekly"
    var body: some View {
        KitForm {
            Section {
                Picker(selection: $repeatValue) {
                    ForEach(["repeat_never", "repeat_daily", "repeat_weekly", "repeat_monthly", "repeat_yearly"], id: \.self) { k in
                        Text(t(k)).tag(k)
                    }
                } label: { header("repeat") }
                .pickerStyle(.inline)
            }
            .listRowBackground(Mw.card)
        }
    }
}

private struct SegmentedPage: View {
    @State private var range = 1
    var body: some View {
        KitForm {
            Section {
                Picker(t("choose"), selection: $range) {
                    Text(t("day")).tag(0)
                    Text(t("week")).tag(1)
                    Text(t("month")).tag(2)
                }
                .pickerStyle(.segmented)
                .labelsHidden()
                Text(t("tab_bar_selected", [t("day"), t("week"), t("month")][range]))
                    .mawaruFont(.supporting)
                    .foregroundStyle(Mw.inkSub)
            }
            .listRowBackground(Mw.card)
        }
    }
}

/// iOS にチップはないので、標準の絞り込み（ガラスのボタン＋メニュー）で
private struct ChipsPage: View {
    @State private var filter = "chip_all"
    @State private var starred = false
    var body: some View {
        KitForm {
            Section {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: MawaruTokens.Space.s) {
                        Menu {
                            Picker(t("choose"), selection: $filter) {
                                ForEach(["chip_all", "chip_unread", "chip_has_files"], id: \.self) { Text(t($0)).tag($0) }
                            }
                        } label: {
                            Label { Text(t(filter)) } icon: { MawaruIcon.selector.image }
                        }
                        .buttonStyle(.glass)
                        Toggle(isOn: $starred) {
                            Label { Text(t("chip_starred")) } icon: { MawaruIcon.star.image }
                        }
                        .toggleStyle(.button)
                        .buttonStyle(.glass)
                    }
                    .padding(.vertical, MawaruTokens.Space.xs)
                }
            }
            .listRowBackground(Mw.card)
        }
    }
}

private struct SlidersPage: View {
    @State private var level = 0.6
    @State private var size = 2.0
    var body: some View {
        KitForm {
            Section {
                Slider(value: $level) {
                    Text(t("sliders"))
                } minimumValueLabel: { MawaruIcon.minus.image } maximumValueLabel: { MawaruIcon.add.image }
            }
            .listRowBackground(Mw.card)
            Section {
                Slider(value: $size, in: 0...4, step: 1) { Text(t("text_size")) }
                Text(t("text_size_value", [t("size_smallest"), t("size_small"), t("size_default"), t("size_large"), t("size_largest")][Int(size)]))
                    .mawaruFont(.supporting).foregroundStyle(Mw.inkSub)
            } header: { header("text_size") }
            .listRowBackground(Mw.card)
        }
    }
}

private struct PickersPage: View {
    @State private var sort = "sort_name"
    @State private var date = Date()
    @State private var time = Date()
    @State private var guests = 2
    @State private var hours = 1
    var body: some View {
        KitForm {
            Section {
                Picker(t("sort_by"), selection: $sort) {
                    ForEach(["sort_name", "sort_date_modified", "sort_size", "sort_kind"], id: \.self) { Text(t($0)).tag($0) }
                }
                DatePicker(t("date"), selection: $date, displayedComponents: .date)
                DatePicker(t("time"), selection: $time, displayedComponents: .hourAndMinute)
                Stepper(value: $guests, in: 1...10) {
                    LabeledContent(t("guests"), value: "\(guests)")
                }
            } header: { header("choose") }
            .listRowBackground(Mw.card)
            Section {
                DatePicker(t("date"), selection: $date, displayedComponents: .date)
                    .datePickerStyle(.graphical)
            } header: { header("date") }
            .listRowBackground(Mw.card)
            Section {
                Picker(t("hours"), selection: $hours) {
                    ForEach(0..<24, id: \.self) { Text(t("wheel_hours", $0)).tag($0) }
                }
                .pickerStyle(.wheel)
            } header: { header("wheel") }
            .listRowBackground(Mw.card)
        }
    }
}

// MARK: - Type

private struct TextFieldsPage: View {
    @State private var title = ""
    @State private var note = ""
    var body: some View {
        KitForm {
            Section {
                TextField(t("title"), text: $title)
                TextField(t("write_something_ellipsis"), text: $note, axis: .vertical)
                    .lineLimit(3...6)
            }
            .listRowBackground(Mw.card)
        }
    }
}

/// 用途ごとの入力欄：キーボードの種類・自動入力（パスワード管理・ワンタイムコード）は iOS 標準の指定で
private struct FormsPage: View {
    @State private var name = ""
    @State private var email = ""
    @State private var password = ""
    @State private var phone = ""
    @State private var address = ""
    @State private var card = ""
    @State private var code = ""
    var body: some View {
        KitForm {
            Section {
                TextField(t("name"), text: $name).textContentType(.name)
                TextField(t("email"), text: $email)
                    .textContentType(.emailAddress).keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never).autocorrectionDisabled()
                SecureField(t("new_password"), text: $password).textContentType(.newPassword)
            } header: { header("account") } footer: { Text(t("account_footer")) }
            .listRowBackground(Mw.card)
            Section {
                TextField("090 1234 5678", text: $phone).textContentType(.telephoneNumber).keyboardType(.phonePad)
                TextField(t("shipping_address"), text: $address, axis: .vertical).textContentType(.fullStreetAddress)
            } header: { header("contact") }
            .listRowBackground(Mw.card)
            Section {
                TextField("1234 5678 9012 3456", text: $card).textContentType(.creditCardNumber).keyboardType(.numberPad)
            } header: { header("payment") }
            .listRowBackground(Mw.card)
            Section {
                TextField(t("verification_code"), text: $code).textContentType(.oneTimeCode).keyboardType(.numberPad)
            } header: { header("verify_email") } footer: { Text(t("enter_code_sent", t("your_email"))) }
            .listRowBackground(Mw.card)
        }
    }
}

// MARK: - Lists

private struct ListRowsPage: View {
    @State private var notifications = true
    var body: some View {
        KitForm {
            Section {
                NavigationLink { Text(t("account")) } label: {
                    Label { Text(t("account")) } icon: { MawaruIcon.user.image }
                }
                LabeledContent { Text(t("language_name")) } label: {
                    Label { Text(t("language")) } icon: { MawaruIcon.language.image }
                }
                Toggle(isOn: $notifications) {
                    Label { Text(t("notifications")) } icon: { MawaruIcon.bell.image }
                }
                Label { Text(t("messages")) } icon: { MawaruIcon.message.image }.badge(3)
                LabeledContent(t("about"), value: t("version", "0.1.0"))
            }
            .listRowBackground(Mw.card)
            Section {
                Button(t("delete"), role: .destructive) {}.tint(Mw.danger)
            }
            .listRowBackground(Mw.card)
        }
    }
}

private struct SwipeRowsPage: View {
    @State private var rows = (1...8).map { $0 }
    @State private var pinned: Set<Int> = []
    var body: some View {
        List {
            ForEach(rows, id: \.self) { i in
                HStack {
                    Text(t("row_n", i)).mawaruFont(.body)
                    Spacer()
                    if pinned.contains(i) { MawaruIcon.pin.image.foregroundStyle(Mw.inkSub) }
                }
                .swipeActions(edge: .trailing) {
                    Button(role: .destructive) { rows.removeAll { $0 == i } } label: {
                        Label { Text(t("delete")) } icon: { MawaruIcon.trash.image }
                    }
                    Button { rows.removeAll { $0 == i } } label: {
                        Label { Text(t("archive")) } icon: { MawaruIcon.archive.image }
                    }
                }
                .swipeActions(edge: .leading) {
                    Button {
                        if pinned.contains(i) { pinned.remove(i) } else { pinned.insert(i) }
                    } label: {
                        Label { Text(t("swipe_pin")) } icon: { MawaruIcon.pin.image }
                    }
                }
                .listRowBackground(Mw.card)
            }
            if rows.count < 8 {
                Button(t("swipe_reset")) { rows = (1...8).map { $0 } }
                    .listRowBackground(Mw.card)
            }
        }
        .scrollContentBackground(.hidden)
        .background(Mw.frame)
    }
}

/// iOS に頭文字の丸の部品はないので、連絡先アプリと同じ見た目を Circle で
private struct AvatarsPage: View {
    private let people = [("Kinari", "K"), ("Mawaru Works", "MW"), ("佐藤 花", "佐")]
    var body: some View {
        KitForm {
            Section {
                ForEach(people, id: \.0) { name, initials in
                    Label {
                        Text(name)
                    } icon: {
                        Text(initials)
                            .mawaruFont(.label, scales: false)
                            .foregroundStyle(Mw.ink)
                            .frame(width: 40, height: 40)
                            .background(Mw.fill, in: Circle())
                    }
                }
            } header: { header("avatars_people") }
            .listRowBackground(Mw.card)
        }
    }
}

// MARK: - Status

private struct BadgesPage: View {
    var body: some View {
        KitForm {
            Section {
                Label { Text(t("tab_inbox")) } icon: { MawaruIcon.inbox.image }.badge(12)
                Label { Text(t("messages")) } icon: { MawaruIcon.message.image }.badge(3)
                Label { Text(t("notifications")) } icon: { MawaruIcon.bell.image }.badge(Text(t("selected")))
            }
            .listRowBackground(Mw.card)
        }
    }
}

private struct LoadingPage: View {
    @State private var progress = 0.4
    var body: some View {
        KitForm {
            Section {
                HStack { ProgressView(); Text(t("loading_now")).foregroundStyle(Mw.inkSub) }
                ProgressView(value: progress) { Text(t("saving")) }
                Gauge(value: progress) { Text(t("sync")) }.gaugeStyle(.linearCapacity)
            }
            .listRowBackground(Mw.card)
        }
        // 下へ引っぱって読み込み直す（標準の refreshable）
        .refreshable {
            try? await Task.sleep(for: .seconds(1))
            progress = Double.random(in: 0.2...0.9)
        }
    }
}

/// 読み込み中の形：標準の redacted（文字の場所を灰色の形にする）
private struct SkeletonPage: View {
    @State private var loading = true
    var body: some View {
        KitForm {
            Section {
                ForEach(1...4, id: \.self) { i in
                    VStack(alignment: .leading, spacing: 2) {
                        Text(t("place_n", i)).mawaruFont(.body)
                        Text(t("meters_away", i * 120)).mawaruFont(.supporting).foregroundStyle(Mw.inkSub)
                    }
                }
            }
            .redacted(reason: loading ? .placeholder : [])
            .listRowBackground(Mw.card)
            Section {
                Button(t("skeleton_reload")) {
                    loading = true
                    Task { try? await Task.sleep(for: .seconds(1.5)); loading = false }
                }
            }
            .listRowBackground(Mw.card)
        }
        .task { try? await Task.sleep(for: .seconds(1.5)); loading = false }
    }
}

/// 中身がない・つながらない：標準の ContentUnavailableView
private struct EmptyStatePage: View {
    @State private var error = false
    var body: some View {
        VStack {
            Picker(t("choose"), selection: $error) {
                Text(t("empty")).tag(false)
                Text(t("error")).tag(true)
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, MawaruTokens.Space.l)
            if error {
                ContentUnavailableView {
                    Label { Text(t("cant_connect")) } icon: { MawaruIcon.wifiOff.image }
                } description: {
                    Text(t("cant_connect_body"))
                } actions: {
                    Button(t("try_again")) { error = false }.buttonStyle(.glassProminent).foregroundStyle(Mw.onInverse)
                }
            } else {
                ContentUnavailableView {
                    Label { Text(t("no_messages")) } icon: { MawaruIcon.message.image }
                } description: {
                    Text(t("no_messages_body"))
                }
            }
        }
        .frame(maxHeight: .infinity, alignment: .top)
    }
}

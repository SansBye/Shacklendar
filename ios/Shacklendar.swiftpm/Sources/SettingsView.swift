import SwiftUI
import PhotosUI
import UniformTypeIdentifiers
import UIKit

/// 设置页：主题（浅色默认/深色）、按月份时薪、背景（透明度实时预览）、数据备份（与安卓版互通）
struct SettingsView: View {
    @EnvironmentObject var store: AppStore
    @Environment(\.colorScheme) var cs

    @State private var selectedYm = currentYearMonthKey()
    @State private var normalText = ""
    @State private var overtimeText = ""
    @State private var wageError: String?
    @State private var showMonthPicker = false
    @State private var opacityLocal = 0.5
    @State private var photoItem: PhotosPickerItem?
    @State private var showExporter = false
    @State private var showImporter = false
    @State private var showPasteImport = false
    @State private var pasteText = ""
    @State private var confirmImport = false
    @State private var pendingImportData: Data?
    @State private var editingField: WageField = .normal
    @FocusState private var wageFieldFocused: Bool

    /// 当前编辑哪一项时薪（页面上只保留一个输入框，切换选项即可改另一项）
    private enum WageField: Hashable {
        case normal
        case overtime
    }

    private var pal: Palette { Palette.current(cs) }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                section("主题设置", hint: "切换软件配色主题：浅色（默认）或深色，立即生效。") {
                    SegmentedRow(
                        options: ["浅色", "深色"],
                        selection: Binding(
                            get: { store.settings.themeMode == .dark ? 1 : 0 },
                            set: { store.setTheme($0 == 0 ? .light : .dark) }
                        ),
                        pal: pal
                    )
                }

                section("时薪设置", hint: "默认为本月设置；可切换到历史月份（如上月）补设该月时薪。统计时优先使用事件所在月份的时薪，该月未设置时沿用当前时薪，历史统计会自动重新计算。") {
                    Button { showMonthPicker = true } label: {
                        HStack {
                            Image(systemName: "calendar")
                            Text(monthLabel(selectedYm))
                        }
                        .font(.subheadline)
                        .foregroundColor(pal.primary)
                        .frame(maxWidth: .infinity)
                        .padding(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                    }
                    if selectedYm != currentYearMonthKey() && !store.monthlyWages.contains(where: { $0.yearMonth == selectedYm }) {
                        Text("该月未单独设置时薪，当前显示并沿用本月的时薪；保存后即为该月单独设置。")
                            .font(.caption)
                            .foregroundColor(pal.onSurfaceVariant)
                    }
                    // 只保留一个输入框：普通/加班时薪通过上方选项切换，
                    // 不再依赖第二个 TextField 的可点击区域（实测第二项在不同布局下都无法获得焦点）。
                    SegmentedRow(
                        options: ["普通时薪", "加班时薪"],
                        selection: Binding(
                            get: { editingField == .normal ? 0 : 1 },
                            set: { newValue in
                                selectWageField(newValue == 0 ? .normal : .overtime)
                            }
                        ),
                        pal: pal
                    )
                    TextField(editingField == .normal ? "普通时薪（元/小时）" : "加班时薪（元/小时）", text: editingWageBinding)
                        .keyboardType(.decimalPad)
                        .textFieldStyle(.plain)
                        .padding(10)
                        .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
                        .focused($wageFieldFocused)
                        .onChange(of: normalText) { _ in wageError = nil }
                        .onChange(of: overtimeText) { _ in wageError = nil }
                    Text("单位：元/小时。切换上方选项可分别编辑普通时薪与加班时薪。")
                        .font(.caption)
                        .foregroundColor(pal.onSurfaceVariant)
                    if let e = wageError {
                        Text(e).font(.footnote).foregroundColor(pal.error)
                    }
                    Button {
                        saveWages()
                    } label: {
                        Text("保存时薪")
                            .font(.headline)
                            .foregroundColor(pal.onPrimary)
                            .frame(maxWidth: .infinity)
                            .padding(12)
                            .background(pal.primary, in: RoundedRectangle(cornerRadius: 10))
                    }
                }

                section("背景设置", hint: "自定义背景图片同步应用于今日、日历与更多页面。透明度可调、实时预览，修改后立即生效。") {
                    PhotosPicker(selection: $photoItem, matching: .images) {
                        HStack(spacing: 8) {
                            Image(systemName: "photo.on.rectangle")
                            Text("选择背景图片")
                        }
                        .font(.subheadline)
                        .foregroundColor(pal.primary)
                        .frame(maxWidth: .infinity)
                        .padding(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                    }
                    .onChange(of: photoItem) { item in
                        guard let item = item else { return }
                        Task {
                            if let data = try? await item.loadTransferable(type: Data.self) {
                                store.setBgImage(data: data)
                            }
                        }
                    }
                    if store.bgImage != nil {
                        Text("实时预览")
                            .font(.caption)
                            .foregroundColor(pal.onSurfaceVariant)
                        ZStack {
                            LinearGradient(
                                colors: [pal.primaryContainer.opacity(0.4), pal.background],
                                startPoint: .top,
                                endPoint: .bottom
                            )
                            Image(uiImage: store.bgImage!)
                                .resizable()
                                .scaledToFill()
                                .opacity(opacityLocal)
                        }
                        .frame(height: 160)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        HStack {
                            Text("背景透明度")
                                .font(.subheadline)
                                .foregroundColor(pal.onSurface)
                            Spacer()
                            Text("\(Int(opacityLocal * 100))%")
                                .font(.subheadline)
                                .foregroundColor(pal.primary)
                        }
                        Slider(
                            value: $opacityLocal,
                            in: 0...1,
                            onEditingChanged: { editing in
                                if editing {
                                    store.previewBgOpacity(opacityLocal)
                                } else {
                                    store.commitBgOpacity(opacityLocal)
                                }
                            }
                        )
                        Button("恢复默认背景") { store.clearBgImage() }
                            .foregroundColor(pal.error)
                    }
                }

                section("数据备份", hint: "文件导入/导出用于常规场景；LiveContainer 等容器内系统文件选择器可能失效，此时可用「粘贴 JSON 导入」或「从 App 文档导入」。") {
                    HStack(spacing: 12) {
                        Button { showExporter = true } label: {
                            HStack(spacing: 6) {
                                Image(systemName: "square.and.arrow.up")
                                Text("导出数据")
                            }
                            .frame(maxWidth: .infinity)
                            .padding(10)
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                        }
                        Button { showImporter = true } label: {
                            HStack(spacing: 6) {
                                Image(systemName: "square.and.arrow.down")
                                Text("导入数据")
                            }
                            .frame(maxWidth: .infinity)
                            .padding(10)
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                        }
                    }
                    .foregroundColor(pal.primary)
                    HStack(spacing: 12) {
                        Button {
                            if let data = store.exportData(), let text = String(data: data, encoding: .utf8) {
                                UIPasteboard.general.string = text
                                store.showToast("已复制 JSON（\(text.count) 字符），可粘贴到备忘录/微信保存")
                            } else {
                                store.showToast("导出失败")
                            }
                        } label: {
                            HStack(spacing: 6) {
                                Image(systemName: "doc.on.doc")
                                Text("复制 JSON")
                            }
                            .frame(maxWidth: .infinity)
                            .padding(10)
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                        }
                        Button {
                            pasteText = UIPasteboard.general.string ?? ""
                            showPasteImport = true
                        } label: {
                            HStack(spacing: 6) {
                                Image(systemName: "doc.on.clipboard")
                                Text("粘贴 JSON 导入")
                            }
                            .frame(maxWidth: .infinity)
                            .padding(10)
                            .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                        }
                    }
                    .foregroundColor(pal.primary)
                    Button {
                        if let data = Self.readDocumentsTransferFile() {
                            pendingImportData = data
                            confirmImport = true
                        } else {
                            store.showToast("App 文档目录中未找到 shacklendar-data.json")
                        }
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "folder")
                            Text("从 App 文档导入（shacklendar-data.json）")
                        }
                        .frame(maxWidth: .infinity)
                        .padding(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(pal.outline, lineWidth: 1))
                    }
                    .foregroundColor(pal.primary)
                }

                Text("Shacklendar iOS v1.3.8 · 与安卓版数据互通")
                    .font(.caption2)
                    .foregroundColor(pal.outline)
                    .frame(maxWidth: .infinity)
            }
            .padding(16)
        }
        .scrollDismissesKeyboard(.immediately)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if wageFieldFocused {
                wageEditingBar
            }
        }
        .background(pal.background.ignoresSafeArea())
        .navigationTitle("设置")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            loadWagesFields()
            opacityLocal = store.settings.bgOpacity
        }
        .sheet(isPresented: $showMonthPicker) {
            MonthPickerSheet(initial: selectedYm) { ym in
                selectedYm = ym
                showMonthPicker = false
                loadWagesFields()
            }
        }
        .sheet(isPresented: $showPasteImport) {
            pasteImportSheet(pal: pal)
        }
        .fileExporter(
            isPresented: $showExporter,
            document: TransferDocument(data: store.exportData()),
            contentType: .json,
            defaultFilename: "shacklendar-data"
        ) { result in
            if case .success = result {
                store.showToast("数据已导出")
            } else if case .failure = result {
                store.showToast("导出失败，请重试")
            }
        }
        .fileImporter(isPresented: $showImporter, allowedContentTypes: [.json, .plainText]) { result in
            if case .success(let url) = result {
                if let data = Self.readPickedFile(url) {
                    pendingImportData = data
                    confirmImport = true
                } else {
                    store.showToast("无法读取文件：请在“文件”App 中先点开该文件（让它下载到本地），再重新导入")
                }
            }
        }
        .alert("确认导入？", isPresented: $confirmImport) {
            Button("确认导入", role: .destructive) {
                if let d = pendingImportData {
                    if let err = store.importData(d) {
                        store.showToast(err)
                    } else {
                        store.showToast("数据已导入")
                    }
                }
                pendingImportData = nil
            }
            Button("取消", role: .cancel) { pendingImportData = nil }
        } message: {
            Text("导入将替换当前全部数据，建议先导出备份。")
        }
    }

    /// 粘贴 JSON 导入面板（LiveContainer 等容器内文件选择器不可用时的通道）
    private func pasteImportSheet(pal: Palette) -> some View {
        VStack(spacing: 12) {
            Text("粘贴 JSON 导入")
                .font(.headline)
                .foregroundColor(pal.onSurface)
            Text("把从安卓版或其它设备复制/导出的 JSON 内容粘贴到下面，然后点导入。")
                .font(.caption)
                .foregroundColor(pal.onSurfaceVariant)
                .frame(maxWidth: .infinity, alignment: .leading)
            TextEditor(text: $pasteText)
                .font(.system(.footnote, design: .monospaced))
                .frame(minHeight: 220)
                .overlay(RoundedRectangle(cornerRadius: 8).stroke(pal.outline.opacity(0.4), lineWidth: 1))
            HStack {
                Button("取消") { showPasteImport = false }
                    .foregroundColor(pal.onSurface)
                Spacer()
                Button("导入") {
                    let trimmed = pasteText.trimmingCharacters(in: .whitespacesAndNewlines)
                    guard !trimmed.isEmpty else {
                        store.showToast("请先粘贴 JSON 内容")
                        return
                    }
                    guard let data = trimmed.data(using: .utf8),
                          (try? JSONDecoder().decode(TransferData.self, from: data)) != nil else {
                        store.showToast("内容不是有效的 Shacklendar JSON")
                        return
                    }
                    pendingImportData = data
                    showPasteImport = false
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) {
                        confirmImport = true
                    }
                }
                .font(.headline)
                .foregroundColor(pal.onPrimary)
                .padding(.horizontal, 20)
                .padding(.vertical, 8)
                .background(pal.primary, in: RoundedRectangle(cornerRadius: 10))
            }
        }
        .padding(20)
        .onAppear {
            if pasteText.isEmpty {
                pasteText = UIPasteboard.general.string ?? ""
            }
        }
    }

    /// 从 App 文档目录读取传输文件（LiveContainer 外置数据文件夹场景）
    static func readDocumentsTransferFile() -> Data? {
        let dir = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        for name in ["shacklendar-data.json", "shacklendar-import.json"] {
            let url = dir.appendingPathComponent(name)
            if let data = try? Data(contentsOf: url), !data.isEmpty {
                return data
            }
        }
        return nil
    }

    /// 键盘上方的固定操作栏：不依赖键盘自带的 input accessory，
    /// 即使数字键盘没有回车键、输入框位置变化，也能收起键盘、切换输入项或直接保存。
    private var wageEditingBar: some View {
        HStack(spacing: 8) {
            Button {
                selectWageField(editingField == .normal ? .overtime : .normal)
            } label: {
                Text(editingField == .normal ? "下一项" : "上一项")
                    .font(.subheadline)
                    .foregroundColor(pal.onSurface)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 12)
                    .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
            }
            Button {
                wageFieldFocused = false
                hideKeyboard()
            } label: {
                Text("收起键盘")
                    .font(.subheadline)
                    .foregroundColor(pal.onSurface)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 12)
                    .background(pal.surfaceVariant, in: RoundedRectangle(cornerRadius: 10))
            }
            Button {
                saveWages()
            } label: {
                Text("保存时薪")
                    .font(.headline)
                    .foregroundColor(pal.onPrimary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .background(pal.primary, in: RoundedRectangle(cornerRadius: 10))
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .frame(maxWidth: .infinity)
        .background(pal.surface)
        .overlay(alignment: .top) {
            Rectangle()
                .fill(pal.outline.opacity(0.25))
                .frame(height: 1)
        }
    }

    /// 单一输入框绑定到当前选中的时薪项
    private var editingWageBinding: Binding<String> {
        Binding(
            get: { editingField == .normal ? normalText : overtimeText },
            set: { newValue in
                if editingField == .normal {
                    normalText = newValue
                } else {
                    overtimeText = newValue
                }
            }
        )
    }

    /// 切换当前编辑的时薪项，并让唯一的输入框保持/获得焦点
    private func selectWageField(_ field: WageField) {
        editingField = field
        wageError = nil
        DispatchQueue.main.async {
            wageFieldFocused = true
        }
    }

    private func saveWages() {
        wageFieldFocused = false
        hideKeyboard()
        guard let n = Double(normalText), n >= 0 else {
            wageError = Double(normalText) == nil ? "请输入有效的普通时薪" : "普通时薪不能为负数"
            return
        }
        guard let o = Double(overtimeText), o >= 0 else {
            wageError = Double(overtimeText) == nil ? "请输入有效的加班时薪" : "加班时薪不能为负数"
            return
        }
        wageError = nil
        store.saveWages(yearMonth: selectedYm, normal: n, overtime: o)
    }

    /// 让当前第一响应者失焦，作为 @FocusState 清空之外的兜底（确保键盘真的收起）。
    private func hideKeyboard() {
        UIApplication.shared.sendAction(
            #selector(UIResponder.resignFirstResponder),
            to: nil,
            from: nil,
            for: nil
        )
    }

    private func loadWagesFields() {
        wageFieldFocused = false
        editingField = .normal
        let (n, o) = store.wageForMonth(selectedYm)
        normalText = fmtPlain(n)
        overtimeText = fmtPlain(o)
        wageError = nil
    }

    private func monthLabel(_ key: String) -> String {
        let (y, m) = splitYearMonth(key)
        return "\(y)年\(m)月" + (key == currentYearMonthKey() ? "（本月）" : "")
    }

    private func section<Content: View>(_ title: String, hint: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title)
                .font(.headline)
                .fontWeight(.bold)
                .foregroundColor(pal.onSurface)
            Text(hint)
                .font(.caption)
                .foregroundColor(pal.onSurfaceVariant)
            content()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

// MARK: - 数据文件包装（fileExporter 用）

struct TransferDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }

    var data: Data

    init(data: Data?) {
        self.data = data ?? Data()
    }

    init(configuration: ReadConfiguration) throws {
        data = configuration.file.regularFileContents ?? Data()
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: data)
    }
}

// MARK: - 月份选择器

struct MonthPickerSheet: View {
    @Environment(\.colorScheme) var cs
    @Environment(\.dismiss) private var dismiss

    let initial: String
    let onPick: (String) -> Void

    @State private var year: Int = 2026

    init(initial: String, onPick: @escaping (String) -> Void) {
        self.initial = initial
        self.onPick = onPick
        _year = State(initialValue: splitYearMonth(initial).0)
    }

    var body: some View {
        let pal = Palette.current(cs)
        VStack(spacing: 14) {
            Text("选择月份")
                .font(.headline)
                .foregroundColor(pal.onSurface)
            HStack {
                Button { year -= 1 } label: {
                    Image(systemName: "chevron.left").foregroundColor(pal.onSurface)
                }
                Spacer()
                Text("\(year)年")
                    .font(.headline)
                    .foregroundColor(pal.onSurface)
                Spacer()
                Button { year += 1 } label: {
                    Image(systemName: "chevron.right").foregroundColor(pal.onSurface)
                }
            }
            .padding(.horizontal, 8)
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 3), spacing: 8) {
                ForEach(1...12, id: \.self) { m in
                    let key = String(format: "%04d-%02d", year, m)
                    let active = key == initial || key == currentYearMonthKey()
                    Button { onPick(key) } label: {
                        Text("\(m)月")
                            .font(.subheadline)
                            .foregroundColor(active ? pal.onPrimaryContainer : pal.onSurface)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(active ? pal.primaryContainer : pal.surfaceVariant,
                                        in: RoundedRectangle(cornerRadius: 10))
                    }
                }
            }
            Spacer(minLength: 0)
        }
        .padding(20)
        .presentationDetents([.medium])
    }
}

private extension SettingsView {
    /// 安全读取文件选择器返回的文件：
    /// 先申请安全作用域授权（文件选择器 URL 需要），再用 NSFileCoordinator 协调读取
    /// （会触发 iCloud 占位文件的下载，避免"未下载到本地"导致读取失败）。
    static func readPickedFile(_ url: URL) -> Data? {
        let didStart = url.startAccessingSecurityScopedResource()
        defer {
            if didStart { url.stopAccessingSecurityScopedResource() }
        }
        var result: Data?
        var readError: NSError?
        NSFileCoordinator().coordinate(readingItemAt: url, options: .withoutChanges, error: &readError) { coordinatedURL in
            result = try? Data(contentsOf: coordinatedURL)
        }
        return result
    }
}

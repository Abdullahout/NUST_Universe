import Foundation

@MainActor
final class CiboViewModel: ObservableObject {
    @Published var cafes: [Cafe] = []
    @Published var query: String = ""
    @Published var isLoading = false

    var filteredCafes: [Cafe] {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !q.isEmpty else { return cafes }
        return cafes.filter { cafe in
            cafe.name.lowercased().contains(q) ||
            cafe.zone.lowercased().contains(q) ||
            cafe.menuItems.contains { $0.itemName.lowercased().contains(q) || $0.category.lowercased().contains(q) }
        }
    }

    init() {
        Task { await refresh() }
    }

    func refresh() async {
        isLoading = true
        do {
            cafes = try await APIClient.shared.getCafes()
        } catch {}
        isLoading = false
    }
}

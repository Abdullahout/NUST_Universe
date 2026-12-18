import SwiftUI

struct CiboView: View {
    @EnvironmentObject private var ciboVM: CiboViewModel
    private let columns = [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)]

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                NUHeaderBar(trailing: AnyView(
                    Button {
                        Task { await ciboVM.refresh() }
                    } label: {
                        Image(systemName: "arrow.clockwise")
                            .foregroundColor(.white)
                    }
                ))

                VStack(spacing: 0) {
                    HStack {
                        Image(systemName: "magnifyingglass").foregroundColor(NUTheme.textSecondary)
                        TextField("Search cafes or dishes…", text: $ciboVM.query)
                        if !ciboVM.query.isEmpty {
                            Button { ciboVM.query = "" } label: {
                                Image(systemName: "xmark.circle.fill").foregroundColor(.gray)
                            }
                        }
                    }
                    .padding(10)
                    .background(.white)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(NUTheme.outline))
                    .padding(14)

                    ScrollView {
                        if ciboVM.filteredCafes.isEmpty {
                            Image(systemName: "fork.knife")
                                .font(.largeTitle)
                                .foregroundColor(NUTheme.textSecondary.opacity(0.4))
                                .padding(.top, 60)
                        } else {
                            LazyVGrid(columns: columns, spacing: 12) {
                                ForEach(ciboVM.filteredCafes) { cafe in
                                    NavigationLink(value: cafe) {
                                        CafeGridCardView(cafe: cafe)
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                            .padding(.horizontal, 14)
                            .padding(.bottom, 20)
                        }
                    }
                    .refreshable { await ciboVM.refresh() }
                }
                .background(NUTheme.mistTealBg)
            }
            .navigationBarHidden(true)
            .navigationDestination(for: Cafe.self) { cafe in
                CafeDetailView(cafe: cafe)
            }
        }
    }
}

private struct CafeBannerImage: View {
    let urlString: String?
    let title: String

    private var monogram: String {
        let words = title.split(separator: " ")
        if words.count >= 2 {
            return "\(words[0].prefix(1))\(words[1].prefix(1))".uppercased()
        }
        return String(title.prefix(3)).uppercased()
    }

    var body: some View {
        if let s = urlString, s.hasPrefix("http"), let url = URL(string: s) {
            AsyncImage(url: url) { phase in
                if let img = phase.image {
                    img.resizable().scaledToFill()
                } else {
                    monogramView
                }
            }
        } else {
            monogramView
        }
    }

    private var monogramView: some View {
        ZStack {
            NUTheme.headerGradient
            Text(monogram)
                .font(.title2.weight(.heavy))
                .foregroundColor(.white)
                .padding(.horizontal, 14)
                .padding(.vertical, 6)
                .background(.white.opacity(0.2))
                .clipShape(RoundedRectangle(cornerRadius: 12))
        }
    }
}

private struct CafeGridCardView: View {
    let cafe: Cafe

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            CafeBannerImage(urlString: cafe.bannerImageUrl, title: cafe.name)
                .frame(height: 112)
                .clipped()

            Rectangle().fill(NUTheme.petrolCyan).frame(height: 3)

            VStack(alignment: .leading, spacing: 4) {
                Text(cafe.name)
                    .font(.subheadline.weight(.bold))
                    .foregroundColor(NUTheme.textPrimary)
                    .lineLimit(2)
                Text(cafe.priceTier)
                    .font(.caption2)
                    .foregroundColor(NUTheme.textSecondary)
                    .lineLimit(1)
            }
            .padding(10)
            .frame(maxWidth: .infinity, minHeight: 58, alignment: .leading)
        }
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(NUTheme.outline))
    }
}

struct CafeDetailView: View {
    @EnvironmentObject private var communityVM: CommunityViewModel
    let cafe: Cafe
    @State private var showReviewSheet = false

    private var reviewsBundle: CafeReviewsResponse? {
        communityVM.cafeReviewsByCafeId[cafe.id]
    }

    private var groupedMenu: [(category: String, items: [MenuItem])] {
        let grouped = Dictionary(grouping: cafe.menuItems) { $0.category }
        var seen = Set<String>()
        var order: [String] = []
        for item in cafe.menuItems where !seen.contains(item.category) {
            seen.insert(item.category)
            order.append(item.category)
        }
        return order.map { ($0, grouped[$0] ?? []) }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                // Header card
                VStack(alignment: .leading, spacing: 0) {
                    CafeBannerImage(urlString: cafe.bannerImageUrl, title: cafe.name)
                        .frame(height: 165)
                        .clipped()

                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text(cafe.name).font(.title3.weight(.bold))
                            Spacer()
                            Text(cafe.priceTier)
                                .font(.caption.weight(.semibold))
                                .foregroundColor(NUTheme.petrolCyan)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(NUTheme.petrolContainer)
                                .clipShape(RoundedRectangle(cornerRadius: 6))
                        }
                        HStack(spacing: 12) {
                            Label(cafe.zone, systemImage: "mappin.and.ellipse")
                            Label(cafe.openHours, systemImage: "clock")
                        }
                        .font(.caption)
                        .foregroundColor(NUTheme.textSecondary)
                    }
                    .padding(14)
                }
                .background(.white)
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(NUTheme.outline))

                // Real Trusted-Account Reviews Card (Zero placeholder ratings)
                VStack(alignment: .leading, spacing: 10) {
                    let count = reviewsBundle?.reviewCount ?? 0
                    HStack {
                        HStack(spacing: 6) {
                            Image(systemName: "star.fill")
                                .foregroundColor(count > 0 ? NUTheme.brightMarigold : .gray)
                            Text(count > 0 ? String(format: "%.1f (%d)", reviewsBundle?.overallRating ?? 0, count) : "No reviews yet")
                                .font(.subheadline.monospaced().weight(.bold))
                        }
                        Spacer()
                        if communityVM.isTrustedReviewer {
                            Button {
                                showReviewSheet = true
                            } label: {
                                Label("Review", systemImage: "square.and.pencil")
                                    .font(.caption.weight(.bold))
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(NUTheme.coralFlame)
                                    .clipShape(RoundedRectangle(cornerRadius: 10))
                            }
                        } else if communityVM.isSignedIn {
                            Text("Trusted (2 posts) to review")
                                .font(.caption2.weight(.semibold))
                                .foregroundColor(NUTheme.textSecondary)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(NUTheme.mistTealBg)
                                .clipShape(RoundedRectangle(cornerRadius: 6))
                        }
                    }

                    if let b = reviewsBundle, b.reviewCount > 0 {
                        ScoreBarRow(label: "Taste", icon: "fork.knife", score: b.tasteScore, color: NUTheme.petrolCyan)
                        ScoreBarRow(label: "Hygiene", icon: "sparkles", score: b.hygieneScore, color: NUTheme.vividEmerald)
                        ScoreBarRow(label: "Value", icon: "banknote", score: b.valueScore, color: NUTheme.brightMarigold)

                        if !b.reviews.isEmpty {
                            Divider()
                            ForEach(b.reviews.prefix(8)) { rev in
                                VStack(alignment: .leading, spacing: 3) {
                                    HStack {
                                        Text("u/\(rev.authorHandle)").font(.caption.weight(.bold)).foregroundColor(NUTheme.petrolCyan)
                                        Text(String(format: "★ %.1f", rev.overallRating)).font(.caption.monospaced().weight(.bold)).foregroundColor(NUTheme.brightMarigold)
                                        Text(formatRelativeTime(ms: rev.updatedAt)).font(.caption2).foregroundColor(NUTheme.textSecondary)
                                        Spacer()
                                        if rev.canDelete {
                                            Button {
                                                Task { await communityVM.deleteCafeReview(cafeId: cafe.id, reviewId: rev.id) }
                                            } label: {
                                                Image(systemName: "trash").font(.caption).foregroundColor(NUTheme.textSecondary)
                                            }
                                        }
                                    }
                                    if !rev.comment.isEmpty {
                                        Text(rev.comment).font(.caption).foregroundColor(NUTheme.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
                .padding(14)
                .background(.white)
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(NUTheme.outline))

                // Menu items
                ForEach(groupedMenu, id: \.category) { group in
                    Text(group.category.uppercased())
                        .font(.caption.weight(.bold))
                        .foregroundColor(NUTheme.petrolCyan)
                        .padding(.top, 4)

                    ForEach(group.items) { item in
                        HStack {
                            Text(item.itemName)
                                .font(.subheadline.weight(.medium))
                                .foregroundColor(NUTheme.textPrimary)
                            Spacer()
                            Text("PKR \(item.pricePkr)")
                                .font(.caption.monospaced().weight(.bold))
                                .foregroundColor(item.isAvailable ? NUTheme.vividEmerald : .gray)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(item.isAvailable ? NUTheme.emeraldBg : NUTheme.mistTealBg)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                        .padding(12)
                        .background(.white)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(NUTheme.outline))
                    }
                }
            }
            .padding(14)
        }
        .background(NUTheme.mistTealBg)
        .navigationTitle(cafe.name)
        .navigationBarTitleDisplayMode(.inline)
        .task { await communityVM.loadCafeReviews(cafeId: cafe.id) }
        .sheet(isPresented: $showReviewSheet) {
            TrustedCafeReviewSheet(cafeId: cafe.id)
        }
    }
}

private struct ScoreBarRow: View {
    let label: String
    let icon: String
    let score: Double
    let color: Color

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: icon).font(.caption).foregroundColor(color).frame(width: 16)
            Text(label).font(.caption).foregroundColor(NUTheme.textSecondary).frame(width: 52, alignment: .leading)
            ProgressView(value: min(max(score / 5.0, 0), 1))
                .tint(color)
            Text(String(format: "%.1f", score)).font(.caption.monospaced().weight(.semibold))
        }
    }
}

private struct TrustedCafeReviewSheet: View {
    @EnvironmentObject private var vm: CommunityViewModel
    @Environment(\.dismiss) private var dismiss
    let cafeId: String

    @State private var taste: Double = 4.0
    @State private var hygiene: Double = 4.0
    @State private var value: Double = 4.0
    @State private var comment: String = ""

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    VStack(alignment: .leading) {
                        Text(String(format: "Taste: %.1f / 5", taste)).font(.subheadline)
                        Slider(value: $taste, in: 1...5, step: 0.5)
                    }
                    VStack(alignment: .leading) {
                        Text(String(format: "Hygiene: %.1f / 5", hygiene)).font(.subheadline)
                        Slider(value: $hygiene, in: 1...5, step: 0.5)
                    }
                    VStack(alignment: .leading) {
                        Text(String(format: "Value: %.1f / 5", value)).font(.subheadline)
                        Slider(value: $value, in: 1...5, step: 0.5)
                    }
                }
                Section {
                    TextField("Comment (optional)", text: $comment, axis: .vertical)
                        .lineLimit(2...4)
                }
            }
            .navigationTitle("Write Review")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Publish") {
                        Task {
                            if await vm.submitCafeReview(cafeId: cafeId, taste: taste, hygiene: hygiene, value: value, comment: comment) {
                                dismiss()
                            }
                        }
                    }
                    .disabled(vm.isSubmitting)
                }
            }
        }
    }
}

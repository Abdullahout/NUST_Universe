import SwiftUI

enum AppTab: Hashable {
    case feed, shuttles, cibo, profile
}

struct MainTabView: View {
    @EnvironmentObject private var communityVM: CommunityViewModel
    @State private var selectedTab: AppTab = .feed

    var body: some View {
        ZStack(alignment: .bottom) {
            TabView(selection: $selectedTab) {
                FeedView(onRequestSignIn: { selectedTab = .profile })
                    .tabItem {
                        Label("Feed", systemImage: "bubble.left.and.bubble.right.fill")
                    }
                    .tag(AppTab.feed)

                ShuttlesView()
                    .tabItem {
                        Label("Shuttles", systemImage: "bus.fill")
                    }
                    .tag(AppTab.shuttles)

                CiboView()
                    .tabItem {
                        Label("Cibo", systemImage: "fork.knife")
                    }
                    .tag(AppTab.cibo)

                ProfileView()
                    .tabItem {
                        Label("Profile", systemImage: "person.fill")
                    }
                    .tag(AppTab.profile)
            }

            if let toast = communityVM.toastMessage {
                Text(toast)
                    .font(.footnote.weight(.semibold))
                    .foregroundColor(.white)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(NUTheme.petrolDeep.opacity(0.95))
                    .clipShape(Capsule())
                    .shadow(radius: 6)
                    .padding(.bottom, 64)
                    .transition(.opacity.combined(with: .move(edge: .bottom)))
            }
        }
        .animation(.easeInOut(duration: 0.2), value: communityVM.toastMessage)
    }
}

struct NUHeaderBar: View {
    var trailing: AnyView? = nil

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Text("NUST Universe")
                    .font(.title3.weight(.heavy))
                    .foregroundColor(.white)
                Spacer()
                if let trailing { trailing }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .background(NUTheme.headerGradient)

            Rectangle()
                .fill(NUTheme.accentTrimGradient)
                .frame(height: 3)
        }
    }
}

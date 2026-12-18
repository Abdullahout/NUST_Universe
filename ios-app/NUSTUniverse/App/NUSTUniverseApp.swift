import SwiftUI

@main
struct NUSTUniverseApp: App {
    @StateObject private var communityVM = CommunityViewModel()
    @StateObject private var shuttlesVM = ShuttlesViewModel()
    @StateObject private var ciboVM = CiboViewModel()

    var body: some Scene {
        WindowGroup {
            MainTabView()
                .environmentObject(communityVM)
                .environmentObject(shuttlesVM)
                .environmentObject(ciboVM)
                .tint(NUTheme.petrolCyan)
        }
    }
}

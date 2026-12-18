import MapKit
import SwiftUI

struct ShuttlesView: View {
    @EnvironmentObject private var vm: ShuttlesViewModel
    @State private var showMenu = false

    var body: some View {
        VStack(spacing: 0) {
            NUHeaderBar()

            ZStack {
                Map(coordinateRegion: $vm.region, showsUserLocation: true, annotationItems: vm.shuttles) { item in
                    MapAnnotation(coordinate: item.shuttle.coordinate) {
                        Button {
                            vm.selectedShuttleId = item.id
                        } label: {
                            VStack(spacing: 2) {
                                Text(item.shuttle.shuttleNumber)
                                    .font(.caption2.weight(.heavy))
                                    .foregroundColor(.white)
                                Image(systemName: "bus.fill")
                                    .font(.caption)
                                    .foregroundColor(.white)
                            }
                            .frame(width: 38, height: 38)
                            .background(trendColor(item.trend))
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                            .overlay(
                                RoundedRectangle(cornerRadius: 10)
                                    .stroke(.white, lineWidth: vm.selectedShuttleId == item.id ? 2.5 : 1.5)
                            )
                            .shadow(radius: 4)
                        }
                    }
                }
                .ignoresSafeArea(edges: .bottom)

                // Top status & menu controls
                VStack {
                    HStack {
                        HStack(spacing: 6) {
                            Circle()
                                .fill(vm.isOffline ? NUTheme.roseBerry : (vm.isConnecting ? NUTheme.brightMarigold : NUTheme.vividEmerald))
                                .frame(width: 8, height: 8)
                            Text(
                                vm.isOffline ? "Offline" :
                                vm.isConnecting ? "Connecting…" :
                                "LIVE · \(vm.activeCount) Active"
                            )
                            .font(.caption.weight(.bold))
                            .foregroundColor(NUTheme.textPrimary)
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .background(.ultraThinMaterial)
                        .clipShape(RoundedRectangle(cornerRadius: 12))

                        Spacer()

                        Button {
                            showMenu = true
                        } label: {
                            HStack(spacing: 6) {
                                Image(systemName: "line.3.horizontal")
                                    .foregroundColor(NUTheme.petrolCyan)
                                if !vm.shuttles.isEmpty {
                                    Text("\(vm.shuttles.count)")
                                        .font(.caption2.weight(.bold))
                                        .foregroundColor(.white)
                                        .padding(.horizontal, 6)
                                        .padding(.vertical, 2)
                                        .background(NUTheme.petrolCyan)
                                        .clipShape(Capsule())
                                }
                            }
                            .padding(.horizontal, 12)
                            .padding(.vertical, 9)
                            .background(.white.opacity(0.95))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                            .shadow(radius: 3)
                        }
                    }
                    .padding(14)

                    Spacer()

                    if let selected = vm.selectedShuttle {
                        ShuttleSelectedCard(
                            item: selected,
                            onFocus: { vm.focus(on: selected) },
                            onDismiss: { vm.selectedShuttleId = nil }
                        )
                        .padding(14)
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                    }
                }
            }
        }
        .sheet(isPresented: $showMenu) {
            ShuttlesMenuSheet(isPresented: $showMenu, locationService: vm.locationService)
        }
        .onAppear {
            vm.locationService.startUpdating()
        }
    }
}

private func trendColor(_ trend: ShuttleMovementTrend) -> Color {
    switch trend {
    case .approaching: return NUTheme.vividEmerald
    case .movingAway: return NUTheme.roseBerry
    case .active: return NUTheme.petrolCyan
    case .stopped: return .gray
    }
}

private struct SeatBadgeView: View {
    let pred: ShuttleSeatPrediction

    var body: some View {
        let fg = pred.seatAvailable ? NUTheme.vividEmerald : NUTheme.roseBerry
        let bg = pred.seatAvailable ? NUTheme.emeraldBg : NUTheme.roseBg
        HStack {
            HStack(spacing: 6) {
                Image(systemName: "figure.seated.seatbelt")
                    .foregroundColor(fg)
                VStack(alignment: .leading, spacing: 1) {
                    Text(pred.seatAvailable ? "Seats: Yes (\(pred.confidencePercent)%)" : "Seats: No (\(pred.confidencePercent)%)")
                        .font(.caption.weight(.bold))
                        .foregroundColor(fg)
                    Text("~\(pred.estimatedFreeSeats)/\(pred.seatCapacity) free")
                        .font(.caption2)
                        .foregroundColor(NUTheme.textSecondary)
                }
            }
            Spacer()
            HStack(spacing: 4) {
                Image(systemName: pred.stopHeatLabel == "Cold" ? "snowflake" : "flame.fill")
                    .font(.caption2)
                Text(pred.currentOrNextStop)
                    .font(.caption2.weight(.semibold))
                    .lineLimit(1)
            }
            .foregroundColor(pred.stopHeatLabel == "Hot" ? NUTheme.roseBerry : NUTheme.petrolCyan)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 8)
        .background(bg)
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }
}

private struct ShuttleSelectedCard: View {
    let item: ShuttleWithDistance
    let onFocus: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Text(item.shuttle.shuttleNumber)
                    .font(.headline.weight(.bold))
                    .foregroundColor(.white)
                    .frame(width: 44, height: 44)
                    .background(trendColor(item.trend))
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 6) {
                        Text(item.shuttle.name).font(.headline)
                        Text(item.trend.rawValue)
                            .font(.caption2.weight(.bold))
                            .foregroundColor(trendColor(item.trend))
                            .padding(.horizontal, 7)
                            .padding(.vertical, 2)
                            .background(trendColor(item.trend).opacity(0.14))
                            .clipShape(Capsule())
                    }
                    HStack(spacing: 4) {
                        Text(item.shuttle.routeName)
                        if let dist = item.distanceMeters {
                            Text("• \(GeoFormatter.formatDistance(dist))")
                        }
                        if item.shuttle.isActive, let min = item.estimatedMinutes {
                            Text("(\(min) min)")
                        }
                    }
                    .font(.caption)
                    .foregroundColor(NUTheme.textSecondary)
                }
                .onTapGesture(perform: onFocus)
                Spacer()
                Button(action: onDismiss) {
                    Image(systemName: "xmark.circle.fill")
                        .font(.title3)
                        .foregroundColor(.gray)
                }
            }
            if let pred = item.seatPrediction {
                SeatBadgeView(pred: pred)
            }
        }
        .padding(14)
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(trendColor(item.trend), lineWidth: 1.5))
        .shadow(radius: 6)
    }
}

private struct ShuttlesMenuSheet: View {
    @EnvironmentObject private var vm: ShuttlesViewModel
    @Binding var isPresented: Bool
    @ObservedObject var locationService: LocationService

    var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack(spacing: 10) {
                        ActionTile(title: "Locate Me", icon: "location.fill", primary: true) {
                            vm.centerOnUser()
                            isPresented = false
                        }
                        ActionTile(title: "Fit Map", icon: "map", primary: false) {
                            vm.fitCampus()
                            isPresented = false
                        }
                        ActionTile(title: "Refresh", icon: "arrow.clockwise", primary: false) {
                            Task { await vm.refreshNow() }
                        }
                    }
                    .listRowInsets(EdgeInsets(top: 8, leading: 12, bottom: 8, trailing: 12))
                    .listRowBackground(Color.clear)
                }

                if !locationService.isAuthorized {
                    Section {
                        HStack {
                            Image(systemName: "location.slash.fill").foregroundColor(NUTheme.petrolCyan)
                            Text("Enable GPS to see shuttle distance & direction.")
                                .font(.footnote)
                            Spacer()
                            Button("Enable") {
                                locationService.requestPermission()
                            }
                            .buttonStyle(.borderedProminent)
                        }
                    }
                }

                Section {
                    HStack {
                        LegendDot(color: NUTheme.vividEmerald, text: "Approaching")
                        Spacer()
                        LegendDot(color: NUTheme.roseBerry, text: "Moving Away")
                        Spacer()
                        LegendDot(color: .gray, text: "Stopped")
                    }
                    .font(.caption)
                }

                if let closest = vm.closestShuttle {
                    Section("Closest Shuttle") {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(closest.shuttle.name).font(.headline)
                                    Text(closest.shuttle.routeName).font(.caption).foregroundColor(NUTheme.textSecondary)
                                }
                                Spacer()
                                if let dist = closest.distanceMeters {
                                    Text(GeoFormatter.formatDistance(dist))
                                        .font(.subheadline.monospaced().weight(.bold))
                                        .foregroundColor(NUTheme.petrolCyan)
                                }
                            }
                            if let pred = closest.seatPrediction {
                                SeatBadgeView(pred: pred)
                            }
                            Button("Locate") {
                                vm.focus(on: closest)
                                isPresented = false
                            }
                            .buttonStyle(.bordered)
                        }
                    }
                }

                Section("All Shuttles") {
                    if vm.shuttles.isEmpty {
                        Text(vm.isConnecting ? "Connecting to live shuttle feed…" : "No shuttles broadcasting right now.")
                            .font(.footnote)
                            .foregroundColor(NUTheme.textSecondary)
                    } else {
                        ForEach(vm.shuttles) { item in
                            Button {
                                vm.focus(on: item)
                                isPresented = false
                            } label: {
                                HStack {
                                    Text(item.shuttle.shuttleNumber)
                                        .font(.caption.weight(.bold))
                                        .foregroundColor(.white)
                                        .frame(width: 36, height: 36)
                                        .background(trendColor(item.trend))
                                        .clipShape(RoundedRectangle(cornerRadius: 8))
                                    VStack(alignment: .leading) {
                                        Text(item.shuttle.name).font(.subheadline.weight(.semibold)).foregroundColor(NUTheme.textPrimary)
                                        Text(item.shuttle.routeName).font(.caption).foregroundColor(NUTheme.textSecondary)
                                    }
                                    Spacer()
                                    if let pred = item.seatPrediction {
                                        Text(pred.seatAvailable ? "Seats: Yes" : "Seats: No")
                                            .font(.caption2.weight(.bold))
                                            .foregroundColor(pred.seatAvailable ? NUTheme.vividEmerald : NUTheme.roseBerry)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            .navigationTitle("Shuttles")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { isPresented = false }
                }
            }
        }
    }
}

private struct ActionTile: View {
    let title: String
    let icon: String
    let primary: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 4) {
                Image(systemName: icon).font(.subheadline)
                Text(title).font(.caption2.weight(.semibold))
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .foregroundColor(primary ? .white : NUTheme.petrolCyan)
            .background(primary ? NUTheme.petrolCyan : NUTheme.petrolContainer.opacity(0.6))
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
        .buttonStyle(.plain)
    }
}

private struct LegendDot: View {
    let color: Color
    let text: String
    var body: some View {
        HStack(spacing: 5) {
            Circle().fill(color).frame(width: 9, height: 9)
            Text(text).foregroundColor(NUTheme.textSecondary)
        }
    }
}

import CoreLocation
import Foundation
import MapKit

@MainActor
final class ShuttlesViewModel: ObservableObject {
    @Published var shuttles: [ShuttleWithDistance] = []
    @Published var selectedShuttleId: String?
    @Published var isOffline = false
    @Published var isConnecting = true
    @Published var lastSynced: Date?
    @Published var region = MKCoordinateRegion(
        center: CLLocationCoordinate2D(latitude: 33.6425, longitude: 72.9910),
        span: MKCoordinateSpan(latitudeDelta: 0.016, longitudeDelta: 0.016)
    )

    let locationService = LocationService()
    private let feedService = ShuttleFeedService()
    private var previousDistances: [String: Double] = [:]
    private var predictionsById: [String: ShuttleSeatPrediction] = [:]
    private var predictionsByBus: [String: ShuttleSeatPrediction] = [:]
    private var pollTask: Task<Void, Never>?

    var activeCount: Int { shuttles.filter { $0.shuttle.isActive }.count }
    var closestShuttle: ShuttleWithDistance? {
        let active = shuttles.filter { $0.shuttle.isActive }
        let pool = active.isEmpty ? shuttles : active
        return pool.first
    }
    var selectedShuttle: ShuttleWithDistance? {
        guard let id = selectedShuttleId else { return nil }
        return shuttles.first { $0.id == id }
    }

    init() {
        startPolling()
    }

    deinit {
        pollTask?.cancel()
    }

    func startPolling() {
        pollTask?.cancel()
        pollTask = Task {
            var tick = 0
            while !Task.isCancelled {
                await refreshOnce(fetchSeats: tick % 3 == 0)
                tick += 1
                try? await Task.sleep(nanoseconds: 4_000_000_000)
            }
        }
    }

    func refreshNow() async {
        await refreshOnce(fetchSeats: true)
    }

    func centerOnUser() {
        if let loc = locationService.userLocation {
            region = MKCoordinateRegion(
                center: loc.coordinate,
                span: MKCoordinateSpan(latitudeDelta: 0.008, longitudeDelta: 0.008)
            )
        } else {
            locationService.requestPermission()
        }
    }

    func fitCampus() {
        region = MKCoordinateRegion(
            center: CLLocationCoordinate2D(latitude: 33.6425, longitude: 72.9910),
            span: MKCoordinateSpan(latitudeDelta: 0.016, longitudeDelta: 0.016)
        )
    }

    func focus(on item: ShuttleWithDistance) {
        selectedShuttleId = item.id
        region = MKCoordinateRegion(
            center: item.shuttle.coordinate,
            span: MKCoordinateSpan(latitudeDelta: 0.007, longitudeDelta: 0.007)
        )
    }

    private func refreshOnce(fetchSeats: Bool) async {
        if fetchSeats {
            if let predResp = try? await APIClient.shared.getShuttlePredictions() {
                predictionsById = Dictionary(uniqueKeysWithValues: predResp.predictions.map { ($0.shuttleId, $0) })
                predictionsByBus = Dictionary(
                    predResp.predictions.compactMap { p in
                        guard let bus = p.busNumber, !bus.isEmpty else { return nil }
                        return (bus, p)
                    },
                    uniquingKeysWith: { first, _ in first }
                )
            }
        }

        do {
            let raw = try await feedService.fetchShuttles()
            let userLoc = locationService.userLocation
            let enriched: [ShuttleWithDistance] = raw.map { s in
                let dist = userLoc.map {
                    $0.distance(from: CLLocation(latitude: s.latitude, longitude: s.longitude))
                }
                let eta = dist.map { GeoFormatter.estimateMinutes(distanceMeters: $0, speedKmh: s.speedKmh) }
                let trend: ShuttleMovementTrend
                if !s.isActive {
                    trend = .stopped
                } else if let dist, let prev = previousDistances[s.id] {
                    if dist < prev - 6 { trend = .approaching }
                    else if dist > prev + 6 { trend = .movingAway }
                    else { trend = .active }
                } else {
                    trend = .active
                }
                if let dist { previousDistances[s.id] = dist }
                let pred = predictionsById[s.id] ?? predictionsByBus[s.shuttleNumber]
                return ShuttleWithDistance(
                    shuttle: s,
                    distanceMeters: dist,
                    estimatedMinutes: eta,
                    trend: trend,
                    seatPrediction: pred
                )
            }.sorted { a, b in
                if a.shuttle.isActive != b.shuttle.isActive { return a.shuttle.isActive }
                return (a.distanceMeters ?? .greatestFiniteMagnitude) < (b.distanceMeters ?? .greatestFiniteMagnitude)
            }

            shuttles = enriched
            isConnecting = false
            isOffline = false
            lastSynced = Date()
        } catch {
            isConnecting = false
            isOffline = true
        }
    }
}

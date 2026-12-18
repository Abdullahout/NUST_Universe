import CoreLocation
import Foundation

enum ShuttleMovementTrend: String {
    case approaching = "Approaching"
    case movingAway = "Moving Away"
    case active = "Active"
    case stopped = "Stopped"
}

struct Shuttle: Identifiable, Equatable {
    let id: String
    let name: String
    let shuttleNumber: String
    let routeName: String
    let latitude: Double
    let longitude: Double
    let speedKmh: Double
    let isActive: Bool
    let rawStatus: String

    var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: latitude, longitude: longitude)
    }
}

struct ShuttleSeatPrediction: Codable, Equatable {
    let shuttleId: String
    let busNumber: String?
    let name: String?
    let isActive: Bool?
    let seatAvailable: Bool
    let availabilityLabel: String?
    let pSeatAvailable: Double?
    let confidencePercent: Int
    let confidence: String?
    let estimatedFreeSeats: Int
    let seatCapacity: Int
    let currentOrNextStop: String
    let stopTemperature: Double?
    let stopHeatLabel: String
}

struct ShuttlePredictionsResponse: Codable {
    let generatedAt: Int64?
    let feedMode: String?
    let timeOfDayBusyness: Double?
    let predictions: [ShuttleSeatPrediction]
}

struct ShuttleWithDistance: Identifiable, Equatable {
    var id: String { shuttle.id }
    let shuttle: Shuttle
    let distanceMeters: Double?
    let estimatedMinutes: Int?
    let trend: ShuttleMovementTrend
    let seatPrediction: ShuttleSeatPrediction?
}

enum GeoFormatter {
    static func formatDistance(_ meters: Double) -> String {
        if meters < 1000 {
            return "\(Int(meters.rounded())) m"
        }
        return String(format: "%.1f km", meters / 1000.0)
    }

    static func estimateMinutes(distanceMeters: Double, speedKmh: Double) -> Int {
        let effectiveSpeedKmh = max(12.0, min(speedKmh > 2 ? speedKmh : 18.0, 40.0))
        let metersPerMin = (effectiveSpeedKmh * 1000.0) / 60.0
        return max(1, Int((distanceMeters / metersPerMin).rounded()))
    }
}

import CoreLocation
import Foundation

final class ShuttleFeedService {
    static let rtdbUrl = "https://nust-shuttles-default-rtdb.firebaseio.com/shuttles.json"

    func fetchShuttles() async throws -> [Shuttle] {
        guard let url = URL(string: Self.rtdbUrl) else { return [] }
        var req = URLRequest(url: url)
        req.timeoutInterval = 12
        let (data, _) = try await URLSession.shared.data(for: req)
        guard let json = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
            return []
        }
        return parseShuttleNodes(json)
    }

    private func parseShuttleNodes(_ root: [String: Any]) -> [Shuttle] {
        var result: [Shuttle] = []
        for (key, value) in root {
            guard let dict = value as? [String: Any] else { continue }
            guard let lat = extractDouble(dict, keys: ["lat", "latitude", "Lat", "Latitude"]),
                  let lng = extractDouble(dict, keys: ["lng", "lon", "longitude", "Lng", "Longitude"]),
                  lat.isFinite, lng.isFinite, abs(lat) > 1.0, abs(lng) > 1.0 else {
                continue
            }
            let busNum = extractString(dict, keys: ["busNumber", "shuttleNumber", "number", "bus_no"]) ?? key.filter(\.isNumber)
            let name = extractString(dict, keys: ["name", "title", "label"]) ?? (busNum.isEmpty ? "Shuttle \(key)" : "Shuttle \(busNum)")
            let route = extractString(dict, keys: ["route", "routeName", "destination"]) ?? "H-12 Campus Loop"
            let speed = extractDouble(dict, keys: ["speed", "speedKmh", "velocity"]) ?? 0.0
            let statusStr = extractString(dict, keys: ["status", "state"]) ?? ""
            let explicitActive = dict["isActive"] as? Bool ?? dict["active"] as? Bool
            let isActive = explicitActive ?? (speed > 1.5 || statusStr.lowercased() == "active" || statusStr.lowercased() == "moving")

            result.append(
                Shuttle(
                    id: key,
                    name: name,
                    shuttleNumber: busNum.isEmpty ? String(key.prefix(3)) : busNum,
                    routeName: route,
                    latitude: lat,
                    longitude: lng,
                    speedKmh: speed,
                    isActive: isActive,
                    rawStatus: statusStr.isEmpty ? (isActive ? "Active" : "Stopped") : statusStr
                )
            )
        }
        return result
    }

    private func extractDouble(_ dict: [String: Any], keys: [String]) -> Double? {
        for k in keys {
            if let d = dict[k] as? Double { return d }
            if let i = dict[k] as? Int { return Double(i) }
            if let s = dict[k] as? String, let d = Double(s) { return d }
        }
        if let loc = dict["location"] as? [String: Any] {
            return extractDouble(loc, keys: keys)
        }
        return nil
    }

    private func extractString(_ dict: [String: Any], keys: [String]) -> String? {
        for k in keys {
            if let s = dict[k] as? String, !s.trimmingCharacters(in: .whitespaces).isEmpty {
                return s.trimmingCharacters(in: .whitespaces)
            }
            if let i = dict[k] as? Int { return String(i) }
        }
        return nil
    }
}

final class LocationService: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let manager = CLLocationManager()
    @Published var userLocation: CLLocation?
    @Published var authorizationStatus: CLAuthorizationStatus = .notDetermined

    override init() {
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyNearestTenMeters
        authorizationStatus = manager.authorizationStatus
    }

    var isAuthorized: Bool {
        authorizationStatus == .authorizedWhenInUse || authorizationStatus == .authorizedAlways
    }

    func requestPermission() {
        manager.requestWhenInUseAuthorization()
    }

    func startUpdating() {
        if isAuthorized {
            manager.startUpdatingLocation()
        }
    }

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        DispatchQueue.main.async {
            self.authorizationStatus = manager.authorizationStatus
            if self.isAuthorized {
                self.manager.startUpdatingLocation()
            }
        }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let latest = locations.last else { return }
        DispatchQueue.main.async {
            self.userLocation = latest
        }
    }
}

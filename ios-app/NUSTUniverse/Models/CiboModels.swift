import Foundation

struct MenuItem: Codable, Identifiable, Equatable, Hashable {
    let id: String
    let category: String
    let itemName: String
    let pricePkr: Int
    let isAvailable: Bool
    let testerNote: String?
}

struct Cafe: Codable, Identifiable, Equatable, Hashable {
    let id: String
    let shortCode: String
    let name: String
    let zone: String
    let openHours: String
    let priceTier: String
    let overallRating: Double
    let tasteScore: Double
    let hygieneScore: Double
    let valueScore: Double
    let reviewCount: Int?
    let bannerImageUrl: String?
    let menuItems: [MenuItem]
}

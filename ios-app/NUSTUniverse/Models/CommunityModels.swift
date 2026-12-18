import Foundation

struct StudentUser: Codable, Identifiable, Equatable {
    let id: String
    let handle: String
    let emailMasked: String
    let department: String
    let batch: String
    let bio: String
    let trustTier: String
    let approvedPostsCount: Int
    let postsCount: Int
    let pendingPostsCount: Int
    let commentsCount: Int
    let reactionsReceived: Int
    let createdAt: Int64
}

struct StoredSession: Codable, Equatable {
    let token: String
    var user: StudentUser
}

struct BlockedUser: Codable, Identifiable, Equatable {
    let id: String
    let handle: String
    let department: String
}

struct CommunityBoard: Codable, Identifiable, Equatable {
    let id: String
    let name: String
    let title: String
    let description: String?
    let colorHex: String?
    let postCount: Int?

    static let defaults: [CommunityBoard] = [
        .init(id: "NUST", name: "c/NUST", title: "NUST H-12", description: nil, colorHex: "#0D5E6E", postCount: 0),
        .init(id: "SMME", name: "c/SMME", title: "SMME", description: nil, colorHex: "#FF5A36", postCount: 0),
        .init(id: "SEECS", name: "c/SEECS", title: "SEECS", description: nil, colorHex: "#0F9D6E", postCount: 0),
        .init(id: "NBS", name: "c/NBS", title: "NBS", description: nil, colorHex: "#E88C00", postCount: 0),
        .init(id: "SADA", name: "c/SADA", title: "SADA", description: nil, colorHex: "#E11D64", postCount: 0),
        .init(id: "SCME", name: "c/SCME", title: "SCME", description: nil, colorHex: "#6D4AFF", postCount: 0),
        .init(id: "NICE", name: "c/NICE", title: "NICE", description: nil, colorHex: "#0284C7", postCount: 0),
        .init(id: "S3H", name: "c/S3H", title: "S3H", description: nil, colorHex: "#D97706", postCount: 0),
        .init(id: "ASAB", name: "c/ASAB", title: "ASAB", description: nil, colorHex: "#059669", postCount: 0),
        .init(id: "SNS", name: "c/SNS", title: "SNS", description: nil, colorHex: "#4F46E5", postCount: 0),
        .init(id: "NSHS", name: "c/NSHS", title: "NSHS", description: nil, colorHex: "#DC2626", postCount: 0)
    ]
}

struct CommunityPost: Codable, Identifiable, Equatable {
    let id: String
    let communityId: String
    let communityName: String
    let authorId: String?
    let authorHandle: String
    let authorDepartment: String
    let authorBatch: String?
    let authorTrustTier: String
    let flair: String
    let title: String
    let body: String
    let imageUrl: String
    let status: String
    let isPinned: Bool
    let reactionCounts: [String: Int]
    let totalReactions: Int
    let viewerReaction: String?
    let commentCount: Int
    let canDelete: Bool
    let createdAt: Int64
}

struct CommunityComment: Codable, Identifiable, Equatable {
    let id: String
    let postId: String
    let parentCommentId: String?
    let authorId: String?
    let authorHandle: String
    let authorDepartment: String
    let authorBatch: String?
    let authorTrustTier: String
    let body: String
    let createdAt: Int64
}

struct RequestOtpResponse: Codable {
    let ok: Bool
    let email: String
    let isExistingUser: Bool
    let inferredDepartment: String
    let inferredBatch: String
    let deliveryMode: String?
    let message: String?
}

struct VerifyOtpResponse: Codable {
    let ok: Bool
    let token: String
    let user: StudentUser
}

struct ProfileBundleResponse: Codable {
    let user: StudentUser
    let posts: [CommunityPost]
    let comments: [CommunityComment]
    let blockedUsers: [BlockedUser]?
}

struct PostsFeedResponse: Codable {
    let communityId: String
    let sort: String
    let posts: [CommunityPost]
}

struct PostDetailResponse: Codable {
    let post: CommunityPost
    let comments: [CommunityComment]
}

struct ReactPostResponse: Codable {
    let ok: Bool
    let post: CommunityPost?
}

struct CreatePostResponse: Codable {
    let ok: Bool
    let status: String
    let message: String?
    let post: CommunityPost?
}

struct CreateCommentResponse: Codable {
    let ok: Bool
    let comment: CommunityComment?
}

struct BlockedUsersResponse: Codable {
    let ok: Bool
    let blockedUsers: [BlockedUser]
}

struct SimpleStatusResponse: Codable {
    let ok: Bool
    let hidden: Bool?
    let message: String?
}

struct CafeReview: Codable, Identifiable, Equatable {
    let id: String
    let cafeId: String
    let authorId: String
    let authorHandle: String
    let authorDepartment: String
    let tasteScore: Double
    let hygieneScore: Double
    let valueScore: Double
    let overallRating: Double
    let comment: String
    let canDelete: Bool
    let createdAt: Int64
    let updatedAt: Int64
}

struct CafeReviewsResponse: Codable, Equatable {
    let reviewCount: Int
    let overallRating: Double
    let tasteScore: Double
    let hygieneScore: Double
    let valueScore: Double
    let reviews: [CafeReview]
}

struct UpsertCafeReviewResponse: Codable {
    let ok: Bool
    let review: CafeReview?
}

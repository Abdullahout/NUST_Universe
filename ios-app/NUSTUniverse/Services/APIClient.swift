import Foundation

enum APIError: LocalizedError {
    case invalidURL
    case unauthorized
    case serverError(String)
    case decodingError

    var errorDescription: String? {
        switch self {
        case .invalidURL: return "Invalid server URL."
        case .unauthorized: return "Sign in required."
        case .serverError(let msg): return msg
        case .decodingError: return "Unexpected server response."
        }
    }
}

final class APIClient {
    static let shared = APIClient()
    static let baseURL = "https://nust.ficer.org"

    private let session: URLSession
    private let decoder = JSONDecoder()

    private init() {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = 18
        config.timeoutIntervalForResource = 25
        self.session = URLSession(configuration: config)
    }

    private func send<T: Decodable>(
        method: String,
        path: String,
        token: String? = nil,
        body: [String: Any]? = nil
    ) async throws -> T {
        guard let url = URL(string: "\(Self.baseURL)\(path)") else {
            throw APIError.invalidURL
        }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        if let token = token, !token.isEmpty {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        if let body = body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try JSONSerialization.data(withJSONObject: body)
        }

        let (data, response) = try await session.data(for: request)
        guard let http = response as? HTTPURLResponse else {
            throw APIError.serverError("Network error.")
        }
        if http.statusCode == 401 {
            throw APIError.unauthorized
        }
        if !(200...299).contains(http.statusCode) {
            if let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
               let msg = obj["error"] as? String, !msg.isEmpty {
                throw APIError.serverError(msg)
            }
            throw APIError.serverError("HTTP \(http.statusCode)")
        }
        do {
            return try decoder.decode(T.self, from: data)
        } catch {
            throw APIError.decodingError
        }
    }

    // MARK: - Auth
    func requestOtp(email: String) async throws -> RequestOtpResponse {
        try await send(method: "POST", path: "/api/auth/request-otp", body: ["email": email])
    }

    func verifyOtp(email: String, code: String, handle: String, department: String, acceptedTerms: Bool) async throws -> VerifyOtpResponse {
        try await send(method: "POST", path: "/api/auth/verify-otp", body: [
            "email": email,
            "code": code,
            "handle": handle,
            "department": department,
            "acceptedTerms": acceptedTerms
        ])
    }

    func getMyProfile(token: String) async throws -> ProfileBundleResponse {
        try await send(method: "GET", path: "/api/auth/me", token: token)
    }

    func updateProfile(token: String, bio: String, department: String) async throws -> StudentUser {
        struct UpdateResp: Codable { let ok: Bool; let user: StudentUser }
        let resp: UpdateResp = try await send(method: "PATCH", path: "/api/auth/profile", token: token, body: [
            "bio": bio,
            "department": department
        ])
        return resp.user
    }

    func logout(token: String) async throws -> SimpleStatusResponse {
        try await send(method: "POST", path: "/api/auth/logout", token: token)
    }

    func deleteAccount(token: String) async throws -> SimpleStatusResponse {
        try await send(method: "DELETE", path: "/api/auth/account", token: token)
    }

    // MARK: - Block / Unblock
    func blockUser(token: String, userId: String) async throws -> BlockedUsersResponse {
        try await send(method: "POST", path: "/api/users/block", token: token, body: ["userId": userId])
    }

    func unblockUser(token: String, userId: String) async throws -> BlockedUsersResponse {
        let enc = userId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? userId
        return try await send(method: "DELETE", path: "/api/users/block/\(enc)", token: token)
    }

    // MARK: - Community
    func getCommunities() async throws -> [CommunityBoard] {
        try await send(method: "GET", path: "/api/communities")
    }

    func getPosts(token: String, communityId: String, sort: String) async throws -> PostsFeedResponse {
        let c = communityId.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? "NUST"
        let s = sort.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? "hot"
        return try await send(method: "GET", path: "/api/posts?community=\(c)&sort=\(s)", token: token)
    }

    func getPostDetail(token: String, postId: String) async throws -> PostDetailResponse {
        let enc = postId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? postId
        return try await send(method: "GET", path: "/api/posts/\(enc)", token: token)
    }

    func createPost(
        token: String,
        communityId: String,
        flair: String,
        title: String,
        body: String,
        imageBase64: String?
    ) async throws -> CreatePostResponse {
        var payload: [String: Any] = [
            "communityId": communityId,
            "flair": flair,
            "title": title,
            "body": body
        ]
        if let b64 = imageBase64 {
            payload["imageBase64"] = b64
            payload["imageFilename"] = "post.jpg"
        }
        return try await send(method: "POST", path: "/api/posts", token: token, body: payload)
    }

    func reactToPost(token: String, postId: String, reaction: String) async throws -> ReactPostResponse {
        let enc = postId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? postId
        return try await send(method: "POST", path: "/api/posts/\(enc)/react", token: token, body: ["reaction": reaction])
    }

    func addComment(token: String, postId: String, body: String, parentCommentId: String?) async throws -> CreateCommentResponse {
        let enc = postId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? postId
        var payload: [String: Any] = ["body": body]
        if let parent = parentCommentId { payload["parentCommentId"] = parent }
        return try await send(method: "POST", path: "/api/posts/\(enc)/comments", token: token, body: payload)
    }

    func reportPost(token: String, postId: String, reason: String) async throws -> SimpleStatusResponse {
        let enc = postId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? postId
        return try await send(method: "POST", path: "/api/posts/\(enc)/report", token: token, body: ["reason": reason])
    }

    func deletePost(token: String, postId: String) async throws -> SimpleStatusResponse {
        let enc = postId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? postId
        return try await send(method: "DELETE", path: "/api/posts/\(enc)", token: token)
    }

    // MARK: - Cibo & Trusted Reviews
    func getCafes() async throws -> [Cafe] {
        try await send(method: "GET", path: "/cafes")
    }

    func getCafeReviews(token: String?, cafeId: String) async throws -> CafeReviewsResponse {
        let enc = cafeId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? cafeId
        return try await send(method: "GET", path: "/api/cafes/\(enc)/reviews", token: token)
    }

    func upsertCafeReview(token: String, cafeId: String, taste: Double, hygiene: Double, value: Double, comment: String) async throws -> UpsertCafeReviewResponse {
        let enc = cafeId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? cafeId
        return try await send(method: "POST", path: "/api/cafes/\(enc)/reviews", token: token, body: [
            "tasteScore": taste,
            "hygieneScore": hygiene,
            "valueScore": value,
            "comment": comment
        ])
    }

    func deleteCafeReview(token: String, cafeId: String, reviewId: String) async throws -> SimpleStatusResponse {
        let c = cafeId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? cafeId
        let r = reviewId.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? reviewId
        return try await send(method: "DELETE", path: "/api/cafes/\(c)/reviews/\(r)", token: token)
    }

    // MARK: - Shuttle Seat Predictions
    func getShuttlePredictions() async throws -> ShuttlePredictionsResponse {
        try await send(method: "GET", path: "/api/shuttles/predictions")
    }
}

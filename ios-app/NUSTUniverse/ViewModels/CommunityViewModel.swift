import Foundation
import SwiftUI

@MainActor
final class CommunityViewModel: ObservableObject {
    static let nustAllowedBaseDomains: [String] = [
        "nust.edu.pk",
        "seecs.edu.pk", "nbs.edu.pk", "smme.edu.pk", "sada.edu.pk", "scme.edu.pk",
        "nice.edu.pk", "igis.edu.pk", "iese.edu.pk", "scee.edu.pk", "s3h.edu.pk",
        "asab.edu.pk", "sns.edu.pk", "nshs.edu.pk", "sines.edu.pk", "rcms.edu.pk",
        "ceme.edu.pk", "mcs.edu.pk", "pnec.edu.pk", "cae.edu.pk", "mce.edu.pk",
        "nbc.edu.pk", "amc.edu.pk"
    ]

    @Published var session: StoredSession?
    @Published var communities: [CommunityBoard] = CommunityBoard.defaults
    @Published var selectedCommunityId: String = "NUST"
    @Published var sortMode: String = "hot"
    @Published var posts: [CommunityPost] = []
    @Published var isLoadingFeed = false
    @Published var feedError: String?

    @Published var activePostDetail: CommunityPost?
    @Published var activePostComments: [CommunityComment] = []
    @Published var isLoadingDetail = false
    @Published var isSubmitting = false

    @Published var profilePosts: [CommunityPost] = []
    @Published var blockedUsers: [BlockedUser] = []
    @Published var cafeReviewsByCafeId: [String: CafeReviewsResponse] = [:]

    // OTP Flow
    @Published var otpEmail: String = ""
    @Published var otpCodeSent = false
    @Published var otpIsExistingUser = false
    @Published var otpInferredDept = "NUST"
    @Published var otpError: String?
    @Published var otpLoading = false

    @Published var toastMessage: String?

    private let api = APIClient.shared

    init() {
        self.session = KeychainHelper.loadSession()
        if session != null {
            Task {
                await refreshFeed()
                await refreshProfile()
            }
        }
    }

    var isSignedIn: Bool { session != null }

    var isTrustedReviewer: Bool {
        guard let tier = session?.user.trustTier else { return false }
        return tier == "TRUSTED" || tier == "MOD"
    }

    func showToast(_ msg: String) {
        toastMessage = msg
        Task {
            try? await Task.sleep(nanoseconds: 2_600_000_000)
            if toastMessage == msg { toastMessage = nil }
        }
    }

    func isValidNustEmail(_ raw: String) -> Bool {
        let cleaned = raw.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let parts = cleaned.split(separator: "@", omittingEmptySubsequences: false)
        guard parts.count == 2 else { return false }
        let local = String(parts[0])
        let domain = String(parts[1])
        guard !local.isEmpty, !local.contains("+"), !local.contains(" ") else { return false }
        if domain == "ficer.org" { return true }
        return Self.nustAllowedBaseDomains.contains { base in
            domain == base || domain.hasSuffix(".\(base)")
        }
    }

    func resetOtpFlow() {
        otpCodeSent = false
        otpError = nil
        otpLoading = false
    }

    func requestOtp(email: String) async {
        let cleaned = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard isValidNustEmail(cleaned) else {
            otpError = "Only official NUST emails are allowed."
            return
        }
        otpLoading = true
        otpError = nil
        do {
            let resp = try await api.requestOtp(email: cleaned)
            otpEmail = resp.email.isEmpty ? cleaned : resp.email
            otpCodeSent = true
            otpIsExistingUser = resp.isExistingUser
            otpInferredDept = resp.inferredDepartment.isEmpty ? "NUST" : resp.inferredDepartment
            otpLoading = false
        } catch {
            otpLoading = false
            otpError = error.localizedDescription
        }
    }

    func verifyOtp(code: String, handle: String, department: String, acceptedTerms: Bool) async {
        otpLoading = true
        otpError = nil
        do {
            let resp = try await api.verifyOtp(
                email: otpEmail,
                code: code.trimmingCharacters(in: .whitespacesAndNewlines),
                handle: handle.trimmingCharacters(in: .whitespacesAndNewlines),
                department: department,
                acceptedTerms: acceptedTerms
            )
            let stored = StoredSession(token: resp.token, user: resp.user)
            KeychainHelper.saveSession(stored)
            session = stored
            resetOtpFlow()
            showToast("Welcome, u/\(resp.user.handle)")
            await refreshFeed()
            await refreshProfile()
        } catch {
            otpLoading = false
            otpError = error.localizedDescription
        }
    }

    func refreshProfile() async {
        guard let token = session?.token else { return }
        do {
            let bundle = try await api.getMyProfile(token: token)
            let updated = StoredSession(token: token, user: bundle.user)
            KeychainHelper.saveSession(updated)
            session = updated
            profilePosts = bundle.posts
            blockedUsers = bundle.blockedUsers ?? []
        } catch APIError.unauthorized {
            signOutLocal()
        } catch {}
    }

    func updateProfile(bio: String, department: String) async {
        guard let token = session?.token else { return }
        do {
            let user = try await api.updateProfile(token: token, bio: bio, department: department)
            let updated = StoredSession(token: token, user: user)
            KeychainHelper.saveSession(updated)
            session = updated
            showToast("Profile updated.")
        } catch {
            showToast(error.localizedDescription)
        }
    }

    func signOut() async {
        if let token = session?.token {
            _ = try? await api.logout(token: token)
        }
        signOutLocal()
        showToast("Signed out.")
    }

    func deleteAccount() async {
        guard let token = session?.token else { return }
        do {
            _ = try await api.deleteAccount(token: token)
            signOutLocal()
            showToast("Account deleted.")
        } catch {
            showToast(error.localizedDescription)
        }
    }

    private func signOutLocal() {
        KeychainHelper.deleteSession()
        session = nil
        posts = []
        activePostDetail = nil
        activePostComments = []
        profilePosts = []
        blockedUsers = []
        resetOtpFlow()
    }

    // MARK: - Feed
    func selectCommunity(_ id: String) async {
        guard selectedCommunityId != id else { return }
        selectedCommunityId = id
        await refreshFeed()
    }

    func selectSort(_ mode: String) async {
        guard sortMode != mode else { return }
        sortMode = mode
        await refreshFeed()
    }

    func refreshFeed() async {
        guard let token = session?.token else {
            posts = []
            return
        }
        isLoadingFeed = true
        feedError = nil
        do {
            async let boardsTask = try? api.getCommunities()
            async let feedTask = api.getPosts(token: token, communityId: selectedCommunityId, sort: sortMode)
            let (boards, feed) = try await (boardsTask, feedTask)
            if let boards, !boards.isEmpty { communities = boards }
            posts = feed.posts
            isLoadingFeed = false
        } catch APIError.unauthorized {
            signOutLocal()
            isLoadingFeed = false
        } catch {
            isLoadingFeed = false
            feedError = error.localizedDescription
        }
    }

    func loadPostDetail(postId: String) async {
        guard let token = session?.token else { return }
        isLoadingDetail = true
        do {
            let detail = try await api.getPostDetail(token: token, postId: postId)
            activePostDetail = detail.post
            activePostComments = detail.comments
            isLoadingDetail = false
        } catch {
            isLoadingDetail = false
            showToast(error.localizedDescription)
        }
    }

    func createPost(communityId: String, flair: String, title: String, body: String, imageBase64: String?) async -> Bool {
        guard let token = session?.token else { return false }
        isSubmitting = true
        do {
            let resp = try await api.createPost(
                token: token,
                communityId: communityId,
                flair: flair,
                title: title,
                body: body,
                imageBase64: imageBase64
            )
            isSubmitting = false
            showToast(resp.message ?? "Post submitted.")
            await refreshFeed()
            await refreshProfile()
            return true
        } catch {
            isSubmitting = false
            showToast(error.localizedDescription)
            return false
        }
    }

    func react(postId: String, reaction: String) async {
        guard let token = session?.token else { return }
        do {
            let resp = try await api.reactToPost(token: token, postId: postId, reaction: reaction)
            guard let updated = resp.post else { return }
            posts = posts.map { $0.id == updated.id ? updated : $0 }
            profilePosts = profilePosts.map { $0.id == updated.id ? updated : $0 }
            if activePostDetail?.id == updated.id { activePostDetail = updated }
        } catch {
            showToast(error.localizedDescription)
        }
    }

    func addComment(postId: String, body: String, parentCommentId: String?) async -> Bool {
        guard let token = session?.token else { return false }
        isSubmitting = true
        do {
            let resp = try await api.addComment(token: token, postId: postId, body: body, parentCommentId: parentCommentId)
            isSubmitting = false
            if let comment = resp.comment {
                activePostComments.append(comment)
            }
            return true
        } catch {
            isSubmitting = false
            showToast(error.localizedDescription)
            return false
        }
    }

    func reportPost(postId: String, reason: String) async {
        guard let token = session?.token else { return }
        do {
            let resp = try await api.reportPost(token: token, postId: postId, reason: reason)
            if resp.hidden == true {
                posts.removeAll { $0.id == postId }
            }
            showToast(resp.message ?? "Reported.")
        } catch {
            showToast(error.localizedDescription)
        }
    }

    func deletePost(postId: String) async -> Bool {
        guard let token = session?.token else { return false }
        do {
            _ = try await api.deletePost(token: token, postId: postId)
            posts.removeAll { $0.id == postId }
            profilePosts.removeAll { $0.id == postId }
            showToast("Post deleted.")
            return true
        } catch {
            showToast(error.localizedDescription)
            return false
        }
    }

    // MARK: - Block / Unblock
    func blockUser(userId: String, handle: String) async {
        guard let token = session?.token else { return }
        do {
            let resp = try await api.blockUser(token: token, userId: userId)
            blockedUsers = resp.blockedUsers
            posts.removeAll { $0.authorId == userId }
            activePostComments.removeAll { $0.authorId == userId }
            showToast("Blocked u/\(handle)")
        } catch {
            showToast(error.localizedDescription)
        }
    }

    func unblockUser(userId: String) async {
        guard let token = session?.token else { return }
        do {
            let resp = try await api.unblockUser(token: token, userId: userId)
            blockedUsers = resp.blockedUsers
            showToast("Unblocked.")
            await refreshFeed()
        } catch {
            showToast(error.localizedDescription)
        }
    }

    // MARK: - Trusted Cibo Cafe Reviews
    func loadCafeReviews(cafeId: String) async {
        do {
            let resp = try await api.getCafeReviews(token: session?.token, cafeId: cafeId)
            cafeReviewsByCafeId[cafeId] = resp
        } catch {}
    }

    func submitCafeReview(cafeId: String, taste: Double, hygiene: Double, value: Double, comment: String) async -> Bool {
        guard let token = session?.token else { return false }
        isSubmitting = true
        do {
            _ = try await api.upsertCafeReview(token: token, cafeId: cafeId, taste: taste, hygiene: hygiene, value: value, comment: comment)
            isSubmitting = false
            showToast("Review published.")
            await loadCafeReviews(cafeId: cafeId)
            return true
        } catch {
            isSubmitting = false
            showToast(error.localizedDescription)
            return false
        }
    }

    func deleteCafeReview(cafeId: String, reviewId: String) async {
        guard let token = session?.token else { return }
        do {
            _ = try await api.deleteCafeReview(token: token, cafeId: cafeId, reviewId: reviewId)
            showToast("Review deleted.")
            await loadCafeReviews(cafeId: cafeId)
        } catch {
            showToast(error.localizedDescription)
        }
    }
}

import PhotosUI
import SwiftUI
import UIKit

private struct ReactionMeta: Identifiable {
    let id: String
    let icon: String
    let color: Color
    let bg: Color
}

private let kReactions: [ReactionMeta] = [
    .init(id: "UPVOTE", icon: "arrow.up", color: NUTheme.coralFlame, bg: NUTheme.coralBg),
    .init(id: "FIRE", icon: "flame.fill", color: NUTheme.brightMarigold, bg: NUTheme.marigoldBg),
    .init(id: "LAUGH", icon: "face.smiling.fill", color: NUTheme.vividEmerald, bg: NUTheme.emeraldBg),
    .init(id: "HELPFUL", icon: "lightbulb.fill", color: NUTheme.petrolCyan, bg: NUTheme.petrolContainer),
    .init(id: "CARE", icon: "heart.fill", color: NUTheme.electricViolet, bg: NUTheme.violetBg)
]

private let kFlairs = ["Discussion", "Lost & Found", "Rides", "Academics", "Question", "Campus", "Market", "Meme"]

struct FeedView: View {
    @EnvironmentObject private var vm: CommunityViewModel
    let onRequestSignIn: () -> Void

    @State private var showCreateSheet = false
    @State private var reportPostId: String?
    @State private var blockTarget: (id: String, handle: String)?

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                NUHeaderBar()

                if !vm.isSignedIn {
                    // Minimal locked state — lock icon + single button, zero paragraphs
                    VStack(spacing: 18) {
                        ZStack {
                            Circle()
                                .fill(NUTheme.petrolContainer)
                                .frame(width: 74, height: 74)
                            Image(systemName: "lock.fill")
                                .font(.system(size: 30, weight: .semibold))
                                .foregroundColor(NUTheme.petrolCyan)
                        }
                        Button {
                            onRequestSignIn()
                        } label: {
                            Text("Sign in to unlock")
                                .font(.headline.weight(.bold))
                                .foregroundColor(.white)
                                .padding(.horizontal, 24)
                                .padding(.vertical, 13)
                                .background(NUTheme.coralFlame)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(NUTheme.mistTealBg)
                } else {
                    ZStack(alignment: .bottomTrailing) {
                        ScrollView {
                            LazyVStack(spacing: 12) {
                                // Department boards switcher
                                ScrollView(.horizontal, showsIndicators: false) {
                                    HStack(spacing: 8) {
                                        ForEach(vm.communities) { board in
                                            let selected = board.id == vm.selectedCommunityId
                                            let accent = Color(hexString: board.colorHex ?? "#0D5E6E")
                                            Button {
                                                Task { await vm.selectCommunity(board.id) }
                                            } label: {
                                                HStack(spacing: 6) {
                                                    Circle()
                                                        .fill(selected ? .white : accent)
                                                        .frame(width: 7, height: 7)
                                                    Text(board.name)
                                                        .font(.subheadline.weight(selected ? .bold : .semibold))
                                                }
                                                .foregroundColor(selected ? .white : NUTheme.textPrimary)
                                                .padding(.horizontal, 13)
                                                .padding(.vertical, 8)
                                                .background(selected ? accent : .white)
                                                .overlay(
                                                    RoundedRectangle(cornerRadius: 20)
                                                        .stroke(selected ? accent : NUTheme.outline, lineWidth: 1.2)
                                                )
                                                .clipShape(Capsule())
                                            }
                                        }
                                    }
                                    .padding(.horizontal, 14)
                                }

                                // Hot / New / User / Refresh bar
                                HStack {
                                    HStack(spacing: 8) {
                                        SortChip(title: "Hot", icon: "flame.fill", active: vm.sortMode == "hot", color: NUTheme.coralFlame) {
                                            Task { await vm.selectSort("hot") }
                                        }
                                        SortChip(title: "New", icon: "clock.fill", active: vm.sortMode == "new", color: NUTheme.petrolCyan) {
                                            Task { await vm.selectSort("new") }
                                        }
                                    }
                                    Spacer()
                                    if let handle = vm.session?.user.handle {
                                        Text("u/\(handle)")
                                            .font(.caption.weight(.bold))
                                            .foregroundColor(NUTheme.vividEmerald)
                                            .padding(.horizontal, 9)
                                            .padding(.vertical, 5)
                                            .background(NUTheme.emeraldBg)
                                            .clipShape(RoundedRectangle(cornerRadius: 8))
                                    }
                                    Button {
                                        Task { await vm.refreshFeed() }
                                    } label: {
                                        if vm.isLoadingFeed {
                                            ProgressView().frame(width: 34, height: 34)
                                        } else {
                                            Image(systemName: "arrow.clockwise")
                                                .foregroundColor(NUTheme.petrolCyan)
                                                .frame(width: 34, height: 34)
                                                .background(.white)
                                                .clipShape(RoundedRectangle(cornerRadius: 10))
                                                .overlay(RoundedRectangle(cornerRadius: 10).stroke(NUTheme.outline))
                                        }
                                    }
                                }
                                .padding(.horizontal, 14)

                                if vm.posts.isEmpty && !vm.isLoadingFeed {
                                    VStack(spacing: 8) {
                                        Image(systemName: "bubble.left.and.bubble.right")
                                            .font(.largeTitle)
                                            .foregroundColor(NUTheme.textSecondary.opacity(0.5))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .padding(36)
                                    .background(.white)
                                    .clipShape(RoundedRectangle(cornerRadius: 16))
                                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(NUTheme.outline))
                                    .padding(.horizontal, 14)
                                } else {
                                    ForEach(vm.posts) { post in
                                        NavigationLink(value: post.id) {
                                            PostCardView(
                                                post: post,
                                                currentUserId: vm.session?.user.id,
                                                onReact: { key in Task { await vm.react(postId: post.id, reaction: key) } },
                                                onReport: { reportPostId = post.id },
                                                onBlock: {
                                                    if let aid = post.authorId { blockTarget = (aid, post.authorHandle) }
                                                }
                                            )
                                        }
                                        .buttonStyle(.plain)
                                        .padding(.horizontal, 14)
                                    }
                                }
                            }
                            .padding(.top, 12)
                            .padding(.bottom, 86)
                        }
                        .background(NUTheme.mistTealBg)
                        .refreshable { await vm.refreshFeed() }

                        Button {
                            showCreateSheet = true
                        } label: {
                            Image(systemName: "plus")
                                .font(.title2.weight(.bold))
                                .foregroundColor(.white)
                                .frame(width: 56, height: 56)
                                .background(NUTheme.coralFlame)
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                                .shadow(color: .black.opacity(0.2), radius: 6, y: 3)
                        }
                        .padding(16)
                    }
                }
            }
            .navigationBarHidden(true)
            .navigationDestination(for: String.self) { postId in
                PostDetailView(postId: postId)
            }
            .sheet(isPresented: $showCreateSheet) {
                CreatePostSheet()
            }
            .confirmationDialog("Report Post", isPresented: Binding(get: { reportPostId != nil }, set: { if !$0 { reportPostId = nil } })) {
                ForEach(["Harassment / Doxxing", "Spam / Scam", "Academic Dishonesty", "Inappropriate Content"], id: \.self) { reason in
                    Button(reason, role: .destructive) {
                        if let pid = reportPostId {
                            Task { await vm.reportPost(postId: pid, reason: reason) }
                        }
                        reportPostId = nil
                    }
                }
                Button("Cancel", role: .cancel) { reportPostId = nil }
            }
            .alert("Block u/\(blockTarget?.handle ?? "")?", isPresented: Binding(get: { blockTarget != nil }, set: { if !$0 { blockTarget = nil } })) {
                Button("Block", role: .destructive) {
                    if let target = blockTarget {
                        Task { await vm.blockUser(userId: target.id, handle: target.handle) }
                    }
                    blockTarget = nil
                }
                Button("Cancel", role: .cancel) { blockTarget = nil }
            } message: {
                Text("Their posts and comments will be hidden.")
            }
        }
    }
}

private struct SortChip: View {
    let title: String
    let icon: String
    let active: Bool
    let color: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 4) {
                Image(systemName: icon).font(.caption)
                Text(title).font(.caption.weight(active ? .bold : .medium))
            }
            .foregroundColor(active ? color : NUTheme.textSecondary)
            .padding(.horizontal, 10)
            .padding(.vertical, 7)
            .background(active ? color.opacity(0.14) : .white)
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(active ? color : NUTheme.outline))
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
    }
}

struct PostCardView: View {
    let post: CommunityPost
    let currentUserId: String?
    let onReact: (String) -> Void
    let onReport: () -> Void
    let onBlock: () -> Void

    private var canBlock: Bool {
        guard let aid = post.authorId, !aid.isEmpty else { return false }
        return aid != currentUserId && aid != "system_nust_universe"
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            HStack {
                HStack(spacing: 5) {
                    if post.isPinned {
                        Image(systemName: "pin.fill")
                            .font(.caption2)
                            .foregroundColor(NUTheme.coralFlame)
                    }
                    Text(post.communityName)
                        .font(.caption.weight(.heavy))
                        .foregroundColor(NUTheme.petrolCyan)
                    Text("• u/\(post.authorHandle)")
                        .font(.caption)
                        .foregroundColor(NUTheme.textSecondary)
                        .lineLimit(1)
                    if post.authorTrustTier == "MOD" || post.authorTrustTier == "TRUSTED" {
                        Image(systemName: "checkmark.seal.fill")
                            .font(.caption2)
                            .foregroundColor(post.authorTrustTier == "MOD" ? NUTheme.coralFlame : NUTheme.vividEmerald)
                    }
                }
                Spacer()
                Text(formatRelativeTime(ms: post.createdAt))
                    .font(.caption2)
                    .foregroundColor(NUTheme.textSecondary)
            }

            HStack(spacing: 6) {
                Text(post.flair)
                    .font(.caption2.weight(.bold))
                    .foregroundColor(NUTheme.petrolCyan)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 3)
                    .background(NUTheme.petrolContainer)
                    .clipShape(RoundedRectangle(cornerRadius: 6))

                if !post.authorDepartment.isEmpty && post.authorDepartment != "NUST" {
                    Text(post.authorDepartment)
                        .font(.caption2.weight(.semibold))
                        .foregroundColor(NUTheme.textSecondary)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 3)
                        .background(NUTheme.mistTealBg)
                        .clipShape(RoundedRectangle(cornerRadius: 6))
                }
            }

            Text(post.title)
                .font(.headline.weight(.bold))
                .foregroundColor(NUTheme.textPrimary)

            if !post.body.isEmpty {
                Text(post.body)
                    .font(.subheadline)
                    .foregroundColor(NUTheme.textSecondary)
                    .lineLimit(4)
            }

            if let url = URL(string: post.imageUrl), post.imageUrl.hasPrefix("http") {
                AsyncImage(url: url) { phase in
                    if let img = phase.image {
                        img.resizable().scaledToFill()
                    } else {
                        Color.gray.opacity(0.12)
                    }
                }
                .frame(maxWidth: .infinity)
                .frame(height: 190)
                .clipped()
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }

            Divider()

            HStack {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(kReactions) { spec in
                            let count = post.reactionCounts[spec.id] ?? 0
                            let active = post.viewerReaction == spec.id
                            Button { onReact(spec.id) } label: {
                                HStack(spacing: 4) {
                                    Image(systemName: spec.icon)
                                        .font(.caption)
                                    if count > 0 {
                                        Text("\(count)").font(.caption2.weight(.bold))
                                    }
                                }
                                .foregroundColor(active ? spec.color : NUTheme.textSecondary)
                                .padding(.horizontal, 9)
                                .padding(.vertical, 6)
                                .background(active ? spec.bg : NUTheme.mistTealBg)
                                .overlay(Capsule().stroke(active ? spec.color : NUTheme.outline, lineWidth: 1))
                                .clipShape(Capsule())
                            }
                        }
                    }
                }

                HStack(spacing: 8) {
                    HStack(spacing: 4) {
                        Image(systemName: "bubble.right")
                            .font(.caption)
                            .foregroundColor(NUTheme.petrolCyan)
                        Text("\(post.commentCount)")
                            .font(.caption.weight(.bold))
                            .foregroundColor(NUTheme.textPrimary)
                    }
                    .padding(.horizontal, 9)
                    .padding(.vertical, 5)
                    .background(NUTheme.mistTealBg)
                    .clipShape(Capsule())

                    Button(action: onReport) {
                        Image(systemName: "flag")
                            .font(.caption)
                            .foregroundColor(NUTheme.textSecondary)
                    }

                    if canBlock {
                        Button(action: onBlock) {
                            Image(systemName: "nosign")
                                .font(.caption)
                                .foregroundColor(NUTheme.textSecondary)
                        }
                    }
                }
            }
        }
        .padding(14)
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(post.isPinned ? NUTheme.petrolCyan.opacity(0.6) : NUTheme.outline, lineWidth: post.isPinned ? 1.5 : 1)
        )
    }
}

struct PostDetailView: View {
    @EnvironmentObject private var vm: CommunityViewModel
    @Environment(\.dismiss) private var dismiss
    let postId: String

    @State private var commentText = ""
    @State private var replyTo: CommunityComment?
    @State private var showReport = false
    @State private var blockTarget: (id: String, handle: String, isPostAuthor: Bool)?

    var body: some View {
        VStack(spacing: 0) {
            if let post = vm.activePostDetail {
                ScrollView {
                    VStack(alignment: .leading, spacing: 12) {
                        PostCardView(
                            post: post,
                            currentUserId: vm.session?.user.id,
                            onReact: { key in Task { await vm.react(postId: post.id, reaction: key) } },
                            onReport: { showReport = true },
                            onBlock: {
                                if let aid = post.authorId { blockTarget = (aid, post.authorHandle, true) }
                            }
                        )

                        HStack(spacing: 6) {
                            Image(systemName: "bubble.right")
                                .foregroundColor(NUTheme.petrolCyan)
                            Text("\(vm.activePostComments.count)")
                                .font(.subheadline.weight(.bold))
                        }
                        .padding(.horizontal, 4)

                        let topLevel = vm.activePostComments.filter { ($0.parentCommentId ?? "").isEmpty }
                        let repliesByParent = Dictionary(grouping: vm.activePostComments.filter { !($0.parentCommentId ?? "").isEmpty }) { $0.parentCommentId! }

                        ForEach(topLevel) { comment in
                            CommentRowView(
                                comment: comment,
                                isNested: false,
                                currentUserId: vm.session?.user.id,
                                onReply: { replyTo = comment },
                                onBlock: {
                                    if let aid = comment.authorId { blockTarget = (aid, comment.authorHandle, false) }
                                }
                            )
                            ForEach(repliesByParent[comment.id] ?? []) { reply in
                                CommentRowView(
                                    comment: reply,
                                    isNested: true,
                                    currentUserId: vm.session?.user.id,
                                    onReply: { replyTo = comment },
                                    onBlock: {
                                        if let aid = reply.authorId { blockTarget = (aid, reply.authorHandle, false) }
                                    }
                                )
                            }
                        }
                    }
                    .padding(14)
                }
                .background(NUTheme.mistTealBg)

                VStack(spacing: 6) {
                    if let target = replyTo {
                        HStack {
                            Text("Replying to u/\(target.authorHandle)")
                                .font(.caption.weight(.semibold))
                                .foregroundColor(NUTheme.petrolDeep)
                            Spacer()
                            Button { replyTo = nil } label: { Image(systemName: "xmark") }
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(NUTheme.petrolContainer)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                    }
                    HStack(spacing: 8) {
                        TextField("Write a comment…", text: $commentText)
                            .textFieldStyle(.roundedBorder)
                        Button {
                            let body = commentText.trimmingCharacters(in: .whitespacesAndNewlines)
                            guard !body.isEmpty else { return }
                            Task {
                                if await vm.addComment(postId: postId, body: body, parentCommentId: replyTo?.id) {
                                    commentText = ""
                                    replyTo = nil
                                }
                            }
                        } label: {
                            Image(systemName: "paperplane.fill")
                                .foregroundColor(commentText.isEmpty ? .gray : NUTheme.coralFlame)
                        }
                        .disabled(commentText.trimmingCharacters(in: .whitespaces).isEmpty || vm.isSubmitting)
                    }
                }
                .padding(12)
                .background(.white)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(NUTheme.mistTealBg)
            }
        }
        .navigationTitle(vm.activePostDetail?.communityName ?? "")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let post = vm.activePostDetail, post.canDelete {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(role: .destructive) {
                        Task {
                            if await vm.deletePost(postId: post.id) { dismiss() }
                        }
                    } label: {
                        Image(systemName: "trash")
                    }
                }
            }
        }
        .task { await vm.loadPostDetail(postId: postId) }
        .confirmationDialog("Report Post", isPresented: $showReport) {
            ForEach(["Harassment / Doxxing", "Spam / Scam", "Academic Dishonesty", "Inappropriate Content"], id: \.self) { reason in
                Button(reason, role: .destructive) {
                    Task { await vm.reportPost(postId: postId, reason: reason) }
                }
            }
            Button("Cancel", role: .cancel) {}
        }
        .alert("Block u/\(blockTarget?.handle ?? "")?", isPresented: Binding(get: { blockTarget != nil }, set: { if !$0 { blockTarget = nil } })) {
            Button("Block", role: .destructive) {
                if let target = blockTarget {
                    Task {
                        await vm.blockUser(userId: target.id, handle: target.handle)
                        if target.isPostAuthor { dismiss() }
                    }
                }
                blockTarget = nil
            }
            Button("Cancel", role: .cancel) { blockTarget = nil }
        } message: {
            Text("Their posts and comments will be hidden.")
        }
    }
}

private struct CommentRowView: View {
    let comment: CommunityComment
    let isNested: Bool
    let currentUserId: String?
    let onReply: () -> Void
    let onBlock: () -> Void

    private var canBlock: Bool {
        guard let aid = comment.authorId, !aid.isEmpty else { return false }
        return aid != currentUserId && aid != "system_nust_universe"
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text("u/\(comment.authorHandle)")
                    .font(.caption.weight(.bold))
                    .foregroundColor(NUTheme.petrolCyan)
                if !comment.authorDepartment.isEmpty && comment.authorDepartment != "NUST" {
                    Text("• \(comment.authorDepartment)")
                        .font(.caption2)
                        .foregroundColor(NUTheme.textSecondary)
                }
                Spacer()
                Text(formatRelativeTime(ms: comment.createdAt))
                    .font(.caption2)
                    .foregroundColor(NUTheme.textSecondary)
                if !isNested {
                    Button(action: onReply) {
                        Image(systemName: "arrowshape.turn.up.left")
                            .font(.caption)
                    }
                }
                if canBlock {
                    Button(action: onBlock) {
                        Image(systemName: "nosign")
                            .font(.caption)
                            .foregroundColor(NUTheme.textSecondary)
                    }
                }
            }
            Text(comment.body)
                .font(.subheadline)
                .foregroundColor(NUTheme.textPrimary)
        }
        .padding(12)
        .background(isNested ? NUTheme.surface.opacity(0.75) : .white)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .overlay(RoundedRectangle(cornerRadius: 12).stroke(NUTheme.outline))
        .padding(.leading, isNested ? 24 : 0)
    }
}

struct CreatePostSheet: View {
    @EnvironmentObject private var vm: CommunityViewModel
    @Environment(\.dismiss) private var dismiss

    @State private var selectedComm: String = "NUST"
    @State private var selectedFlair: String = "Discussion"
    @State private var title = ""
    @State private var bodyText = ""
    @State private var selectedPhoto: PhotosPickerItem?
    @State private var selectedImageData: Data?

    var body: some View {
        NavigationStack {
            Form {
                if vm.session?.user.trustTier == "NEW" {
                    Section {
                        Text("First 2 posts require quick moderator approval.")
                            .font(.footnote)
                            .foregroundColor(NUTheme.brightMarigold)
                    }
                }
                Section {
                    Picker("Board", selection: $selectedComm) {
                        ForEach(vm.communities) { b in
                            Text(b.name).tag(b.id)
                        }
                    }
                    Picker("Flair", selection: $selectedFlair) {
                        ForEach(kFlairs, id: \.self) { f in
                            Text(f).tag(f)
                        }
                    }
                }
                Section {
                    TextField("Title", text: $title)
                    TextField("Details (optional)", text: $bodyText, axis: .vertical)
                        .lineLimit(3...6)
                }
                Section {
                    PhotosPicker(selection: $selectedPhoto, matching: .images) {
                        Label(selectedImageData == nil ? "Add Photo" : "Change Photo", systemImage: "photo.badge.plus")
                    }
                    if let data = selectedImageData, let uiImage = UIImage(data: data) {
                        Image(uiImage: uiImage)
                            .resizable()
                            .scaledToFill()
                            .frame(height: 150)
                            .clipped()
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                        Button("Remove Photo", role: .destructive) {
                            selectedPhoto = nil
                            selectedImageData = nil
                        }
                    }
                }
            }
            .navigationTitle("New Post")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(vm.session?.user.trustTier == "NEW" ? "Submit" : "Post") {
                        let b64 = selectedImageData.flatMap { data -> String? in
                            guard let img = UIImage(data: data),
                                  let jpg = img.jpegData(compressionQuality: 0.72) else { return nil }
                            return jpg.base64EncodedString()
                        }
                        Task {
                            if await vm.createPost(communityId: selectedComm, flair: selectedFlair, title: title, body: bodyText, imageBase64: b64) {
                                dismiss()
                            }
                        }
                    }
                    .disabled(title.trimmingCharacters(in: .whitespaces).count < 4 || vm.isSubmitting)
                }
            }
            .onAppear { selectedComm = vm.selectedCommunityId }
            .onChange(of: selectedPhoto) { newItem in
                Task {
                    if let data = try? await newItem?.loadTransferable(type: Data.self) {
                        selectedImageData = data
                    }
                }
            }
        }
    }
}

import SwiftUI

struct ProfileView: View {
    @EnvironmentObject private var vm: CommunityViewModel
    @Environment(\.openURL) private var openURL

    @State private var emailInput = ""
    @State private var codeInput = ""
    @State private var handleInput = ""
    @State private var selectedDept = "SMME"
    @State private var acceptedTerms = false

    @State private var showTerms = false
    @State private var showEditProfile = false
    @State private var showDeleteConfirm = false
    @State private var editBio = ""
    @State private var editDept = "SMME"

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                NUHeaderBar()

                ScrollView {
                    VStack(spacing: 14) {
                        if let user = vm.session?.user {
                            signedInHero(user: user)

                            if user.trustTier == "NEW" {
                                VStack(alignment: .leading, spacing: 8) {
                                    HStack {
                                        Image(systemName: "checkmark.shield.fill").foregroundColor(NUTheme.vividEmerald)
                                        Text("\(user.approvedPostsCount)/2 approved posts").font(.subheadline.weight(.bold))
                                    }
                                    ProgressView(value: min(Double(user.approvedPostsCount) / 2.0, 1.0))
                                        .tint(NUTheme.vividEmerald)
                                    Text("Your first 2 posts are reviewed before instant posting unlocks.")
                                        .font(.caption)
                                        .foregroundColor(NUTheme.textSecondary)
                                }
                                .padding(14)
                                .background(.white)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(NUTheme.outline))
                            }

                            if !vm.blockedUsers.isEmpty {
                                VStack(alignment: .leading, spacing: 8) {
                                    Text("Blocked Users").font(.subheadline.weight(.bold))
                                    ForEach(vm.blockedUsers) { b in
                                        HStack {
                                            Text("u/\(b.handle)").font(.subheadline.weight(.semibold))
                                            Spacer()
                                            Button("Unblock") {
                                                Task { await vm.unblockUser(userId: b.id) }
                                            }
                                            .font(.caption.weight(.bold))
                                        }
                                        .padding(10)
                                        .background(NUTheme.mistTealBg)
                                        .clipShape(RoundedRectangle(cornerRadius: 10))
                                    }
                                }
                                .padding(14)
                                .background(.white)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(NUTheme.outline))
                            }
                        } else {
                            otpSignInCard
                        }

                        // Legal & Account Actions (NO external app updater for App Store compliance)
                        VStack(spacing: 10) {
                            HStack(spacing: 8) {
                                Button { showTerms = true } label: {
                                    Label("Terms", systemImage: "doc.text")
                                        .font(.caption.weight(.semibold))
                                        .frame(maxWidth: .infinity)
                                }
                                .buttonStyle(.bordered)

                                Button {
                                    if let u = URL(string: "https://nust.ficer.org/privacy") { openURL(u) }
                                } label: {
                                    Label("Privacy", systemImage: "hand.raised")
                                        .font(.caption.weight(.semibold))
                                        .frame(maxWidth: .infinity)
                                }
                                .buttonStyle(.bordered)

                                Button {
                                    if let u = URL(string: "https://github.com/Abdullahout") { openURL(u) }
                                } label: {
                                    Label("Contact", systemImage: "chevron.left.forwardslash.chevron.right")
                                        .font(.caption.weight(.semibold))
                                        .frame(maxWidth: .infinity)
                                }
                                .buttonStyle(.bordered)
                            }

                            if vm.isSignedIn {
                                HStack(spacing: 10) {
                                    Button {
                                        Task { await vm.signOut() }
                                    } label: {
                                        Label("Sign Out", systemImage: "rectangle.portrait.and.arrow.right")
                                            .frame(maxWidth: .infinity)
                                    }
                                    .buttonStyle(.bordered)

                                    Button(role: .destructive) {
                                        showDeleteConfirm = true
                                    } label: {
                                        Label("Delete", systemImage: "trash")
                                            .frame(maxWidth: .infinity)
                                    }
                                    .buttonStyle(.bordered)
                                }
                            }
                        }
                    }
                    .padding(16)
                }
                .background(NUTheme.mistTealBg)
            }
            .navigationBarHidden(true)
            .sheet(isPresented: $showTerms) {
                TermsSheetView(onAccept: vm.isSignedIn ? nil : { acceptedTerms = true })
            }
            .sheet(isPresented: $showEditProfile) {
                NavigationStack {
                    Form {
                        Section("Bio") {
                            TextField("Bio", text: $editBio, axis: .vertical).lineLimit(2...4)
                        }
                        Section("Department") {
                            Picker("Department", selection: $editDept) {
                                ForEach(vm.communities.filter { $0.id != "NUST" }) { b in
                                    Text(b.id).tag(b.id)
                                }
                            }
                        }
                    }
                    .navigationTitle("Edit Profile")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) { Button("Cancel") { showEditProfile = false } }
                        ToolbarItem(placement: .confirmationAction) {
                            Button("Save") {
                                Task {
                                    await vm.updateProfile(bio: editBio, department: editDept)
                                    showEditProfile = false
                                }
                            }
                        }
                    }
                }
            }
            .alert("Delete Account?", isPresented: $showDeleteConfirm) {
                Button("Delete", role: .destructive) {
                    Task { await vm.deleteAccount() }
                }
                Button("Cancel", role: .cancel) {}
            } message: {
                Text("This permanently deletes your profile and signs you out.")
            }
        }
    }

    private func signedInHero(user: StudentUser) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                Text(String(user.handle.prefix(2)).uppercased())
                    .font(.title3.weight(.heavy))
                    .foregroundColor(.white)
                    .frame(width: 56, height: 56)
                    .background(NUTheme.coralFlame)
                    .clipShape(Circle())

                VStack(alignment: .leading, spacing: 3) {
                    HStack(spacing: 5) {
                        Text("u/\(user.handle)")
                            .font(.title3.weight(.heavy))
                            .foregroundColor(.white)
                        if user.trustTier == "TRUSTED" || user.trustTier == "MOD" {
                            Image(systemName: "checkmark.seal.fill")
                                .foregroundColor(user.trustTier == "MOD" ? NUTheme.coralFlame : .green)
                        }
                    }
                    Text(user.emailMasked)
                        .font(.caption2)
                        .foregroundColor(.white.opacity(0.85))
                    Text(user.batch.isEmpty ? "c/\(user.department)" : "c/\(user.department) • \(user.batch)")
                        .font(.caption2.weight(.bold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(.white.opacity(0.22))
                        .clipShape(RoundedRectangle(cornerRadius: 6))
                }
                Spacer()
                Button {
                    editBio = user.bio
                    editDept = user.department == "NUST" ? "SMME" : user.department
                    showEditProfile = true
                } label: {
                    Image(systemName: "pencil")
                        .foregroundColor(.white)
                        .frame(width: 36, height: 36)
                        .background(.white.opacity(0.2))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            }

            if !user.bio.isEmpty {
                Text(user.bio).font(.subheadline).foregroundColor(.white.opacity(0.92))
            }

            HStack(spacing: 8) {
                StatTile(value: user.postsCount, label: "Posts")
                StatTile(value: user.commentsCount, label: "Comments")
                StatTile(value: user.reactionsReceived, label: "Reacts")
            }
        }
        .padding(16)
        .background(NUTheme.headerGradient)
        .clipShape(RoundedRectangle(cornerRadius: 18))
    }

    private var otpSignInCard: some View {
        VStack(spacing: 0) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("NUST Sign In")
                        .font(.title3.weight(.heavy))
                        .foregroundColor(.white)
                    Text("Official NUST email required")
                        .font(.caption)
                        .foregroundColor(.white.opacity(0.85))
                }
                Spacer()
                Text("NUST")
                    .font(.caption.weight(.bold))
                    .foregroundColor(.white)
                    .padding(.horizontal, 9)
                    .padding(.vertical, 4)
                    .background(.white.opacity(0.2))
                    .clipShape(RoundedRectangle(cornerRadius: 6))
            }
            .padding(16)
            .background(NUTheme.headerGradient)

            VStack(alignment: .leading, spacing: 12) {
                if !vm.otpCodeSent {
                    TextField("name@student.nust.edu.pk", text: $emailInput)
                        .keyboardType(.emailAddress)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .padding(12)
                        .background(NUTheme.mistTealBg)
                        .clipShape(RoundedRectangle(cornerRadius: 10))

                    Text("We'll email you a 6-digit login code — no password needed.")
                        .font(.caption)
                        .foregroundColor(NUTheme.textSecondary)

                    if let err = vm.otpError {
                        Text(err).font(.caption).foregroundColor(NUTheme.roseBerry)
                    }

                    Button {
                        Task { await vm.requestOtp(email: emailInput) }
                    } label: {
                        HStack {
                            if vm.otpLoading { ProgressView().tint(.white) }
                            Text("Send Code").font(.headline.weight(.bold))
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                        .foregroundColor(.white)
                        .background(NUTheme.coralFlame)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                    .disabled(emailInput.trimmingCharacters(in: .whitespaces).isEmpty || vm.otpLoading)
                } else {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Code sent to \(vm.otpEmail)").font(.caption.weight(.bold)).foregroundColor(NUTheme.vividEmerald)
                        Text("Check Spam/Junk if it takes a moment.").font(.caption2).foregroundColor(NUTheme.textSecondary)
                    }
                    .padding(10)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(NUTheme.emeraldBg)
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                    TextField("6-Digit Code", text: $codeInput)
                        .keyboardType(.numberPad)
                        .padding(12)
                        .background(NUTheme.mistTealBg)
                        .clipShape(RoundedRectangle(cornerRadius: 10))

                    if !vm.otpIsExistingUser {
                        TextField("Choose username (e.g. mech_owl)", text: $handleInput)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                            .padding(12)
                            .background(NUTheme.mistTealBg)
                            .clipShape(RoundedRectangle(cornerRadius: 10))

                        Picker("Department", selection: $selectedDept) {
                            ForEach(vm.communities.filter { $0.id != "NUST" }) { b in
                                Text(b.id).tag(b.id)
                            }
                        }
                        .pickerStyle(.menu)
                        .onAppear {
                            if vm.otpInferredDept != "NUST" { selectedDept = vm.otpInferredDept }
                        }

                        Toggle(isOn: $acceptedTerms) {
                            Button("I agree to the Terms & Conditions") { showTerms = true }
                                .font(.caption.weight(.semibold))
                        }
                    }

                    if let err = vm.otpError {
                        Text(err).font(.caption).foregroundColor(NUTheme.roseBerry)
                    }

                    Button {
                        Task {
                            await vm.verifyOtp(
                                code: codeInput,
                                handle: handleInput,
                                department: selectedDept,
                                acceptedTerms: vm.otpIsExistingUser || acceptedTerms
                            )
                        }
                    } label: {
                        HStack {
                            if vm.otpLoading { ProgressView().tint(.white) }
                            Text(vm.otpIsExistingUser ? "Sign In" : "Create Account").font(.headline.weight(.bold))
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                        .foregroundColor(.white)
                        .background(NUTheme.vividEmerald)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                    .disabled(codeInput.count != 6 || vm.otpLoading || (!vm.otpIsExistingUser && (handleInput.count < 3 || !acceptedTerms)))

                    HStack {
                        Button("Change Email") { vm.resetOtpFlow() }.font(.caption)
                        Spacer()
                        Button("Resend Code") { Task { await vm.requestOtp(email: vm.otpEmail) } }.font(.caption)
                    }
                }
            }
            .padding(16)
        }
        .background(.white)
        .clipShape(RoundedRectangle(cornerRadius: 18))
        .overlay(RoundedRectangle(cornerRadius: 18).stroke(NUTheme.outline))
    }
}

private struct StatTile: View {
    let value: Int
    let label: String
    var body: some View {
        VStack(spacing: 2) {
            Text("\(value)").font(.headline.weight(.heavy)).foregroundColor(.white)
            Text(label).font(.caption2).foregroundColor(.white.opacity(0.85))
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
        .background(.white.opacity(0.16))
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }
}

private struct TermsSheetView: View {
    @Environment(\.dismiss) private var dismiss
    let onAccept: (() -> Void)?

    private let sections: [(String, String)] = [
        ("1. Independent Platform", "NUST Universe is an independent, unofficial app and is not affiliated with or endorsed by NUST."),
        ("2. NUST Eligibility", "Community access is limited to NUST students and faculty using official NUST emails. One account per user."),
        ("3. Conduct & Safety", "No harassment, doxxing, defamation, NSFW, illegal content, exam leaks, or spam. Users can report posts and block any user."),
        ("4. Moderation & Blocking", "New accounts' first 2 posts undergo human review. Posts with 3 unique reports are hidden pending review."),
        ("5. No Warranties", "Provided AS IS. Shuttle positions, seat estimates, and cafe menus are informational snapshots."),
        ("6. Privacy & Deletion", "NUST emails are used solely for passwordless OTP and moderation. Delete your account anytime in Profile or at https://nust.ficer.org/delete-account. Privacy Policy: https://nust.ficer.org/privacy."),
        ("7. Liability Waiver", "To the fullest extent permitted by law, the developer and moderators disclaim all liability for user content, inaccuracies, or offline interactions.")
    ]

    var body: some View {
        NavigationStack {
            List(sections, id: \.0) { title, body in
                VStack(alignment: .leading, spacing: 4) {
                    Text(title).font(.subheadline.weight(.bold)).foregroundColor(NUTheme.petrolCyan)
                    Text(body).font(.caption).foregroundColor(NUTheme.textPrimary)
                }
                .padding(.vertical, 4)
            }
            .navigationTitle("Terms & Liability Waiver")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(onAccept != nil ? "I Agree" : "Close") {
                        onAccept?()
                        dismiss()
                    }
                }
            }
        }
    }
}

package com.example.ui.community

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class TermsSection(val heading: String, val body: String)

private val NUST_TERMS_SECTIONS = listOf(
    TermsSection(
        "1. Independent, Unofficial Platform (No NUST Affiliation)",
        "NUST Universe is an independent, student-created software project. It is NOT affiliated with, endorsed by, sponsored by, authorized by, or officially connected to the National University of Sciences and Technology (NUST), its administration, Transport Office, Student Affairs, or any NUST school or cafeteria. All university, school, and cafe names are used strictly for geographic and informational identification."
    ),
    TermsSection(
        "2. Strict NUST Eligibility & One Account Per User",
        "Community access is strictly limited to NUST students and faculty using their own official NUST email address (e.g., @student.nust.edu.pk, @nust.edu.pk, or official NUST school domains). Non-NUST emails are excluded. Each user may hold only one account. Sharing OTP codes, selling/transferring accounts, creating duplicate accounts, or impersonating another person or official results in immediate permanent suspension."
    ),
    TermsSection(
        "3. User-Generated Content & Prohibited Conduct",
        "You are 100% solely responsible for every post, photo, comment, reaction, username, or report you submit. Strictly prohibited content includes: (a) harassment, bullying, stalking, or doxxing (leaking phone numbers, hostel room numbers, or non-consensual photos); (b) defamation or unverified allegations against individuals, faculty, societies, or businesses; (c) explicit/NSFW, violent, hateful, sectarian, political agitation, drugs/weapons, or any material violating Pakistani law including PECA 2016; (d) academic dishonesty, leaked exam papers, or paid assignment solicitation; and (e) spam, scams, phishing, scraping, or server abuse."
    ),
    TermsSection(
        "4. Moderation, Content Removal & Permanent Bans",
        "Posts and comments may undergo pre-moderation (new accounts' first 2 posts), automated keyword filtering, community-report auto-hiding (3+ unique student reports), and moderator review. Moderation is best-effort and does NOT constitute endorsement or assumption of responsibility by the developer. The developer reserves the unilateral right to reject, hide, delete content, downgrade trust tiers, or permanently ban any account without prior notice."
    ),
    TermsSection(
        "5. No Warranties — Shuttles, AI Seat Estimates, Menus & Meetups",
        "The App is provided strictly \"AS IS\" and \"AS AVAILABLE\" without warranties of any kind. Shuttle locations rely on external third-party feeds and experimental AI estimates—never rely on them for exams, deadlines, or emergencies. Cibo cafeteria menus and PKR prices are informational snapshots that may change without notice; the developer is not responsible for pricing errors, hygiene, or allergens. Any offline meetup, carpool, buy/sell exchange, or Lost & Found handover arranged via the App is strictly at your own personal risk."
    ),
    TermsSection(
        "6. Privacy, Blocking & Account Deletion",
        "Your official NUST email is used exclusively for passwordless OTP sign-in, 1-account-per-user enforcement, department tagging, and ban enforcement—it is never displayed publicly. You may block any user to immediately hide their posts and comments, or permanently delete your account anytime inside Profile (or at https://nust.ficer.org/delete-account). Full privacy details are published at https://nust.ficer.org/privacy."
    ),
    TermsSection(
        "7. Maximum Waiver of Legal Liability & Indemnification",
        "To the fullest extent permitted by applicable law, the developer, contributors, and volunteer moderators disclaim and waive all legal liability for any direct, indirect, incidental, special, consequential, punitive, reputational, emotional, physical, or financial damages arising from: (a) use or inability to use the App; (b) any post, comment, image, or conduct of any user; (c) inaccurate shuttle telemetry, seat predictions, or cafe prices; (d) server downtime, unauthorized access, or data loss; or (e) offline interactions or transactions between users. You agree to fully indemnify and hold harmless the developer and moderators against any claims, complaints, disciplinary actions, damages, legal fees, or liabilities arising from your content or breach of these Terms."
    ),
    TermsSection(
        "8. Updates & Governing Law",
        "These Terms may be updated at any time; continued use constitutes acceptance. These Terms are governed by the laws of the Islamic Republic of Pakistan, with disputes subject to the courts of Islamabad."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndConditionsSheet(
    onDismiss: () -> Unit,
    onAccept: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Terms & Liability Waiver",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close terms")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NUST_TERMS_SECTIONS.forEach { section ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            Button(
                onClick = {
                    onAccept?.invoke()
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (onAccept != null) "I Agree" else "Close",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

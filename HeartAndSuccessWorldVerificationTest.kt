package com.example

import com.example.data.model.CompetitionSubmission
import com.example.data.model.CompetitionVote
import com.example.data.model.LiteraryCompetition
import com.example.data.model.LiteraryMission
import com.example.data.model.MissionActionType
import com.example.data.model.MoodType
import com.example.data.model.TreeStage
import com.example.data.model.User
import com.example.data.model.WorldVisualTheme
import com.example.data.model.Writing
import com.example.data.repository.HeartAndSuccessManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HeartAndSuccessWorldVerificationTest {

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "app/build.gradle.kts").exists()) cwd else cwd.parentFile ?: cwd
    }

    @Test
    fun `verify target version 1_2_29_plus_31 and package identity`() {
        assertEquals("com.sahityericcheghuri.app", BuildConfig.APPLICATION_ID)
        assertEquals(57, BuildConfig.VERSION_CODE)
        assertEquals("1.2.54", BuildConfig.VERSION_NAME)

        val root = resolveProjectRoot()
        val gradleSource = File(root, "app/build.gradle.kts").readText()
        assertTrue(gradleSource.contains("versionCode = 57") && gradleSource.contains("versionName = \"1.2.54\""))
    }

    @Test
    fun `C1 mood post office filters existing writings and keeps mood notes strictly private`() {
        val manager = HeartAndSuccessManager(prefs = null)
        val userA = User(id = "user_alpha", email = "alpha@example.com", name = "আলফা")
        val userB = User(id = "user_beta", email = "beta@example.com", name = "বিটা")

        val sampleWritings = listOf(
            Writing(
                id = "w_love_1",
                title = "ভালোবাসার নীল প্রহর",
                category = "প্রেম",
                content = "হৃদয়ের গভীর টানে ভালোবাসা জাগে।",
                authorName = "কবি ক",
                status = Writing.STATUS_APPROVED
            )
        )

        val loveItems = manager.getLiteratureForMood(MoodType.LOVE, sampleWritings, emptyList())
        assertTrue(loveItems.any { it.title == "ভালোবাসার নীল প্রহর" })

        // Save private mood note for User A
        val noteRes = manager.savePrivateMoodNote(userA, MoodType.LOVE, "আজ মন খুব ভালো আছে", "ভালোবাসার নীল প্রহর")
        assertTrue(noteRes.isSuccess)
        assertTrue(noteRes.getOrNull()?.isPrivate == true)

        // Switch to User B -> User B must not see User A's private mood notes
        manager.syncForUser(userB)
        assertTrue(manager.privateMoodNotes.value.isEmpty())

        // Switch back to User A -> User A sees their note
        manager.syncForUser(userA)
        assertEquals(1, manager.privateMoodNotes.value.size)
    }

    @Test
    fun `C2 private literary diary enforces strict owner isolation and never auto-copies drafts`() {
        val manager = HeartAndSuccessManager(prefs = null)
        val owner = User(id = "writer_owner", email = "owner@example.com", name = "মালিক লেখক")
        val otherUser = User(id = "other_reader", email = "other@example.com", name = "অন্য পাঠক")

        // Initially empty (never auto-copied from drafts/submissions)
        manager.syncForUser(owner)
        assertTrue(manager.privateDiaryEntries.value.isEmpty())

        val saveRes = manager.savePrivateDiaryEntry(
            user = owner,
            title = "অসমাপ্ত শরতের কবিতা",
            content = "মেঘের কিনারে রোদ্দুর হাসে, নীরবে ডায়েরির পাতা ভরে ওঠে।",
            category = "অসমাপ্ত কবিতা",
            moodId = MoodType.HOPE.id,
            isPinned = true
        )
        assertTrue(saveRes.isSuccess)
        val entry = saveRes.getOrNull()!!
        assertTrue(entry.isPrivate)
        assertTrue(entry.canBeAccessedBy(owner.id))
        assertFalse(entry.canBeAccessedBy(otherUser.id))
        assertFalse(entry.canBeAccessedBy(null))

        // Other user cannot view or delete owner's diary entry
        assertTrue(manager.getPrivateDiaryEntriesForUser(otherUser).isEmpty())
        assertFalse(manager.deletePrivateDiaryEntry(otherUser, entry.id))
        assertEquals(1, manager.getPrivateDiaryEntriesForUser(owner).size)
    }

    @Test
    fun `C3 letter to future self stays locked before target date and unlocks on or after target date`() {
        val manager = HeartAndSuccessManager(prefs = null)
        val user = User(id = "time_user", email = "time@example.com", name = "সময়ের পথিক")
        val otherUser = User(id = "intruder", email = "intruder@example.com", name = "অন্যজন")

        // Past/today date must be rejected when creating a future letter
        val invalidRes = manager.saveFutureLetter(
            user = user,
            title = "পুরোনো তারিখ",
            body = "এটি গ্রহণযোগ্য নয়",
            unlockDateStr = "2026-10-24",
            todayDateStr = "2026-10-24"
        )
        assertTrue(invalidRes.isFailure)

        // Valid future date
        val validRes = manager.saveFutureLetter(
            user = user,
            title = "আগামী বছরের আমি",
            body = "আশা করি তুমি তোমার সাহিত্যচর্চা চালিয়ে যাচ্ছো।",
            unlockDateStr = "2027-01-01",
            todayDateStr = "2026-10-24"
        )
        assertTrue(validRes.isSuccess)
        val letter = validRes.getOrNull()!!

        // Locked before 2027-01-01
        val lockedRead = manager.readFutureLetterIfUnlocked(user, letter.id, todayDateStr = "2026-12-31")
        assertTrue(lockedRead.isFailure)

        // Other user cannot read even after unlock date
        val intruderRead = manager.readFutureLetterIfUnlocked(otherUser, letter.id, todayDateStr = "2027-01-02")
        assertTrue(intruderRead.isFailure)

        // Owner can read on or after 2027-01-01
        val unlockedRead = manager.readFutureLetterIfUnlocked(user, letter.id, todayDateStr = "2027-01-01")
        assertTrue(unlockedRead.isSuccess)
        assertNotNull(unlockedRead.getOrNull()?.firstOpenedAt)
    }

    @Test
    fun `D1 and D2 literary tree anti-spam and mission reward idempotency prevent duplicate points`() {
        val manager = HeartAndSuccessManager(prefs = null)
        val user = User(id = "mission_user", email = "mission@example.com", name = "পাঠক")
        manager.syncForUser(user)

        val initialPoints = manager.treeProgress.value.totalPoints

        // First read of poem_1 awards action points
        val firstAward = manager.recordActionProgress(
            user = user,
            actionType = MissionActionType.READ_POEM,
            uniqueTargetId = "poem_1",
            todayDateStr = "2026-10-24",
            weekStr = "2026-W43"
        )
        assertTrue(firstAward)
        val afterFirstRead = manager.treeProgress.value.totalPoints
        assertTrue(afterFirstRead > initialPoints)

        // Repeating the exact same poem_1 on the same day does NOT award duplicate points
        val duplicateAward = manager.recordActionProgress(
            user = user,
            actionType = MissionActionType.READ_POEM,
            uniqueTargetId = "poem_1",
            todayDateStr = "2026-10-24",
            weekStr = "2026-W43"
        )
        assertFalse(duplicateAward)
        assertEquals(afterFirstRead, manager.treeProgress.value.totalPoints)

        // Claim daily_read_poem mission once -> succeeds
        val poemMission = LiteraryMission.getStandardMissions().first { it.id == "daily_read_poem" }
        val firstClaim = manager.claimMissionReward(
            user = user,
            mission = poemMission,
            todayDateStr = "2026-10-24",
            weekStr = "2026-W43"
        )
        assertTrue(firstClaim.isSuccess)

        // Claiming the same mission again on the same day -> rejected
        val secondClaim = manager.claimMissionReward(
            user = user,
            mission = poemMission,
            todayDateStr = "2026-10-24",
            weekStr = "2026-W43"
        )
        assertTrue(secondClaim.isFailure)
    }

    @Test
    fun `D3 and D4 competition submission and deterministic single vote prevent duplicate voting`() = runBlocking {
        val manager = HeartAndSuccessManager(prefs = null)
        val author = User(id = "author_1", email = "author1@example.com", name = "লেখক ১")
        val voter = User(id = "voter_1", email = "voter1@example.com", name = "পাঠক ভোটার")
        val admin = User(id = "admin_1", email = "baborhossain225@gmail.com", name = "অ্যাডমিন", role = User.ROLE_ADMIN, isSuperAdmin = true)

        val comp = LiteraryCompetition.getDefaultCompetitions().first()

        // Author submits entry -> starts as PENDING for regular user
        val subRes = manager.submitToCompetition(
            user = author,
            competition = comp,
            title = "শরতের নতুন ভোর",
            category = "কবিতা",
            content = "শরতের নীল আকাশে সাদা মেঘের ভেলা ভাসে, আমাদের প্রাণের বাংলায় কবিতার আলো হাসে।",
            todayDateStr = "2026-10-24"
        )
        assertTrue(subRes.isSuccess)
        val submission = subRes.getOrNull()!!
        assertEquals(CompetitionSubmission.STATUS_PENDING, submission.status)

        // Voting before admin approval is rejected
        val prematureVote = manager.voteForSubmission(voter, submission.id)
        assertTrue(prematureVote.isFailure)

        // Admin approves the submission
        val approveRes = manager.updateSubmissionStatusByAdmin(
            adminUser = admin,
            submissionId = submission.id,
            newStatus = CompetitionSubmission.STATUS_APPROVED
        )
        assertTrue(approveRes.isSuccess)

        // Author cannot vote on their own submission
        val selfVote = manager.voteForSubmission(author, submission.id)
        assertTrue(selfVote.isFailure)

        // Voter casts first vote -> succeeds
        val firstVote = manager.voteForSubmission(voter, submission.id)
        assertTrue(firstVote.isSuccess)
        assertEquals(1, firstVote.getOrNull()?.voteCount)

        // Voter tries to vote a second time on the same submission -> rejected
        val secondVote = manager.voteForSubmission(voter, submission.id)
        assertTrue(secondVote.isFailure)
        assertEquals(
            "comp_sharad_kabyo_2026_${submission.id}_voter_1",
            CompetitionVote.buildVoteId(comp.id, submission.id, voter.id)
        )
    }

    @Test
    fun `F premium extras reuse existing User membership entitlement without new paywall`() {
        val manager = HeartAndSuccessManager(prefs = null)
        val now = 1_750_000_000_000L

        val freeUser = User(
            id = "free_u",
            email = "free@example.com",
            name = "সাধারণ পাঠক",
            membershipStatus = "none",
            membershipExpiresAt = 0L
        )
        val activeMember = User(
            id = "paid_u",
            email = "member@example.com",
            name = "সক্রিয় সদস্য",
            isVerifiedMember = true,
            membershipStatus = "active",
            membershipExpiresAt = now + 86_400_000L
        )

        assertFalse(manager.isPremiumMemberOrAdmin(freeUser, now))
        assertTrue(manager.isPremiumMemberOrAdmin(activeMember, now))

        // Free user cannot select premium theme
        val freeThemeAttempt = manager.selectVisualTheme(freeUser, WorldVisualTheme.GOLDEN_TWILIGHT_PREMIUM, nowMillis = now)
        assertTrue(freeThemeAttempt.isFailure)

        // Active member can select premium theme
        val memberThemeAttempt = manager.selectVisualTheme(activeMember, WorldVisualTheme.GOLDEN_TWILIGHT_PREMIUM, nowMillis = now)
        assertTrue(memberThemeAttempt.isSuccess)
        assertEquals(TreeStage.RAINBOW_STAR_TREE, TreeStage.forPoints(520))
    }
}

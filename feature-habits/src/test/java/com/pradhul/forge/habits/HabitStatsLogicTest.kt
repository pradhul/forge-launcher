package com.pradhul.forge.habits

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class HabitStatsLogicTest {
    private val ist = TimeZone.getTimeZone("Asia/Kolkata")

    private fun habit(
        id: String,
        createdOn: String,
        deletedOn: String? = null,
        order: Int = 0,
        name: String = id,
        emoji: String = "💧"
    ) = Habit(id, name, emoji, order, createdOn, deletedOn)

    @Test
    fun weekPagesAreFourMondayWeeksTruncatedAtToday() {
        val snap = HabitSnapshot(listOf(habit("w", "2026-10-01")))
        val pages = HabitLogic.weekPages(snap, "2026-11-18", ist, Locale.US)
        assertThat(pages).hasSize(4)
        assertThat(pages.map { it.weeksAgo }).containsExactly(0, 1, 2, 3).inOrder()
        assertThat(pages[0].headline).isEqualTo("This week · 16–18 Nov")
        assertThat(pages[1].headline).isEqualTo("Last week · 9–15 Nov")
        assertThat(pages[2].headline).isEqualTo("2 weeks ago · 2–8 Nov")
        assertThat(pages[3].headline).isEqualTo("3 weeks ago · 26 Oct – 1 Nov")
        assertThat(HabitLogic.mondayOf("2026-11-18", ist)).isEqualTo("2026-11-16")
        assertThat(pages[0].rangeLabel).isEqualTo("16–18 Nov")
        assertThat(pages[1].rangeLabel).isEqualTo("9–15 Nov")
    }

    @Test
    fun weekPercentComparesToTheWeekBeforeThatPage() {
        val h = habit("w", "2026-10-01")
        val checks = HashSet<HabitCheck>()
        // 3 weeks ago Mon 26 Oct – Sun 1 Nov: 2/7
        listOf("2026-10-26", "2026-10-28").forEach { checks += HabitCheck("w", it) }
        // 2 weeks ago Mon 2 – Sun 8 Nov: 4/7 ~57%
        listOf("2026-11-02", "2026-11-03", "2026-11-05", "2026-11-07").forEach { checks += HabitCheck("w", it) }
        // last week Mon 9 – Sun 15: 7/7 = 100%
        HabitLogic.daysInclusive("2026-11-09", "2026-11-15", ist).forEach { checks += HabitCheck("w", it) }
        // this week Mon 16–18: 2/3 ~67%
        listOf("2026-11-16", "2026-11-18").forEach { checks += HabitCheck("w", it) }
        val snap = HabitSnapshot(listOf(h), checks)
        val pages = HabitLogic.weekPages(snap, "2026-11-18", ist, Locale.US)
        assertThat(pages[0].percent).isEqualTo(67)
        assertThat(pages[0].lastPercent).isEqualTo(100)
        assertThat(pages[0].points).isEqualTo(-33)
        assertThat(pages[0].comparisonLabel).isEqualTo("vs 100% last week")
        assertThat(pages[1].percent).isEqualTo(100)
        assertThat(pages[1].lastPercent).isEqualTo(57)
        assertThat(pages[1].points).isEqualTo(43)
        assertThat(pages[1].comparisonLabel).isEqualTo("vs 57% previous week")
        assertThat(pages[2].percent).isEqualTo(57)
        assertThat(pages[2].lastPercent).isEqualTo(29)
        assertThat(pages[3].percent).isEqualTo(29)
        assertThat(pages[0].currentStreak).isEqualTo(pages[3].currentStreak)
        assertThat(pages[0].bestStreak).isEqualTo(pages[3].bestStreak)
    }

    @Test
    fun monthPerDayDoneCounts() {
        val a = habit("a", "2026-11-01", order = 0)
        val b = habit("b", "2026-11-10", order = 1)
        val checks = setOf(
            HabitCheck("a", "2026-11-01"),
            HabitCheck("a", "2026-11-10"),
            HabitCheck("b", "2026-11-10"),
            HabitCheck("a", "2026-11-18")
        )
        val snap = HabitSnapshot(listOf(a, b), checks)
        val month = HabitLogic.monthStats(snap, "2026-11-18", ist, Locale.US)
        assertThat(month.days[0].done).isEqualTo(1) // 1 Nov, only a exists
        assertThat(month.days[0].existing).isEqualTo(1)
        assertThat(month.days[8].done).isEqualTo(0) // 9 Nov
        assertThat(month.days[9].done).isEqualTo(2) // 10 Nov both done
        assertThat(month.days[9].existing).isEqualTo(2)
        assertThat(month.days[17].today).isTrue()
        assertThat(month.days[17].done).isEqualTo(1)
        assertThat(month.days[18].future).isTrue()
        assertThat(month.days[18].done).isEqualTo(0)
        assertThat(month.habitScale).isEqualTo(2)
        assertThat(HabitLogic.monthAxisDays(30)).containsExactly(1, 5, 10, 15, 20, 25, 30).inOrder()
        assertThat(HabitLogic.monthAxisDays(28)).containsExactly(1, 5, 10, 15, 20, 25, 28).inOrder()
    }

    @Test
    fun monthHabitTotalsHonorCreationAndDeletion() {
        val late = habit("late", "2026-11-10", name = "Night walk")
        val gone = habit("gone", "2026-11-01", deletedOn = "2026-11-13", name = "No sugar")
        val early = habit("early", "2026-10-01", name = "Water")
        val checks = HashSet<HabitCheck>()
        HabitLogic.daysInclusive("2026-11-01", "2026-11-18", ist).forEach { date ->
            checks += HabitCheck("early", date)
        }
        listOf("2026-11-10", "2026-11-11", "2026-11-12").forEach { checks += HabitCheck("late", it) }
        listOf("2026-11-01", "2026-11-12").forEach { checks += HabitCheck("gone", it) }
        val snap = HabitSnapshot(listOf(early, late, gone), checks)
        val month = HabitLogic.monthStats(snap, "2026-11-18", ist, Locale.US)
        assertThat(month.byHabit.map { it.id }).containsExactly("early", "late").inOrder()
        val water = month.byHabit.first { it.id == "early" }
        assertThat(water.total).isEqualTo(18)
        assertThat(water.done).isEqualTo(18)
        val night = month.byHabit.first { it.id == "late" }
        assertThat(night.total).isEqualTo(9) // 10–18 Nov
        assertThat(night.done).isEqualTo(3)
        val deleted = HabitLogic.monthHabitStat(snap, gone, "2026-11-01", "2026-11-18", ist)
        assertThat(deleted.total).isEqualTo(12) // 1–12 Nov (deletedOn 13)
        assertThat(deleted.done).isEqualTo(2)
    }
}

package com.nedab.quizbit.ui

import com.nedab.quizbit.R

/**
 * A badge (achievement) shown in the settings screen. Badges are **derived** from the
 * global stats (set count, total answers, streak, mastered sets) – nothing is stored,
 * so a badge can never get out of sync with the data. Pure function -> unit-testable.
 */
data class BadgeItem(
    val id: String,
    val titleRes: Int,
    val descRes: Int,
    val iconRes: Int,
    val earned: Boolean,
)

/** Global stats the badges are computed from. */
data class BadgeStats(
    val setCount: Int = 0,
    val totalAnswered: Int = 0,
    val streak: Int = 0,
    val masteredSets: Int = 0,
)

/**
 * Computes all badges with their earned state from [stats]. Order = display order.
 * Keep thresholds in one place so they are easy to tweak.
 */
fun computeBadges(stats: BadgeStats): List<BadgeItem> = listOf(
    BadgeItem(
        id = "first_set",
        titleRes = R.string.badge_first_set,
        descRes = R.string.badge_first_set_desc,
        iconRes = R.drawable.ic_rocket,
        earned = stats.setCount >= 1,
    ),
    BadgeItem(
        id = "streak_7",
        titleRes = R.string.badge_streak7,
        descRes = R.string.badge_streak7_desc,
        iconRes = R.drawable.ic_flame,
        earned = stats.streak >= 7,
    ),
    BadgeItem(
        id = "answers_100",
        titleRes = R.string.badge_100,
        descRes = R.string.badge_100_desc,
        iconRes = R.drawable.ic_star,
        earned = stats.totalAnswered >= 100,
    ),
    BadgeItem(
        id = "master_set",
        titleRes = R.string.badge_master,
        descRes = R.string.badge_master_desc,
        iconRes = R.drawable.ic_trophy,
        earned = stats.masteredSets >= 1,
    ),
    BadgeItem(
        id = "collector_5",
        titleRes = R.string.badge_collector,
        descRes = R.string.badge_collector_desc,
        iconRes = R.drawable.ic_folder_open,
        earned = stats.setCount >= 5,
    ),
)

package com.example.data

enum class LeagueFamily(
  val displayName: String,
  val subtitle: String,
) {
  BRONZE("Bronze", "Arena Initiate"),
  SILVER("Silver", "Rising Contender"),
  GOLD("Gold", "Royal Challenger"),
  PLATINUM("Platinum", "Tactical Elite"),
  DIAMOND("Diamond", "Board Master"),
  CROWN("Crown", "Sovereign Roller"),
  CHAMPION("Champion", "Arena Legend"),
  CONQUEROR("Conqueror", "Supreme Grandmaster"),
}

data class LeagueTier(
  val id: String,
  val family: LeagueFamily,
  val division: String, // "III", "II", "I", or "" for Conqueror
  val minTrophies: Int,
) {
  val title: String
    get() = if (division.isEmpty()) family.displayName else "${family.displayName} $division"
}

data class LeagueProgress(
  val trophies: Int,
  val currentTier: LeagueTier,
  val nextTier: LeagueTier?,
  val progressFraction: Float,
  val trophiesInTier: Int,
  val trophiesNeededForNext: Int,
)

object LudoLeagueSystem {

  val TIERS: List<LeagueTier> = listOf(
    LeagueTier("bronze_3", LeagueFamily.BRONZE, "III", 0),
    LeagueTier("bronze_2", LeagueFamily.BRONZE, "II", 40),
    LeagueTier("bronze_1", LeagueFamily.BRONZE, "I", 90),
    LeagueTier("silver_3", LeagueFamily.SILVER, "III", 150),
    LeagueTier("silver_2", LeagueFamily.SILVER, "II", 220),
    LeagueTier("silver_1", LeagueFamily.SILVER, "I", 300),
    LeagueTier("gold_3", LeagueFamily.GOLD, "III", 400),
    LeagueTier("gold_2", LeagueFamily.GOLD, "II", 520),
    LeagueTier("gold_1", LeagueFamily.GOLD, "I", 650),
    LeagueTier("platinum_3", LeagueFamily.PLATINUM, "III", 800),
    LeagueTier("platinum_2", LeagueFamily.PLATINUM, "II", 980),
    LeagueTier("platinum_1", LeagueFamily.PLATINUM, "I", 1180),
    LeagueTier("diamond_3", LeagueFamily.DIAMOND, "III", 1400),
    LeagueTier("diamond_2", LeagueFamily.DIAMOND, "II", 1650),
    LeagueTier("diamond_1", LeagueFamily.DIAMOND, "I", 1950),
    LeagueTier("crown_3", LeagueFamily.CROWN, "III", 2300),
    LeagueTier("crown_2", LeagueFamily.CROWN, "II", 2700),
    LeagueTier("crown_1", LeagueFamily.CROWN, "I", 3150),
    LeagueTier("champion_2", LeagueFamily.CHAMPION, "II", 3600),
    LeagueTier("champion_1", LeagueFamily.CHAMPION, "I", 4100),
    LeagueTier("conqueror", LeagueFamily.CONQUEROR, "", 4700),
  )

  fun computeTrophies(stats: LudoStats): Int {
    val base = stats.quickOnlineWins * 40 +
      stats.quickOnlinePodiums * 12 +
      stats.quickOnlinePlayed * 10 +
      stats.quickOnlineCaptures * 4 +
      stats.quickOnlineBestStreak * 15
    return base.coerceAtLeast(0)
  }

  fun evaluate(stats: LudoStats): LeagueProgress {
    val trophies = computeTrophies(stats)
    val currentIdx = TIERS.indexOfLast { trophies >= it.minTrophies }.coerceAtLeast(0)
    val current = TIERS[currentIdx]
    val next = TIERS.getOrNull(currentIdx + 1)

    if (next == null) {
      return LeagueProgress(
        trophies = trophies,
        currentTier = current,
        nextTier = null,
        progressFraction = 1f,
        trophiesInTier = trophies - current.minTrophies,
        trophiesNeededForNext = 0,
      )
    }

    val span = (next.minTrophies - current.minTrophies).coerceAtLeast(1)
    val gained = (trophies - current.minTrophies).coerceIn(0, span)
    val remaining = (next.minTrophies - trophies).coerceAtLeast(0)
    return LeagueProgress(
      trophies = trophies,
      currentTier = current,
      nextTier = next,
      progressFraction = (gained.toFloat() / span.toFloat()).coerceIn(0f, 1f),
      trophiesInTier = gained,
      trophiesNeededForNext = remaining,
    )
  }
}

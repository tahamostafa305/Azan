package com.taha.azanquran.domain.model

enum class HomeDisplayMode {
  SIMPLE,
  FULL;

  companion object {
    fun fromName(raw: String?): HomeDisplayMode =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: FULL
  }
}

/**
 * Optional Home screen cards that users can hide or reorder.
 * Mandatory Prayer Times and Hero Countdown are intentionally excluded so they always stay visible.
 */
enum class HomeCardId(val storageKey: String) {
  RAMADAN_HEADER("ramadan_header"),
  MOSQUE_QUIET_MODE("mosque_quiet_mode"),
  TODAY_HIJRI("today_hijri"),
  DAILY_INSPIRATION("daily_inspiration"),
  NIGHT_MILESTONES("night_milestones"),
  PRIMARY_MOSQUE_IQAMAH("primary_mosque_iqamah"),
  FASTING_TRACKER("fasting_tracker"),
  ISLAMIC_EVENTS("islamic_events");

  companion object {
    fun fromStorageKey(key: String?): HomeCardId? =
      entries.firstOrNull { it.storageKey.equals(key?.trim(), ignoreCase = true) }
  }
}

data class HomeLayoutConfig(
  val mode: HomeDisplayMode = HomeDisplayMode.FULL,
  val cardOrder: List<HomeCardId> = HomeCardId.entries.toList(),
  val hiddenCards: Set<HomeCardId> = emptySet(),
) {
  /**
   * Ensures [cardOrder] always contains every [HomeCardId] exactly once, preserving user order
   * and appending any newly introduced cards at the end.
   */
  fun normalized(): HomeLayoutConfig {
    val seen = LinkedHashSet<HomeCardId>(HomeCardId.entries.size)
    for (card in cardOrder) {
      seen.add(card)
    }
    for (card in HomeCardId.entries) {
      seen.add(card)
    }
    val validHidden = hiddenCards.intersect(HomeCardId.entries.toSet())
    return copy(
      cardOrder = seen.toList(),
      hiddenCards = validHidden,
    )
  }

  /**
   * Returns optional cards to render on the Home screen in display order.
   * In [HomeDisplayMode.SIMPLE], returns an empty list (Prayer Times & Hero Countdown remain visible).
   */
  fun visibleOrderedCards(): List<HomeCardId> {
    if (mode == HomeDisplayMode.SIMPLE) return emptyList()
    val norm = normalized()
    return norm.cardOrder.filterNot { it in norm.hiddenCards }
  }

  fun toggleCard(cardId: HomeCardId): HomeLayoutConfig {
    val norm = normalized()
    val updatedHidden = if (cardId in norm.hiddenCards) {
      norm.hiddenCards - cardId
    } else {
      norm.hiddenCards + cardId
    }
    return norm.copy(hiddenCards = updatedHidden)
  }

  fun moveCard(fromIndex: Int, toIndex: Int): HomeLayoutConfig {
    val norm = normalized()
    val list = norm.cardOrder.toMutableList()
    if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
      return norm
    }
    val moved = list.removeAt(fromIndex)
    list.add(toIndex, moved)
    return norm.copy(cardOrder = list)
  }

  fun toStorageString(): String {
    val norm = normalized()
    val orderPart = norm.cardOrder.joinToString(",") { it.storageKey }
    val hiddenPart = norm.hiddenCards.joinToString(",") { it.storageKey }
    return "$STORAGE_VERSION|mode=${norm.mode.name}|order=$orderPart|hidden=$hiddenPart"
  }

  companion object {
    private const val STORAGE_VERSION = "v1"

    fun fromStorageString(raw: String?): HomeLayoutConfig {
      if (raw.isNullOrBlank()) return HomeLayoutConfig().normalized()
      return runCatching {
        val tokens = raw.split("|")
        var mode = HomeDisplayMode.FULL
        var order: List<HomeCardId> = HomeCardId.entries.toList()
        var hidden: Set<HomeCardId> = emptySet()

        for (token in tokens) {
          when {
            token.startsWith("mode=") -> {
              mode = HomeDisplayMode.fromName(token.removePrefix("mode="))
            }
            token.startsWith("order=") -> {
              val parsed = token.removePrefix("order=")
                .split(",")
                .mapNotNull { HomeCardId.fromStorageKey(it) }
              if (parsed.isNotEmpty()) {
                order = parsed
              }
            }
            token.startsWith("hidden=") -> {
              val value = token.removePrefix("hidden=")
              hidden = if (value.isBlank()) {
                emptySet()
              } else {
                value.split(",")
                  .mapNotNull { HomeCardId.fromStorageKey(it) }
                  .toSet()
              }
            }
          }
        }
        HomeLayoutConfig(
          mode = mode,
          cardOrder = order,
          hiddenCards = hidden,
        ).normalized()
      }.getOrElse { HomeLayoutConfig().normalized() }
    }
  }
}

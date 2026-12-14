package com.anilili.ui.harrypotter

/**
 * Curated Harry Potter film order for the franchise hub.
 * Playback is never from a remote stream — only from a file the viewer chooses.
 */
data class HarryPotterTitle(
    val id: String,
    val title: String,
    val year: Int,
    val order: Int,
    val tagline: String,
)

object HarryPotterCatalog {
    val films = listOf(
        HarryPotterTitle("hp1", "Harry Potter and the Philosopher's Stone", 2001, 1, "The boy who lived"),
        HarryPotterTitle("hp2", "Harry Potter and the Chamber of Secrets", 2002, 2, "The danger within"),
        HarryPotterTitle("hp3", "Harry Potter and the Prisoner of Azkaban", 2004, 3, "Something wicked this way comes"),
        HarryPotterTitle("hp4", "Harry Potter and the Goblet of Fire", 2005, 4, "Difficult times lie ahead"),
        HarryPotterTitle("hp5", "Harry Potter and the Order of the Phoenix", 2007, 5, "The rebellion begins"),
        HarryPotterTitle("hp6", "Harry Potter and the Half-Blood Prince", 2009, 6, "Dark secrets revealed"),
        HarryPotterTitle("hp7", "Harry Potter and the Deathly Hallows – Part 1", 2010, 7, "Nowhere is safe"),
        HarryPotterTitle("hp8", "Harry Potter and the Deathly Hallows – Part 2", 2011, 8, "It all ends here"),
    )
    val featured get() = films.last() // Part 2 as hero often feels "premium"
}

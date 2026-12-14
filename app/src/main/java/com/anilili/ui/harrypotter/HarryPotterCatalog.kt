package com.anilili.ui.harrypotter

/**
 * Curated Harry Potter films for the franchise hub (metadata + official YouTube trailers).
 * Full movies are never streamed from the network — only local files the viewer links.
 */
data class HarryPotterTitle(
    val id: String,
    val tmdbId: Int,
    val title: String,
    val shortTitle: String,
    val year: Int,
    val order: Int,
    val runtimeMin: Int,
    val imdbRating: String,
    val certification: String,
    val tagline: String,
    val overview: String,
    val genres: List<String>,
    val posterPath: String,
    val backdropPath: String,
    val youtubeTrailerId: String,
) {
    val posterUrl: String get() = "https://image.tmdb.org/t/p/w500$posterPath"
    val posterLargeUrl: String get() = "https://image.tmdb.org/t/p/w780$posterPath"
    val backdropUrl: String get() = "https://image.tmdb.org/t/p/w1280$backdropPath"
    val trailerUrl: String get() = "https://www.youtube.com/watch?v=$youtubeTrailerId"
    val runtimeLabel: String
        get() {
            val h = runtimeMin / 60
            val m = runtimeMin % 60
            return if (h > 0) "${h}h ${m}m" else "${m}m"
        }
}

object HarryPotterCatalog {
    val films = listOf(
        HarryPotterTitle(
            id = "hp1", tmdbId = 671,
            title = "Harry Potter and the Philosopher's Stone",
            shortTitle = "Sorcerer's Stone",
            year = 2001, order = 1, runtimeMin = 152, imdbRating = "7.9",
            certification = "U/A 13+", tagline = "The boy who lived",
            overview = "An orphaned boy enrols in a school of wizardry, where he learns the truth about himself, his family and the terrible evil that haunts the magical world.",
            genres = listOf("Fantasy", "Adventure", "Family", "Mystery"),
            posterPath = "/wuMc08IPKEatf9rnMNXvIDxqP4W.jpg",
            backdropPath = "/lvOLivVeX3DVVcwfVkxKf0R22D8.jpg",
            youtubeTrailerId = "l91Km49W9qI",
        ),
        HarryPotterTitle(
            id = "hp2", tmdbId = 672,
            title = "Harry Potter and the Chamber of Secrets",
            shortTitle = "Chamber of Secrets",
            year = 2002, order = 2, runtimeMin = 161, imdbRating = "7.7",
            certification = "U/A 13+", tagline = "The danger within",
            overview = "Harry returns for his second year and discovers a dark force is terrorising Hogwarts — and the Chamber of Secrets has been opened.",
            genres = listOf("Fantasy", "Adventure", "Family"),
            posterPath = "/sdEOH0992YZ0QSxgXNIGLq1ToUi.jpg",
            backdropPath = "/zuYEvft5fuzBDOeq4ClYpiu9LlO.jpg",
            youtubeTrailerId = "nE11U5iBnH0",
        ),
        HarryPotterTitle(
            id = "hp3", tmdbId = 673,
            title = "Harry Potter and the Prisoner of Azkaban",
            shortTitle = "Prisoner of Azkaban",
            year = 2004, order = 3, runtimeMin = 141, imdbRating = "8.0",
            certification = "U/A 13+", tagline = "Something wicked this way comes",
            overview = "Harry's third year brings a dangerous fugitive, the Dementors, and secrets about his past.",
            genres = listOf("Fantasy", "Adventure", "Family"),
            posterPath = "/aWxwnYoe8p2d2fcxOqtvAtJ72Rw.jpg",
            backdropPath = "/htmYEfH7TQgzsXHCnNXxmoYKQtL.jpg",
            youtubeTrailerId = "VwErvYgoH70",
        ),
        HarryPotterTitle(
            id = "hp4", tmdbId = 674,
            title = "Harry Potter and the Goblet of Fire",
            shortTitle = "Goblet of Fire",
            year = 2005, order = 4, runtimeMin = 157, imdbRating = "7.8",
            certification = "U/A 13+", tagline = "Difficult times lie ahead",
            overview = "Harry is forced into the Triwizard Tournament as the dark lord returns.",
            genres = listOf("Fantasy", "Adventure", "Family"),
            posterPath = "/fECBtHlr0RB3foNHDiCBXeg9Bv9.jpg",
            backdropPath = "/8f9dnOtpArDrOMEylpSN9Sc6fuz.jpg",
            youtubeTrailerId = "4xkFJgcCQRE",
        ),
        HarryPotterTitle(
            id = "hp5", tmdbId = 675,
            title = "Harry Potter and the Order of the Phoenix",
            shortTitle = "Order of the Phoenix",
            year = 2007, order = 5, runtimeMin = 138, imdbRating = "7.7",
            certification = "U/A 13+", tagline = "The rebellion begins",
            overview = "Harry forms Dumbledore's Army as the Ministry denies Voldemort's return.",
            genres = listOf("Fantasy", "Adventure", "Family"),
            posterPath = "/5aOyriWkPec0zUDxmHFP9qMmBaj.jpg",
            backdropPath = "/9svsJni0pNROt53QBEj9JqZMuEK.jpg",
            youtubeTrailerId = "47PHbQTmw5g",
        ),
        HarryPotterTitle(
            id = "hp6", tmdbId = 767,
            title = "Harry Potter and the Half-Blood Prince",
            shortTitle = "Half-Blood Prince",
            year = 2009, order = 6, runtimeMin = 153, imdbRating = "7.7",
            certification = "U/A 13+", tagline = "Dark secrets revealed",
            overview = "Dumbledore prepares Harry for the final battle while a mysterious book surfaces at Hogwarts.",
            genres = listOf("Fantasy", "Adventure", "Family"),
            posterPath = "/z7uo9zmQdQwU5ZJHFpv2Upl30i1.jpg",
            backdropPath = "/mITJS77BV4TSqdFB5FPGBc7JKXj.jpg",
            youtubeTrailerId = "DgeDDXcw--I",
        ),
        HarryPotterTitle(
            id = "hp7", tmdbId = 12444,
            title = "Harry Potter and the Deathly Hallows – Part 1",
            shortTitle = "Deathly Hallows · Part 1",
            year = 2010, order = 7, runtimeMin = 146, imdbRating = "7.7",
            certification = "U/A 13+", tagline = "Nowhere is safe",
            overview = "Harry, Ron and Hermione leave Hogwarts to destroy Voldemort's Horcruxes.",
            genres = listOf("Fantasy", "Adventure"),
            posterPath = "/iGoXIpQb7Pot00EEdwpwPajheZ5.jpg",
            backdropPath = "/slW0M2G9txC0aUbftCTm1nYX1K8.jpg",
            youtubeTrailerId = "Su1LOpjvdZ4",
        ),
        HarryPotterTitle(
            id = "hp8", tmdbId = 12445,
            title = "Harry Potter and the Deathly Hallows – Part 2",
            shortTitle = "Deathly Hallows · Part 2",
            year = 2011, order = 8, runtimeMin = 130, imdbRating = "8.1",
            certification = "U/A 13+", tagline = "It all ends here",
            overview = "The final battle for Hogwarts decides the fate of the wizarding world.",
            genres = listOf("Fantasy", "Adventure"),
            posterPath = "/c54HpQmuwXjHq2C9wmoACjxoom3.jpg",
            backdropPath = "/eKUk4oN4ucwnLJml7wRnjuB9AQH.jpg",
            youtubeTrailerId = "kwM3kN8PNOc",
        ),
    )

    fun byId(id: String): HarryPotterTitle? = films.firstOrNull { it.id == id }
    val featured get() = films.first()
}

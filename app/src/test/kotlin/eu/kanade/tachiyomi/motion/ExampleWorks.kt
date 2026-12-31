package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.core.domain.MediaKind

internal object ExampleWorks {
    val tower =
        ExampleWork(
            number = 0,
            title = "A torre apagada",
            author = "Inês Tavares",
            genres = listOf("Mistério", "Drama", "Seinen"),
            chapters = 41,
            read = 40,
            category = "Lendo",
        )

    val bell =
        ExampleWork(
            number = 1,
            title = "O sino da ponte",
            author = "Caio Lemos",
            genres = listOf("Sobrenatural", "Mistério"),
            chapters = 87,
            read = 86,
            category = "Lendo",
        )

    val wind =
        ExampleWork(
            number = 2,
            title = "Vento de Sal",
            author = "Marta Queirós",
            genres = listOf("Aventura", "Fantasia", "Ação"),
            chapters = 43,
            read = 20,
            interval = 14,
            sameDay = 10,
            category = "Lendo",
        )

    val letters =
        ExampleWork(
            number = 3,
            title = "Cartas do Cais",
            author = "Rui Bastos",
            genres = listOf("Romance", "Histórico"),
            chapters = 24,
            read = 11,
            lastRelease = 1,
            category = "Lendo",
            kind = MediaKind.NOVEL,
        )

    private val bread =
        ExampleWork(
            number = 4,
            title = "Pão e Pólvora",
            author = "Lúcia Prado",
            genres = listOf("Histórico", "Ação"),
            chapters = 18,
            read = 17,
            lastRelease = 1,
            category = "Lendo",
        )

    private val watchman =
        ExampleWork(
            number = 5,
            title = "O Vigia",
            author = "Davi Moura",
            genres = listOf("Suspense"),
            chapters = 12,
            read = 11,
            lastRelease = 6,
            category = "Para depois",
        )

    private val lives =
        ExampleWork(
            number = 6,
            title = "Sete Vidas",
            author = "Bia Rocha",
            genres = listOf("Comédia", "Cotidiano"),
            chapters = 30,
            read = 29,
            lastRelease = 6,
            category = "Para depois",
        )

    private val tide =
        ExampleWork(
            number = 7,
            title = "Maré Baixa",
            author = "Otávio Reis",
            genres = listOf("Drama"),
            chapters = 30,
            read = 29,
            lastRelease = 6,
            category = "Para depois",
        )

    private val lantern =
        ExampleWork(
            number = 8,
            title = "A Lanterna de Ágata",
            author = "Sílvia Dias",
            genres = listOf("Fantasia", "Romance"),
            chapters = 60,
            read = 32,
            lastRelease = 3,
            kind = MediaKind.NOVEL,
        )

    val map =
        ExampleWork(
            number = 9,
            title = "O Mapa do Avesso",
            author = "Téo Vidal",
            genres = listOf("Aventura"),
            chapters = 35,
            read = 0,
            lastRelease = 4,
            kind = MediaKind.NOVEL,
        )

    private val notInLibrary =
        listOf(
            "Âncora de Vidro",
            "O Farol e a Raposa",
            "Dia de Neblina",
            "Contrabando",
            "Rota das Garças",
            "A Última Balsa",
            "Corda Bamba",
            "Estação Submersa",
            "Casa de Marés",
            "O Aprendiz de Relojoeiro",
            "Tinta e Tempestade",
            "Noite na Doca Nove",
        ).mapIndexed { index, title ->
            ExampleWork(
                number = 10 + index,
                title = title,
                author = "Nara Sá",
                genres = listOf("Aventura", "Mistério"),
                chapters = 12 + index,
                kind = if (index % 3 == 2) MediaKind.NOVEL else MediaKind.MANGA,
                isFavorite = false,
            )
        }

    val all: List<ExampleWork> =
        listOf(tower, bell, wind, letters, bread, watchman, lives, tide, lantern, map) + notInLibrary
}

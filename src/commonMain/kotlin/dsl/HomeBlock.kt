package saavn.dsl

import dev.brahmkshatriya.echo.dsl.EchoScope
import dev.brahmkshatriya.echo.models.ChoiceOption
import dev.brahmkshatriya.echo.models.FeedRef
import dev.brahmkshatriya.echo.models.StandardFeedItem
import dev.brahmkshatriya.echo.models.toFeedPage
import saavn.JioSaavnApi
import saavn.JioSaavnParser
import saavn.parser.HomeSection
import saavn.utils.LANGUAGES

fun EchoScope<StandardFeedItem>.jioSaavnHome(
    api: JioSaavnApi,
    parser: JioSaavnParser,
) {
    val defaultLanguages by settings.multiChoice(
        key = "default_home_languages",
        title = "Default Home Languages",
        summary = "Languages for the Default tab",
        options = LANGUAGES.map { ChoiceOption(it.lowercase(), it) },
        default = setOf(LANGUAGES.first().lowercase()),
    )

    val tabPairs = buildList {
        add("default" to "Default")
        LANGUAGES.forEach { add(it.lowercase() to it) }
    }.toTypedArray()

    home {
        feed {
            tabs(*tabPairs)
            page { tab, _ ->
                val language = when (tab?.id) {
                    null, "default" ->
                        defaultLanguages.value.ifEmpty { setOf("hindi") }.joinToString(",")
                    else -> tab.id
                }
                val response = api.home.getHomeData(language)
                val sections = parser.home.parseHomeSections(response)
                sections.map { section -> buildShelf(section, language) }.toFeedPage()
            }
        }
    }
}

private fun buildShelf(section: HomeSection, language: String): StandardFeedItem {
    val more = section.moreInfo?.let { info ->
        FeedRef(
            id = "home_more:${section.id}",
            title = section.title,
            extras = mapOf(
                "api" to info.api,
                "pageParam" to info.pageParam,
                "sizeParam" to info.sizeParam,
                "defaultSize" to info.defaultSize.toString(),
                "language" to language,
            ),
        )
    }
    return StandardFeedItem.Section(
        id = section.id,
        title = section.title,
        subtitle = section.subtitle,
        items = section.items,
        more = more,
    )
}

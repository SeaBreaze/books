package app.homelibrary.data.isbn

data class PublisherSite(
    val name: String,
    val aliases: List<String>,
    val websiteUrl: String,
    val searchUrlTemplate: String,
)

object PublisherSites {
    val ALL = listOf(
        site("АСТ", "https://ast.ru", "https://ast.ru/search/?q={query}", "ast", "издательство аст", "astrel", "астрель", "corpus", "корпус", "mainstream", "редакция елены шубиной", "fanzon"),
        site("Эксмо", "https://eksmo.ru", "https://eksmo.ru/search/?q={query}", "eksmo", "бомбора", "bombora", "like book", "хлебсоль"),
        site("МИФ", "https://www.mann-ivanov-ferber.ru", "https://www.mann-ivanov-ferber.ru/product/search/?apimode=1&query={query}", "mann", "mann-ivanov-ferber", "mann ivanov ferber", "миф", "манн", "фербер", "манн иванов и фербер"),
        site("Азбука", "https://azbooka.ru", "https://azbooka.ru/search/?word={query}", "azbooka", "азбука-аттикус", "аттикус", "махаон", "ко либри", "колибри", "иностранка"),
        site("Росмэн", "https://rosman.ru", "https://rosman.ru/search/?q={query}", "rosman", "росмен"),
        site("Альпина Паблишер", "https://alpinabook.ru", "https://alpinabook.ru/search/?q={query}", "альпина", "alpina", "альпина нон-фикшн", "альпина.дети", "альпина про"),
        site("Питер", "https://www.piter.com", "https://www.piter.com/search?q={query}", "piter", "питер"),
        site("Рипол Классик", "https://ripol.ru", "https://ripol.ru/search/?q={query}", "рипол", "ripol"),
        site("Вече", "https://veche.ru", "https://veche.ru/search/?q={query}", "veche"),
        site("Центрполиграф", "https://www.centrpoligraf.ru", "https://www.centrpoligraf.ru/search/?q={query}", "центрполиграф", "центр полиграф"),
        site("Просвещение", "https://prosv.ru", "https://prosv.ru/search/?q={query}", "prosv", "дрофа", "вентана-граф"),
        site("Дрофа", "https://drofa-ventana.ru", "https://drofa-ventana.ru/search/?q={query}", "drofa"),
        site("Российский учебник", "https://rosuchebnik.ru", "https://rosuchebnik.ru/search/?q={query}", "росучебник"),
        site("Просвещение-Союз", "https://www.prosv-ip.ru", "https://www.prosv-ip.ru/search/?q={query}"),
        site("Детская литература", "https://detlit.ru", "https://detlit.ru/search/?q={query}", "детгиз", "детская литература"),
        site("Самокат", "https://samokatbook.ru", "https://samokatbook.ru/search/?q={query}", "samokat"),
        site("КомпасГид", "https://kompasgid.ru", "https://kompasgid.ru/search/?q={query}", "компас гид", "kompasgid"),
        site("Розовый жираф", "https://www.pinkgiraffe.ru", "https://www.pinkgiraffe.ru/search/?q={query}", "pink giraffe"),
        site("Поляндрия", "https://polyandria.ru", "https://polyandria.ru/search/?q={query}", "polyandria", "поляндрия принт"),
        site("Белая ворона", "https://albuscorvus.ru", "https://albuscorvus.ru/search/?q={query}", "albus corvus"),
        site("Нигма", "https://www.nigma.ru", "https://www.nigma.ru/search/?q={query}", "nigma"),
        site("Клевер", "https://clever-media.ru", "https://clever-media.ru/search/?q={query}", "clever"),
        site("Вилли Винки", "https://williewinkie.ru", "https://williewinkie.ru/search/?q={query}"),
        site("Качели", "https://kacheli-books.ru", "https://kacheli-books.ru/search/?q={query}"),
        site("Ад Маргинем", "https://admarginem.ru", "https://admarginem.ru/search/?q={query}", "ad marginem"),
        site("НЛО", "https://www.nlobooks.ru", "https://www.nlobooks.ru/search/?q={query}", "новое литературное обозрение", "nlo"),
        site("Лимбус Пресс", "https://limbuspress.ru", "https://limbuspress.ru/search/?q={query}", "лимбус"),
        site("Издательство Ивана Лимбаха", "https://limbakh.ru", "https://limbakh.ru/search/?q={query}", "лимбах"),
        site("Время", "https://books.vremya.ru", "https://books.vremya.ru/search/?q={query}"),
        site("Текст", "https://textpublishers.ru", "https://textpublishers.ru/search/?q={query}"),
        site("Захаров", "https://zakharov.ru", "https://zakharov.ru/search/?q={query}"),
        site("Молодая гвардия", "https://gvardiya.ru", "https://gvardiya.ru/search/?q={query}"),
        site("Феникс", "https://phoenixrostov.ru", "https://phoenixrostov.ru/search/?q={query}", "phoenix"),
        site("Эксмо-Пресс", "https://eksmo.ru", "https://eksmo.ru/search/?q={query}"),
        site("Синдбад", "https://sindbadbooks.ru", "https://sindbadbooks.ru/search/?q={query}", "sindbad"),
        site("Livebook", "https://livebook.ru", "https://livebook.ru/search/?q={query}", "ливбук"),
        site("Альпина.Дети", "https://alpinabook.ru", "https://alpinabook.ru/search/?q={query}"),
        site("МИФ.Детям", "https://www.mann-ivanov-ferber.ru", "https://www.mann-ivanov-ferber.ru/product/search/?apimode=1&query={query}"),
        site("Бомбора", "https://eksmo.ru", "https://eksmo.ru/search/?q={query}"),
        site("Corpus", "https://ast.ru", "https://ast.ru/search/?q={query}"),
        site("Individuum", "https://individuumbooks.ru", "https://individuumbooks.ru/search/?q={query}", "индивидуум"),
        site("Подписные издания", "https://podpisnie.ru", "https://podpisnie.ru/search/?q={query}"),
        site("Речь", "https://rech.spb.ru", "https://rech.spb.ru/search/?q={query}"),
        site("Карьера Пресс", "https://careerpress.ru", "https://careerpress.ru/search/?q={query}"),
        site("Юрайт", "https://urait.ru", "https://urait.ru/search?words={query}", "urait"),
        site("БИНОМ", "https://lbz.ru", "https://lbz.ru/search/?q={query}", "лаборатория знаний"),
        site("Русское слово", "https://russkoe-slovo.ru", "https://russkoe-slovo.ru/search/?q={query}"),
        site("Попурри", "https://popuri.ru", "https://popuri.ru/search/?q={query}", "popuri"),
        site("Мастацкая літаратура", "https://mastlit.by", "https://mastlit.by/search/?q={query}", "мастацкая литература"),
        site("Беларуская Энцыклапедыя", "https://belarusenc.by", "https://belarusenc.by/search/?q={query}"),
        site("Атамұра", "https://atamura.kz", "https://atamura.kz/search/?q={query}", "атамура", "atamura"),
        site("Мектеп", "https://mektep.kz", "https://mektep.kz/search/?q={query}", "mektep"),
        site("Фолиант", "https://foliant.kz", "https://foliant.kz/search/?q={query}", "foliant"),
        site("Ранок", "https://www.ranok.com.ua", "https://www.ranok.com.ua/search/?q={query}", "ranok"),
        site("Фолио", "https://folio.com.ua", "https://folio.com.ua/search/?q={query}", "folio"),
        site("А-ба-ба-га-ла-ма-га", "https://ababahalamaha.com.ua", "https://ababahalamaha.com.ua/search/?q={query}"),
        site("Клуб семейного досуга", "https://bookclub.ua", "https://bookclub.ua/search/?q={query}", "ксд", "bookclub"),
        site("Навчальна книга – Богдан", "https://bohdan-books.com", "https://bohdan-books.com/search/?q={query}", "богдан"),
        site("Sharq", "https://sharq.uz", "https://sharq.uz/search/?q={query}", "шарк"),
        site("O‘zbekiston", "https://uzbekistan.org.uz", "https://uzbekistan.org.uz/search/?q={query}", "узбекистан"),
        site("Зангак", "https://zangak.am", "https://zangak.am/search/?q={query}", "zangak"),
        site("Edit Print", "https://editprint.am", "https://editprint.am/search/?q={query}"),
    )

    /** Возвращает известное издательство и не смешивает его с другим изданием того же сайта. */
    fun canonical(rawName: String?): PublisherSite? {
        val key = normalize(rawName) ?: return null
        ALL.firstOrNull { normalize(it.name) == key }?.let { return it }
        return match(rawName)
    }

    /** Находит сайт издательства по названию или псевдониму. */
    fun match(rawName: String?): PublisherSite? {
        val key = normalize(rawName) ?: return null
        ALL.firstOrNull { normalize(it.name) == key }?.let { return it }
        return ALL.firstOrNull { site ->
            val names = listOf(site.name) + site.aliases
            names.any { alias ->
                val aliasKey = normalize(alias) ?: return@any false
                key == aliasKey || key.contains(aliasKey) || aliasKey.contains(key)
            }
        }
    }

    /** Приводит название издательства к виду для сравнения. */
    fun normalize(raw: String?): String? {
        val value = raw?.lowercase()
            ?.replace('ё', 'е')
            ?.replace(Regex("[«»\"'.,]"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
        return value.takeIf { it.isNotBlank() }
    }

    /** Создаёт описание сайта издательства. */
    private fun site(
        name: String,
        website: String,
        search: String,
        vararg aliases: String,
    ) = PublisherSite(name, aliases.toList(), website, search)
}

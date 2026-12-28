package com.coinface.app

/** Turns the few kinds of Markdown used in PRIVACY.md into HTML: headings, paragraphs, bold and links. */
object Markdown {
    private val bold = Regex("""\*\*(.+?)\*\*""")
    private val link = Regex("""\[(.+?)]\((https://[^)]+)\)""")

    fun toHtml(text: String): String = text.replace("\r", "").trim().split(Regex("\n{2,}")).joinToString("\n") { block ->
        val line = block.replace("\n", " ").replace("&", "&amp;").replace("<", "&lt;")
            .replace(bold, "<b>$1</b>")
            .replace(link, "<a href=\"$2\">$1</a>")
        when {
            line.startsWith("## ") -> "<h3>${line.drop(3)}</h3>"
            line.startsWith("# ") -> "<h2>${line.drop(2)}</h2>"
            else -> "<p>$line</p>"
        }
    }
}

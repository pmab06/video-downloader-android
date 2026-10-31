package com.pmab06.videodownloader

/** Mesmos sites do app de Windows: só esses são colados automaticamente. */
object Links {
    private val SUPPORTED = Regex(
        """https?://(?:www\.|m\.|mobile\.)?""" +
            """(?:""" +
            """youtube\.com/(?:watch\?\S*v=|shorts/|live/|embed/)[\w-]+\S*""" +
            """|youtu\.be/[\w-]+\S*""" +
            """|(?:twitter|x)\.com/\w+/status/\d+\S*""" +
            """|instagram\.com/(?:[\w.]+/)?(?:p|reel|reels|tv)/[\w-]+\S*""" +
            """)""",
        RegexOption.IGNORE_CASE,
    )
    private val ANY = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)

    fun findVideoUrl(text: CharSequence?): String? = text?.let { SUPPORTED.find(it)?.value }

    /** Para o que chega por "Compartilhar": o yt-dlp aceita muitos outros sites, então tenta qualquer link. */
    fun findAnyUrl(text: CharSequence?): String? = findVideoUrl(text) ?: text?.let { ANY.find(it)?.value }
}

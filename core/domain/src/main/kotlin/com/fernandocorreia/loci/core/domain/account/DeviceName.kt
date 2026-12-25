package com.fernandocorreia.loci.core.domain.account

/**
 * What a person calls the device behind a `User-Agent`: "Chrome on macOS". The web's `describeUserAgent`, and this
 * app's own header. One it does not know is shown as it is, never guessed: this answers "is that me?".
 */
public object DeviceName {
    private const val LONGEST = 40
    private val ours = Regex("""^Lugarly/\S+ \(Android [^;]*; (.+)\)$""")

    // Every Chromium browser also claims Chrome, and every one of them claims Safari. Most specific first.
    private val browsers =
        listOf(
            Regex("""\bEdg[A-Z]?/""") to "Edge",
            Regex("""\bOPR/|\bOpera/""") to "Opera",
            Regex("""\bVivaldi/""") to "Vivaldi",
            Regex("""\bBrave/""") to "Brave",
            Regex("""\bSamsungBrowser/""") to "Samsung Internet",
            Regex("""\bFirefox/|\bFxiOS/""") to "Firefox",
            Regex("""\bCriOS/|\bChrome/""") to "Chrome",
            Regex("""\bSafari/""") to "Safari",
        )

    // An iPad claims to be a Mac.
    private val platforms =
        listOf(
            Regex("""\biPhone\b""") to "iPhone",
            Regex("""\biPad\b""") to "iPad",
            Regex("""\bAndroid\b""") to "Android",
            Regex("""\bWindows NT\b""") to "Windows",
            Regex("""\bCrOS\b""") to "ChromeOS",
            Regex("""\bMac OS X\b|\bMacintosh\b""") to "macOS",
            Regex("""\bLinux\b""") to "Linux",
        )

    /** Null when the device sent nothing. */
    public fun of(userAgent: String): String? {
        val agent = userAgent.trim()
        val model = ours.find(agent)?.groupValues?.last()
        val browser = if (model == null) browsers.nameIn(agent) else "Lugarly"
        val names = listOfNotNull(browser, model ?: platforms.nameIn(agent))
        return when {
            agent.isEmpty() -> null
            names.isNotEmpty() -> names.joinToString(" on ")
            agent.length > LONGEST -> agent.take(LONGEST) + "…"
            else -> agent
        }
    }

    private fun List<Pair<Regex, String>>.nameIn(agent: String): String? = firstOrNull { (mark, _) ->
        mark.containsMatchIn(agent)
    }
        ?.second
}

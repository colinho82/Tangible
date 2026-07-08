package com.colinho.tangible

import android.util.Xml
import com.colinho.tangible.data.Category
import com.colinho.tangible.data.Record
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

data class NewsItem(
    val title: String,
    val link: String,
    val source: String,
    val pubDate: String,
    val matchedTickers: List<String>
)

data class AiInsight(
    val ticker: String,
    val sentiment: String, // "Bullish" | "Bearish" | "Info"
    val summary: String
)

object NewsRepository {

    private data class Feed(val name: String, val url: String)

    // Public RSS feeds. If any URL changes, only this list needs updating.
    private val feeds = listOf(
        Feed("The Business Times", "https://www.businesstimes.com.sg/rss/companies-markets"),
        Feed("Straits Times Business", "https://www.straitstimes.com/news/business/rss.xml"),
        Feed("CNA Business", "https://www.channelnewsasia.com/rssfeeds/8395844"),
        Feed("SGX", "https://www.sgx.com/rss/announcements"),
        Feed("MAS", "https://www.mas.gov.sg/rss/news"),
        Feed("Seeking Alpha", "https://seekingalpha.com/market_currents.xml"),
        Feed("Yahoo Finance", "https://finance.yahoo.com/news/rssindex")
    )

    /**
     * Builds match terms from a record: the ticker code (first token of name)
     * and the descriptive words, so "O39 OCBC" matches both "O39" and "OCBC".
     */
    private fun termsFor(record: Record): List<String> {
        val raw = record.name.trim()
        if (raw.isEmpty()) return emptyList()
        val tokens = raw.split(" ", "·", "-", "(", ")").map { it.trim() }.filter { it.length >= 3 }
        return tokens.distinct()
    }

    /** Fetch all feeds, keep only items matching an investment holding. */
    fun fetchMatchedNews(records: List<Record>): List<NewsItem> {
        val investments = records.filter { it.category == Category.INVESTMENT }
        val termMap: Map<String, List<String>> = investments.associate { rec ->
            (rec.name.trim().split(" ").firstOrNull() ?: rec.name) to termsFor(rec)
        }

        val all = mutableListOf<NewsItem>()
        for (feed in feeds) {
            try {
                all += parseFeed(feed.name, feed.url)
            } catch (_: Exception) {
                // A single failing feed shouldn't break the whole refresh.
            }
        }

        // Deduplicate by title, then match.
        val seen = HashSet<String>()
        val matched = mutableListOf<NewsItem>()
        for (item in all) {
            if (!seen.add(item.title.lowercase())) continue
            val hits = mutableListOf<String>()
            val hay = item.title.lowercase()
            for ((ticker, terms) in termMap) {
                if (terms.any { hay.contains(it.lowercase()) }) hits += ticker
            }
            if (hits.isNotEmpty()) matched += item.copy(matchedTickers = hits.distinct())
        }
        return matched.take(40)
    }

    private fun parseFeed(source: String, urlStr: String): List<NewsItem> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Tangible/1.3 (Android)")
        }
        return conn.inputStream.use { stream -> readRss(stream, source) }
    }

    private fun readRss(stream: InputStream, source: String): List<NewsItem> {
        val items = mutableListOf<NewsItem>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, null)

        var event = parser.eventType
        var inItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var current = ""

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    current = parser.name.lowercase()
                    if (current == "item" || current == "entry") {
                        inItem = true; title = ""; link = ""; pubDate = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inItem) {
                        val text = parser.text.trim()
                        if (text.isNotEmpty()) {
                            when (current) {
                                "title" -> if (title.isEmpty()) title = text
                                "link" -> if (link.isEmpty()) link = text
                                "pubdate", "published", "updated" -> if (pubDate.isEmpty()) pubDate = text
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val end = parser.name.lowercase()
                    if (end == "item" || end == "entry") {
                        if (title.isNotEmpty()) {
                            items += NewsItem(title, link, source, pubDate, emptyList())
                        }
                        inItem = false
                    }
                    current = ""
                }
            }
            event = parser.next()
        }
        return items
    }

    /**
     * On-demand DeepSeek call. Summarises the already-fetched headlines into
     * per-holding insights. Throws on network/auth errors so the UI can show them.
     */
    fun generateBrief(apiKey: String, news: List<NewsItem>, records: List<Record>): List<AiInsight> {
        if (news.isEmpty()) return emptyList()

        val headlines = news.take(20).joinToString("\n") {
            "- [${it.matchedTickers.joinToString(",")}] ${it.title} (${it.source})"
        }
        val holdings = records.filter { it.category == Category.INVESTMENT }
            .joinToString(", ") { it.name }

        val prompt = """
            You are a concise investment news assistant. Below are recent headlines matched to a user's SGX/US holdings.
            Holdings: $holdings

            Headlines:
            $headlines

            For each holding that appears in the headlines, return ONE insight.
            Respond ONLY with a JSON array, no markdown, no preamble. Each element:
            {"ticker":"<short name>","sentiment":"Bullish|Bearish|Info","summary":"<max 22 words>"}
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", "deepseek-chat")
            put("messages", JSONArray().put(JSONObject().apply {
                put("role", "user"); put("content", prompt)
            }))
            put("stream", false)
            put("temperature", 0.3)
        }

        val conn = (URL("https://api.deepseek.com/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        conn.outputStream.use { it.write(body.toString().toByteArray()) }

        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            .bufferedReader().use { it.readText() }
        if (code !in 200..299) throw RuntimeException("DeepSeek error $code: ${text.take(160)}")

        val content = JSONObject(text)
            .getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
            .replace("```json", "").replace("```", "").trim()

        val arr = JSONArray(content)
        val out = mutableListOf<AiInsight>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += AiInsight(
                ticker = o.optString("ticker"),
                sentiment = o.optString("sentiment", "Info"),
                summary = o.optString("summary")
            )
        }
        return out
    }
}

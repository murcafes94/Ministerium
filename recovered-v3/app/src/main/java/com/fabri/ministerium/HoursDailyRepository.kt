package com.fabri.ministerium

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/** Dated upstream offices are kept separate from the local Ecuador calendar. */
object HoursDailyRepository {
    const val EXTRA_ASSET = "hours_daily_asset"
    const val EXTRA_DATE = "hours_daily_date"
    const val MODULE_PREFIX = "module:"
    private val datePattern = Regex("\\d{4}-\\d{2}-\\d{2}")
    private val assetPattern = Regex("\\d{4}-\\d{2}-\\d{2}/(?:day|\\d+(?:-\\d+)*)/[a-z]+\\.json")
    private const val ZIP_ROOT = "hours-daily/"
    private var manifest: JSONObject? = null
    private val moduleManifests = android.util.LruCache<String, JSONObject>(4)

    @JvmStatic
    fun day(context: Context, date: Calendar): JSONObject? {
        val published = rawDay(context, date) ?: return null
        val events = runCatching { LiturgicalCalendarRepository.eventsFor(context, date) }.getOrNull()
            ?: return null
        return HoursPublishedPolicy.eligible(published, events)
    }

    @Synchronized
    private fun rawDay(context: Context, date: Calendar): JSONObject? {
        if (manifest == null) {
            manifest = runCatching {
                context.assets.open("hours-daily/manifest.json").bufferedReader(Charsets.UTF_8)
                    .use { JSONObject(it.readText()) }
            }.getOrNull()
        }
        val key = String.format(Locale.US, "%04d-%02d-%02d", date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH))
        manifest?.optJSONObject("days")?.optJSONObject(key)?.let { return it }
        return runCatching {
            val module = installedModule(context, key) ?: return null
            val file = ModuleLibrary.archive(context, module)
            if (!file.isFile || file.length() != module.bytes) return null
            val cacheKey = "${module.id}:${module.sha256}:${file.lastModified()}"
            val days = moduleManifests.get(cacheKey) ?: loadModuleDays(context, module).also {
                moduleManifests.put(cacheKey, it)
            }
            days.optJSONObject(key)
        }.getOrNull()
    }

    /** Counts the default celebration only. Hours from separate celebrations cannot complete it. */
    @JvmStatic
    fun availableDefaultHours(context: Context, date: Calendar): Set<String> {
        val published = day(context, date) ?: return emptySet()
        val key = published.optString("date")
        val hours = published.optJSONArray("options")?.optJSONObject(0)?.optJSONObject("hours")
            ?: return emptySet()
        return HoursV5Semantic.items().filter { item ->
            val reference = hours.optString(item.key)
            val path = if (reference.startsWith(MODULE_PREFIX)) {
                reference.removePrefix(MODULE_PREFIX).substringAfter(':', "")
            } else reference
            if (!validPath(path, key) || !path.endsWith("/${item.key}.json")) return@filter false
            reference.startsWith(MODULE_PREFIX) ||
                publishedOffice(runCatching { readOffice(context, reference, key) }.getOrNull(), key, item.key)
        }.map { it.key }.toSet()
    }

    @JvmStatic
    fun acceptsModule(descriptor: ContentModuleDescriptor): Boolean =
        descriptor.id.matches(Regex("hours-daily-\\d{4}-(0[1-9]|1[0-2])")) &&
            eligibleLocale(descriptor.language, descriptor.jurisdiction)

    @JvmStatic
    fun validateInstalledArchive(context: Context, row: ModuleCatalogDb.Module) {
        require(eligibleLocale(row.language, row.jurisdiction)) { "Jurisdicción o idioma del oficio incompatible." }
        require(loadModuleDays(context, row).length() > 0) { "El módulo no contiene oficios válidos." }
    }

    private fun eligibleLocale(language: String, jurisdiction: String): Boolean =
        jurisdiction.equals("EC", true) &&
            (language.equals("es", true) || language.startsWith("es-", true))

    private fun installedModule(context: Context, date: String): ModuleCatalogDb.Module? {
        if (!datePattern.matches(date)) return null
        return ModuleCatalogDb.open(context).modules().installedById("hours-daily-" + date.take(7))
            ?.takeIf { eligibleLocale(it.language, it.jurisdiction) }
    }

    private fun loadModuleDays(context: Context, module: ModuleCatalogDb.Module): JSONObject {
        return ModuleLibrary.open(context, module).use { zip ->
            val manifestPath = ZIP_ROOT + "manifest.json"
            val root = JSONObject(ModuleLibrary.readEntry(zip, zip.getEntry(manifestPath)))
            require(root.getInt("schema") == 1)
            val days = root.getJSONObject("days")
            val filtered = JSONObject()
            val monthPrefix = module.id.removePrefix("hours-daily-") + "-"
            val allowedHours = HoursV5Semantic.items().map { it.key }.toSet()
            for (date in days.keys()) {
                if (!datePattern.matches(date) || !date.startsWith(monthPrefix)) continue
                val day = days.optJSONObject(date) ?: continue
                if (day.optString("date") != date) continue
                val options = day.optJSONArray("options") ?: continue
                val valid = JSONArray()
                val usedIds = mutableSetOf<String>()
                val usedPaths = mutableSetOf<String>()
                for (index in 0 until options.length().coerceAtMost(32)) {
                    val option = options.optJSONObject(index) ?: continue
                    val hours = option.optJSONObject("hours") ?: continue
                    val id = option.optString("id", index.toString())
                    val entries = JSONObject()
                    val variants = mutableSetOf<String>()
                    for (hour in allowedHours) {
                        val path = hours.optString(hour)
                        if (validPath(path, date) && path.endsWith("/$hour.json")
                            && publishedOffice(runCatching {
                                ModuleLibrary.readEntry(zip, zip.getEntry(ZIP_ROOT + path))
                            }.getOrNull(), date, hour)) {
                            variants += path.substringAfter('/').substringBefore('/')
                            require(usedPaths.add(path)) { "Ruta de oficio repetida: $path" }
                            entries.put(hour, MODULE_PREFIX + module.sha256 + ":" + path)
                        }
                    }
                    if (entries.length() > 0) {
                        require(variants.size == 1 && usedIds.add(id)) { "Variante de oficio ambigua." }
                        valid.put(JSONObject().put("id", id)
                            .put("title", option.optString("title", "Oficio del día")).put("hours", entries))
                    }
                }
                if (valid.length() > 0) filtered.put(date, JSONObject().put("date", date)
                    .put("options", valid).put("module", module.id))
            }
            filtered
        }
    }

    private fun publishedOffice(raw: String?, date: String, hour: String): Boolean {
        if (raw == null) return false
        return runCatching {
            val office = JSONObject(raw)
            val paragraphs = office.getJSONArray("paragraphs")
            office.getString("date") == date && office.optString("hour", hour) == hour &&
                (0 until paragraphs.length()).any { paragraphs.optString(it).isNotBlank() }
        }.getOrDefault(false)
    }

    private fun validPath(path: String, date: String): Boolean =
        assetPattern.matches(path) && datePattern.matches(date) && path.startsWith("$date/")

    private fun readOffice(context: Context, asset: String, expectedDate: String): String {
        return if (asset.startsWith(MODULE_PREFIX)) {
            val reference = asset.removePrefix(MODULE_PREFIX)
            val digest = reference.substringBefore(':')
            val path = reference.substringAfter(':', "")
            require(validPath(path, expectedDate))
            val module = installedModule(context, expectedDate)
            require(module != null && module.sha256 == digest) { "El módulo del oficio cambió." }
            ModuleLibrary.open(context, module).use { zip ->
                ModuleLibrary.readEntry(zip, zip.getEntry(ZIP_ROOT + path))
            }
        } else {
            require(validPath(asset, expectedDate))
            context.assets.open(ZIP_ROOT + asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    @JvmStatic
    fun document(context: Context, asset: String, expectedDate: String, title: String): HoursNativeDocument {
        val downloaded = asset.startsWith(MODULE_PREFIX)
        val raw = readOffice(context, asset, expectedDate)
        val value = JSONObject(raw)
        require(value.getString("date") == expectedDate) { "La fecha del oficio no coincide." }
        val path = asset.substringAfterLast(':')
        val hour = path.substringAfterLast('/').removeSuffix(".json")
        require(value.optString("hour", hour) == hour) { "La hora del oficio no coincide." }
        val variant = path.substringAfter('/').substringBefore('/')
        require(value.optString("variant", variant) == variant) { "La variante del oficio no coincide." }
        val paragraphs = value.getJSONArray("paragraphs")
        val blocks = (if (downloaded) null else HoursEditorialSections.read(context, asset, raw, paragraphs))
            ?: (0 until paragraphs.length())
            .mapNotNull { HoursV5DocumentParser.dailyParagraph(paragraphs.getString(it)) }
        require(blocks.isNotEmpty()) { "Oficio vacío." }
        return HoursNativeDocument(title, blocks)
    }
}

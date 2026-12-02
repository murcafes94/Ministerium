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
    private val assetPattern = Regex("\\d{4}-\\d{2}-\\d{2}/(?:day|\\d+)/[a-z]+\\.json")
    private const val ZIP_ROOT = "hours-daily/"
    private var manifest: JSONObject? = null
    private val moduleManifests = android.util.LruCache<String, JSONObject>(4)

    @Synchronized @JvmStatic
    fun day(context: Context, date: Calendar): JSONObject? {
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
                for (index in 0 until options.length().coerceAtMost(32)) {
                    val option = options.optJSONObject(index) ?: continue
                    val hours = option.optJSONObject("hours") ?: continue
                    val entries = JSONObject()
                    for (hour in allowedHours) {
                        val path = hours.optString(hour)
                        if (validPath(path, date) && path.endsWith("/$hour.json")
                            && ModuleLibrary.readable(zip.getEntry(ZIP_ROOT + path))) {
                            entries.put(hour, MODULE_PREFIX + module.sha256 + ":" + path)
                        }
                    }
                    if (entries.length() > 0) {
                        valid.put(JSONObject().put("id", option.optString("id", index.toString()))
                            .put("title", option.optString("title", "Oficio del día")).put("hours", entries))
                    }
                }
                if (valid.length() > 0) filtered.put(date, JSONObject().put("date", date)
                    .put("options", valid).put("module", module.id))
            }
            filtered
        }
    }

    private fun validPath(path: String, date: String): Boolean =
        assetPattern.matches(path) && datePattern.matches(date) && path.startsWith("$date/")

    @JvmStatic
    fun document(context: Context, asset: String, expectedDate: String, title: String): HoursNativeDocument {
        val value = if (asset.startsWith(MODULE_PREFIX)) {
            val reference = asset.removePrefix(MODULE_PREFIX)
            val digest = reference.substringBefore(':')
            val path = reference.substringAfter(':', "")
            require(validPath(path, expectedDate))
            val module = installedModule(context, expectedDate)
            require(module != null && module.sha256 == digest) { "El módulo del oficio cambió." }
            ModuleLibrary.open(context, module).use { zip ->
                JSONObject(ModuleLibrary.readEntry(zip, zip.getEntry(ZIP_ROOT + path)))
            }
        } else {
            require(validPath(asset, expectedDate))
            context.assets.open(ZIP_ROOT + asset).bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        }
        require(value.getString("date") == expectedDate) { "La fecha del oficio no coincide." }
        val paragraphs = value.getJSONArray("paragraphs")
        val blocks = (0 until paragraphs.length()).map { index ->
            val text = paragraphs.getString(index).trim()
            val letters = text.filter { it.isLetter() }
            val heading = !text.contains('\n') && letters.isNotEmpty() &&
                (letters.count { it.isUpperCase() } > letters.length * .8 || text.startsWith("Himno:") || text.startsWith("Salmo "))
            if (heading) HoursBlock(HoursBlockType.HEADING, text, "")
            else HoursBlock(HoursBlockType.TEXT, "", text)
        }.filter { it.title.isNotBlank() || it.body.isNotBlank() }
        require(blocks.isNotEmpty()) { "Oficio vacío." }
        return HoursNativeDocument(title, blocks)
    }
}

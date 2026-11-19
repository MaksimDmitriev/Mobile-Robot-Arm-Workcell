package sg.maksim.robot.workcell.data

import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import sg.maksim.robot.workcell.domain.model.CrashReport

private const val FILE_PREFIX = "crash_"
private const val FILE_SUFFIX = ".json"

/**
 * Keeps pending crash reports as JSON files in the folder at [directoryPath], one file per crash,
 * named `crash_<time with milliseconds>_<clientReportId>.json`.
 */
class CrashReportStoreImpl(
    directoryPath: String,
) : CrashReportStore {
    private val directory = Path(directoryPath)
    private val fileSystem = SystemFileSystem
    private val json = Json

    override fun save(report: CrashReport) {
        val normalized = report.normalized()
        fileSystem.createDirectories(directory)
        val file = Path(directory, fileName(normalized))
        fileSystem.sink(file).buffered().use { sink ->
            sink.writeString(json.encodeToString(CrashReport.serializer(), normalized))
        }
    }

    /** Files that cannot be read are skipped. */
    override fun loadAll(): List<CrashReport> =
        reportFiles()
            .mapNotNull { file ->
                runCatching {
                    val text = fileSystem.source(file).buffered().use { source -> source.readString() }
                    json.decodeFromString(CrashReport.serializer(), text)
                }.getOrNull()
            }.sortedByDescending { it.occurredAt }

    override fun delete(reports: List<CrashReport>) {
        val suffixes = reports.map { "_${it.clientReportId}$FILE_SUFFIX" }
        reportFiles()
            .filter { file -> suffixes.any { file.name.endsWith(it) } }
            .forEach { fileSystem.delete(it, mustExist = false) }
    }

    private fun reportFiles(): List<Path> {
        if (!fileSystem.exists(directory)) {
            return emptyList()
        }
        return fileSystem.list(directory).filter { file ->
            file.name.startsWith(FILE_PREFIX) &&
                file.name.endsWith(FILE_SUFFIX) &&
                fileSystem.metadataOrNull(file)?.isRegularFile == true
        }
    }

    private fun fileName(report: CrashReport): String {
        // 2026-11-19T01:10:14.123Z becomes 2026-11-19_01-10-14-123.
        val time =
            report.occurredAt
                .removeSuffix("Z")
                .replace('T', '_')
                .map { if (it.isLetterOrDigit() || it == '_') it else '-' }
                .joinToString("")
        return "$FILE_PREFIX${time}_${report.clientReportId}$FILE_SUFFIX"
    }
}

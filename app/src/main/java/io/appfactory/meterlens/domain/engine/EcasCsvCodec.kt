package io.appfactory.meterlens.domain.engine

import io.appfactory.meterlens.domain.model.CaptureMethod
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.MeterUnit
import io.appfactory.meterlens.domain.model.UtilityMeter
import io.appfactory.meterlens.domain.model.UtilityType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

data class CsvImportReport(
    val newMeters: List<UtilityMeter>,
    val importedReadings: List<MeterReading>,
    val skippedRows: Int,
    val warnings: List<String>,
)

object EcasCsvCodec {
    private val exportFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    private val dateParsers =
        listOf(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.US),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm", Locale.US),
        )

    private val dayOnlyParsers =
        listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
            DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.US),
            DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US),
        )

    fun exportCsv(
        meters: List<UtilityMeter>,
        readings: List<MeterReading>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val meterById = meters.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("Date,Meter,Utility,Reading,SecondaryReading,Unit,Method,Rollover,Notes")
        for (reading in readings.sortedBy { it.recordedAtMs }) {
            val meter = meterById[reading.meterId] ?: continue
            val ts = Instant.ofEpochMilli(reading.recordedAtMs).atZone(zoneId).format(exportFormatter)
            val sec = reading.secondaryValue?.toString().orEmpty()
            val row =
                listOf(
                    ts,
                    escapeCsv(meter.name),
                    meter.utilityType.firestoreValue,
                    reading.value.toString(),
                    sec,
                    meter.unit.firestoreValue,
                    reading.captureMethod.firestoreValue,
                    reading.isResetRollover.toString(),
                    escapeCsv(reading.notes),
                ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun parseEcasCsv(
        csvContent: String,
        existingMeters: List<UtilityMeter>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): CsvImportReport {
        val lines = splitCsvRecords(csvContent)
        if (lines.size < 2) {
            return CsvImportReport(emptyList(), emptyList(), 0, listOf("CSV has no data rows."))
        }
        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val headers = splitCsvRow(lines.first(), delimiter).map { it.trim().lowercase(Locale.US) }
        val colIdx = resolveColumnIndices(headers)
        val report =
            if (colIdx.date < 0 || colIdx.value < 0) {
                CsvImportReport(
                    emptyList(),
                    emptyList(),
                    lines.size - 1,
                    listOf("Missing required Date/Timestamp or Reading/Value column."),
                )
            } else {
                parseRows(
                    lines = lines,
                    config = CsvParseConfig(delimiter, colIdx, nowMs, zoneId),
                    existingMeters = existingMeters,
                )
            }
        return report
    }

    private fun splitCsvRecords(content: String): List<String> {
        val records = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in content) {
            if (ch == '"') inQuotes = !inQuotes
            val isRowBreak = !inQuotes && (ch == '\n' || ch == '\r')
            if (isRowBreak) {
                if (current.isNotBlank()) records += current.toString()
                current.clear()
            } else {
                current.append(ch)
            }
        }
        if (current.isNotBlank()) records += current.toString()
        return records
    }

    private data class CsvParseConfig(
        val delimiter: Char,
        val colIdx: ColumnIndices,
        val nowMs: Long,
        val zoneId: ZoneId,
    )

    private fun parseRows(
        lines: List<String>,
        config: CsvParseConfig,
        existingMeters: List<UtilityMeter>,
    ): CsvImportReport {
        val knownMeters = existingMeters.associateBy { it.name.lowercase(Locale.US) }.toMutableMap()
        val createdMeters = mutableListOf<UtilityMeter>()
        val readings = mutableListOf<MeterReading>()
        val warnings = mutableListOf<String>()
        var skipped = 0

        for (rowIdx in 1 until lines.size) {
            val cols = splitCsvRow(lines[rowIdx], config.delimiter)
            val rawDate = cols.getOrNull(config.colIdx.date)?.trim().orEmpty()
            val rawVal = cols.getOrNull(config.colIdx.value)?.trim().orEmpty()
            val parsedEpoch = parseTimestampMs(rawDate, config.zoneId)
            val parsedVal = parseNumeric(rawVal)?.takeIf { it >= 0.0 }
            if (parsedEpoch == null || parsedVal == null) {
                skipped++
                if (warnings.size < 5) warnings += "Row ${rowIdx + 1}: invalid date '$rawDate' or reading '$rawVal'."
            } else {
                val meter =
                    resolveOrCreateMeter(cols, config.colIdx, knownMeters, createdMeters, config.nowMs)
                val parsedSecondary =
                    cols.getOrNull(config.colIdx.secondary)?.trim()?.let { parseNumeric(it) }
                        ?.takeIf { it.isFinite() && it >= 0.0 }
                readings +=
                    MeterReading(
                        id = "read-" + UUID.randomUUID().toString().take(12),
                        meterId = meter.id,
                        value = parsedVal,
                        secondaryValue = parsedSecondary,
                        recordedAtMs = parsedEpoch,
                        captureMethod = CaptureMethod.IMPORT,
                        isResetRollover =
                        cols.getOrNull(config.colIdx.rollover)?.trim().equals("true", ignoreCase = true),
                        notes = cols.getOrNull(config.colIdx.notes)?.trim().orEmpty().take(500),
                        createdAtMs = config.nowMs,
                        updatedAtMs = config.nowMs,
                    )
            }
        }
        return CsvImportReport(createdMeters, readings, skipped, warnings)
    }

    private fun resolveOrCreateMeter(
        cols: List<String>,
        colIdx: ColumnIndices,
        knownMeters: MutableMap<String, UtilityMeter>,
        createdMeters: MutableList<UtilityMeter>,
        nowMs: Long,
    ): UtilityMeter {
        val meterName = cols.getOrNull(colIdx.meter)?.trim().orEmpty().ifEmpty { "Imported Utility Meter" }.take(80)
        val utilityType = UtilityType.fromFirestore(cols.getOrNull(colIdx.utility)?.trim())
        val unit =
            cols.getOrNull(colIdx.unit)?.trim()?.takeIf { it.isNotBlank() }?.let { MeterUnit.fromString(it) }
                ?: utilityType.defaultUnit
        return knownMeters.getOrPut(meterName.lowercase(Locale.US)) {
            UtilityMeter(
                id = "meter-" + UUID.randomUUID().toString().take(12),
                name = meterName,
                utilityType = utilityType,
                unit = unit,
                createdAtMs = nowMs,
                updatedAtMs = nowMs,
            ).also { createdMeters += it }
        }
    }

    private data class ColumnIndices(
        val date: Int,
        val meter: Int,
        val utility: Int,
        val value: Int,
        val secondary: Int,
        val unit: Int,
        val rollover: Int,
        val notes: Int,
    )

    private fun resolveColumnIndices(headers: List<String>): ColumnIndices {
        fun findCol(vararg keys: String): Int = headers.indexOfFirst { h -> keys.any { h == it || h.contains(it) } }
        return ColumnIndices(
            date = findCol("date", "timestamp", "recorded", "time"),
            meter = findCol("meter", "counter", "name", "source"),
            utility = findCol("utility", "type", "energy"),
            value = findCol("reading", "value", "index", "consumption"),
            secondary = findCol("secondary", "night", "export"),
            unit = findCol("unit"),
            rollover = findCol("rollover", "reset"),
            notes = findCol("note", "comment", "remark"),
        )
    }

    private fun splitCsvRow(row: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < row.length) {
            val ch = row[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < row.length && row[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out += cur.toString()
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        out += cur.toString()
        return out
    }

    private fun parseNumeric(raw: String): Double? {
        if (raw.isBlank()) return null
        val normalized = if (raw.contains(',') && !raw.contains('.')) raw.replace(',', '.') else raw.replace(",", "")
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun parseTimestampMs(raw: String, zoneId: ZoneId): Long? {
        if (raw.isBlank()) return null
        val isoInstant = runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
        val dateTimeMatch =
            isoInstant ?: dateParsers.firstNotNullOfOrNull { fmt ->
                runCatching { LocalDateTime.parse(raw, fmt).atZone(zoneId).toInstant().toEpochMilli() }.getOrNull()
            }
        return dateTimeMatch ?: dayOnlyParsers.firstNotNullOfOrNull { fmt ->
            runCatching { LocalDate.parse(raw, fmt).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli() }.getOrNull()
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}

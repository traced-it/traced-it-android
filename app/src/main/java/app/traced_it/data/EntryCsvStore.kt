package app.traced_it.data

import android.content.Context
import app.traced_it.R
import app.traced_it.data.database.Entry
import app.traced_it.data.database.units
import dagger.hilt.android.qualifiers.ApplicationContext
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVParser
import org.apache.commons.csv.CSVPrinter
import org.apache.commons.csv.CSVRecord
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.getValue

sealed interface EntryParseResult {
    data class Succeeded(val entry: Entry) : EntryParseResult
    data class Failed(val message: String) : EntryParseResult
}

data class EntryListParseResult(val entries: List<Entry>, val skippedCount: Int = 0, val message: String? = null)

@Singleton
class EntryCsvStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val csvDateFormat by lazy { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US) }
    private val oldCsvDateFormat by lazy { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US) }

    private val unitsById by lazy { units.associateBy { it.id } }
    private val unitsByName by lazy { units.associateBy { it.getName(context.resources) } }

    fun createParser(reader: InputStreamReader): CSVParser =
        CSVFormat.DEFAULT.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .build()
            .parse(reader)

    fun hasUuidColumn(parser: CSVParser): Boolean =
        parser.headerNames.contains(Columns.UUID)

    fun parseRecord(record: CSVRecord): EntryParseResult {
        val amountUnitRaw = try {
            record.get(Columns.AMOUNT_UNIT)
        } catch (_: IllegalArgumentException) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_missing, Columns.AMOUNT_UNIT),
            )
        }
        if (amountUnitRaw.isNullOrEmpty()) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_empty, Columns.AMOUNT_UNIT),
            )
        }
        val amountUnit = unitsById[amountUnitRaw] ?: unitsByName[amountUnitRaw]
        if (amountUnit == null) {
            return EntryParseResult.Failed(
                context.resources.getString(
                    R.string.list_import_failed_column_choice_unknown,
                    Columns.AMOUNT_UNIT,
                    units.joinToString(", ") { "\"${it.id}\"" },
                    amountUnitRaw,
                ),
            )
        }

        val amountRaw = try {
            record.get(Columns.AMOUNT)
        } catch (_: IllegalArgumentException) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_missing, Columns.AMOUNT),
            )
        }
        val amount = amountUnit.deserialize(amountRaw)

        val content = try {
            record.get(Columns.CONTENT)
        } catch (_: IllegalArgumentException) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_missing, Columns.CONTENT),
            )
        }
        if (content.isNullOrEmpty()) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_empty, Columns.CONTENT),
            )
        }

        val createdAtRaw = try {
            record.get(Columns.CREATED_AT)
        } catch (_: IllegalArgumentException) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_missing, Columns.CREATED_AT),
            )
        }
        if (createdAtRaw.isNullOrEmpty()) {
            return EntryParseResult.Failed(
                context.resources.getString(R.string.list_import_failed_column_empty, Columns.CREATED_AT),
            )
        }
        val createdAtDate = try {
            csvDateFormat.parse(createdAtRaw)
        } catch (_: ParseException) {
            null
        } ?: try {
            oldCsvDateFormat.parse(createdAtRaw)
        } catch (_: ParseException) {
            null
        }
        if (createdAtDate == null) {
            return EntryParseResult.Failed(
                context.resources.getString(
                    R.string.list_import_failed_column_parsing_error, Columns.CREATED_AT, createdAtRaw
                ),
            )
        }
        val createdAt = createdAtDate.time

        val uuidRaw = try {
            record.get(Columns.UUID)
        } catch (_: IllegalArgumentException) {
            null
        }
        val uuid = if (uuidRaw != null) {
            try {
                UUID.fromString(uuidRaw)
            } catch (_: IllegalArgumentException) {
                return EntryParseResult.Failed(
                    context.resources.getString(
                        R.string.list_import_failed_column_parsing_error, Columns.UUID, uuidRaw
                    ),
                )
            }
        } else {
            null
        }

        val entry = Entry(
            amount = amount,
            amountUnit = amountUnit,
            content = content,
            createdAt = createdAt,
            uuid = uuid ?: UUID.randomUUID(),
        )
        return EntryParseResult.Succeeded(entry)
    }

    fun parseRecords(records: List<CSVRecord>): EntryListParseResult {
        var failedCount = 0
        var message: String? = null
        val entries = records.mapNotNull { record ->
            when (val parseResult = parseRecord(record)) {
                is EntryParseResult.Succeeded -> parseResult.entry
                is EntryParseResult.Failed -> {
                    failedCount++
                    message = message ?: parseResult.message
                    null
                }
            }
        }
        return EntryListParseResult(entries, failedCount, message)
    }

    fun createPrinter(writer: OutputStreamWriter): CSVPrinter =
        CSVFormat.DEFAULT
            .builder()
            .setHeader(
                Columns.CREATED_AT,
                Columns.CONTENT,
                Columns.AMOUNT_FORMATTED,
                Columns.AMOUNT,
                Columns.AMOUNT_UNIT,
                Columns.UUID,
            )
            .build()
            .print(writer)

    fun formatEntry(entry: Entry): List<String> =
        with(entry) {
            listOf(
                csvDateFormat.format(createdAt),
                content,
                amountUnit.format(context.resources, amount),
                amountUnit.serialize(amount),
                amountUnit.id,
                uuid.toString(),
            )
        }

    private object Columns {
        const val AMOUNT_FORMATTED = "amountFormatted"
        const val AMOUNT_UNIT = "amountUnit"
        const val AMOUNT = "amount"
        const val CONTENT = "content"
        const val CREATED_AT = "createdAt"
        const val UUID = "uuid"
    }
}

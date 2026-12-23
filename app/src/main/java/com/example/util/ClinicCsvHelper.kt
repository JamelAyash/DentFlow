package com.example.util

import com.example.data.model.Gender
import com.example.data.model.Patient

data class CsvImportRow(
    val rowNumber: Int,
    val fileNumber: String,
    val fullName: String,
    val phone: String,
    val age: Long,
    val gender: Gender,
    val allergies: String,
    val medicalNotes: String,
    val isDuplicate: Boolean,
    val error: String?
)

data class CsvImportPreview(
    val validRows: List<CsvImportRow>,
    val duplicateRows: List<CsvImportRow>,
    val errorRows: List<CsvImportRow>
)

object ClinicCsvHelper {
    private const val UTF8_BOM = "\uFEFF"

    fun exportPatientsToExcelCsv(patients: List<Patient>): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine("fileNumber,fullName,phone,age,gender,allergies,medicalNotes,archived,totalChargedSyp,totalPaidSyp")
        for (p in patients) {
            sb.appendLine(
                listOf(
                    escape(p.fileNumber),
                    escape(p.fullName),
                    escape(p.phone),
                    p.age.toString(),
                    p.gender,
                    escape(p.allergies),
                    escape(p.medicalNotes),
                    p.archived.toString(),
                    p.totalChargedSyp.toString(),
                    p.totalPaidSyp.toString()
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun parseAndValidatePatientsCsv(
        rawContent: String,
        existingPatients: List<Patient>
    ): CsvImportPreview {
        val clean = rawContent.removePrefix(UTF8_BOM).trim()
        if (clean.isEmpty()) return CsvImportPreview(emptyList(), emptyList(), emptyList())

        val lines = clean.lines().filter { it.isNotBlank() }
        val existingPhones = existingPatients.map { normalizePhone(it.phone) }.toSet()
        val existingFiles = existingPatients.map { it.fileNumber.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val seenPhones = mutableSetOf<String>()

        val valid = mutableListOf<CsvImportRow>()
        val duplicates = mutableListOf<CsvImportRow>()
        val errors = mutableListOf<CsvImportRow>()

        val startIndex = if (lines.first().lowercase().contains("fullname") || lines.first().contains("الاسم")) 1 else 0

        for (idx in startIndex until lines.size) {
            val cols = parseCsvLine(lines[idx])
            val rowNum = idx + 1
            val fileNo = cols.getOrNull(0)?.trim().orEmpty()
            val name = cols.getOrNull(1)?.trim().orEmpty()
            val phone = cols.getOrNull(2)?.trim().orEmpty()
            val ageRaw = cols.getOrNull(3)?.trim().orEmpty()
            val genderRaw = cols.getOrNull(4)?.trim()?.lowercase().orEmpty()
            val allergies = cols.getOrNull(5)?.trim().orEmpty()
            val notes = cols.getOrNull(6)?.trim().orEmpty()

            val age = ageRaw.toLongOrNull()
            val gender = when (genderRaw) {
                "male", "m", "ذكر" -> Gender.MALE
                "female", "f", "أنثى", "انثى" -> Gender.FEMALE
                else -> if (genderRaw.isBlank()) Gender.FEMALE else null
            }

            val err = when {
                name.length < 2 -> "الاسم مفقود أو قصير"
                phone.length < 6 -> "رقم الهاتف غير صالح"
                ageRaw.isNotBlank() && (age == null || age !in 0..125) -> "العمر غير صالح"
                gender == null -> "الجنس غير معروف"
                else -> null
            }

            val normPhone = normalizePhone(phone)
            val isDup = err == null && (
                normPhone in existingPhones ||
                    normPhone in seenPhones ||
                    (fileNo.isNotBlank() && fileNo.lowercase() in existingFiles)
                )

            val row = CsvImportRow(
                rowNumber = rowNum,
                fileNumber = fileNo,
                fullName = name,
                phone = phone,
                age = age ?: 25L,
                gender = gender ?: Gender.FEMALE,
                allergies = allergies,
                medicalNotes = notes,
                isDuplicate = isDup,
                error = err
            )

            when {
                err != null -> errors.add(row)
                isDup -> duplicates.add(row)
                else -> {
                    seenPhones.add(normPhone)
                    valid.add(row)
                }
            }
        }
        return CsvImportPreview(valid, duplicates, errors)
    }

    private fun normalizePhone(raw: String): String =
        raw.filter(Char::isDigit).takeLast(9)

    private fun escape(value: String): String {
        val v = value.replace("\"", "\"\"")
        return if (v.contains(",") || v.contains("\"") || v.contains("\n")) "\"$v\"" else v
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"'); i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString()); cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }
}

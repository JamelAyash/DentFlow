package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.Appointment

object WhatsAppHelper {

    private val SyrianMobileRegex = Regex("^\\+9639\\d{8}$")

    /**
     * Converts Arabic-Indic digits to ASCII and strips spaces/dashes, preserving a leading '+'.
     */
    fun normalizePhoneInput(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = buildString(trimmed.length) {
            for (ch in trimmed) {
                when (ch) {
                    in '\u0660'..'\u0669' -> append(('0' + (ch - '\u0660')))
                    in '\u06F0'..'\u06F9' -> append(('0' + (ch - '\u06F0')))
                    in '0'..'9' -> append(ch)
                }
            }
        }
        return if (hasPlus) "+$digits" else digits
    }

    /**
     * Strict Syrian mobile validation: +9639XXXXXXXX only (+963 followed by 9 and 8 digits).
     */
    fun isValidSyrianMobile(rawPhone: String): Boolean =
        SyrianMobileRegex.matches(normalizePhoneInput(rawPhone))

    fun normalizePhoneForWhatsApp(rawPhone: String): String? {
        if (rawPhone.isBlank()) return null
        val asciiDigits = buildString(rawPhone.length) {
            for (ch in rawPhone) {
                when (ch) {
                    in '\u0660'..'\u0669' -> append(('0' + (ch - '\u0660')))
                    in '\u06F0'..'\u06F9' -> append(('0' + (ch - '\u06F0')))
                    in '0'..'9' -> append(ch)
                }
            }
        }
        if (asciiDigits.length < 8) return null

        val withoutInternationalPrefix = if (asciiDigits.startsWith("00")) {
            asciiDigits.drop(2)
        } else {
            asciiDigits
        }

        return when {
            // Standard Syrian mobile: 09XXXXXXXX -> 9639XXXXXXXX
            withoutInternationalPrefix.startsWith("09") && withoutInternationalPrefix.length == 10 ->
                "963${withoutInternationalPrefix.drop(1)}"
            // Syrian mobile missing leading zero: 9XXXXXXXX -> 9639XXXXXXXX
            withoutInternationalPrefix.startsWith("9") && withoutInternationalPrefix.length == 9 ->
                "963$withoutInternationalPrefix"
            // Syrian code with accidental extra zero: 96309XXXXXXXX -> 9639XXXXXXXX
            withoutInternationalPrefix.startsWith("9630") && withoutInternationalPrefix.length == 13 ->
                "963${withoutInternationalPrefix.drop(4)}"
            // Syrian landline with leading zero (e.g. 011XXXXXXX) -> 96311XXXXXXX
            withoutInternationalPrefix.startsWith("0") && withoutInternationalPrefix.length == 10 ->
                "963${withoutInternationalPrefix.drop(1)}"
            // Already international format
            else -> withoutInternationalPrefix
        }
    }

    fun buildAppointmentReminderMessage(
        appointment: Appointment,
        clinicName: String,
        isAr: Boolean
    ): String {
        val shortDate = ClinicDateUtils.formatArabicDateShort(appointment.appointmentDate, isAr)
        val longDate = ClinicDateUtils.formatArabicDateLong(appointment.appointmentDate, isAr)
        val dateText = if (shortDate != longDate && (appointment.appointmentDate == ClinicDateUtils.todayIso() || appointment.appointmentDate == ClinicDateUtils.offsetIso(1))) {
            "$shortDate ($longDate)"
        } else {
            longDate
        }
        val timeText = ClinicDateUtils.formatTime12hAr(appointment.timeSlot, isAr)
        val clinicLabel = clinicName.ifBlank { if (isAr) "عيادتنا" else "our clinic" }
        val patientLabel = appointment.patientName.ifBlank { if (isAr) "المراجع الكريم" else "valued patient" }

        return if (isAr) {
            buildString {
                appendLine("مرحباً $patientLabel،")
                appendLine("نودّ تذكيركم بموعدكم في $clinicLabel:")
                appendLine("📅 التاريخ: $dateText")
                appendLine("⏰ الوقت: $timeText")
                if (appointment.procedureType.isNotBlank()) {
                    appendLine("🦷 الإجراء: ${appointment.procedureType}")
                }
                append("يرجى تأكيد حضوركم أو إبلاغنا في حال رغبتكم بتعديل الموعد. مع تمنياتنا لكم بالصحة والعافية.")
            }
        } else {
            buildString {
                appendLine("Hello $patientLabel,")
                appendLine("This is a friendly reminder for your appointment at $clinicLabel:")
                appendLine("📅 Date: $dateText")
                appendLine("⏰ Time: $timeText")
                if (appointment.procedureType.isNotBlank()) {
                    appendLine("🦷 Procedure: ${appointment.procedureType}")
                }
                append("Please confirm your attendance or let us know if you need to reschedule.")
            }
        }
    }

    /**
     * Launches WhatsApp (standard, Business, or browser fallback) with a pre-filled reminder message.
     * Returns null on success, or a localized error message string to display to the user.
     */
    fun openAppointmentReminder(
        context: Context,
        rawPhone: String,
        appointment: Appointment,
        clinicName: String,
        isAr: Boolean
    ): String? {
        val normalized = normalizePhoneForWhatsApp(rawPhone)
            ?: return if (isAr) "لا يوجد رقم هاتف صالح مسجّل لهذا المريض" else "No valid phone number saved for this patient"

        val message = buildAppointmentReminderMessage(appointment, clinicName, isAr)
        val uri = Uri.parse("https://wa.me/$normalized?text=${Uri.encode(message)}")

        val candidatePackages = listOf("com.whatsapp", "com.whatsapp.w4b", null)
        for (pkg in candidatePackages) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    if (pkg != null) setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return null
            } catch (_: ActivityNotFoundException) {
                // Try next handler (WhatsApp Business or default browser/app chooser)
            } catch (_: Exception) {
                // Continue to fallback
            }
        }
        return if (isAr) "تعذّر فتح واتساب على هذا الجهاز" else "Could not open WhatsApp on this device"
    }
}

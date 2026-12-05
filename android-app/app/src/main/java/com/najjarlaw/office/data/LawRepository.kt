package com.najjarlaw.office.data

import org.json.JSONArray
import org.json.JSONObject

class LawRepository(private val client: SupabaseClient) {

    suspend fun loadPortal(): PortalData {
        var connected = true

        val profile = try {
            client.select("profiles", "select=*&limit=1")
                .optJSONObject(0)
                ?.let(::parseProfile)
        } catch (e: Exception) {
            connected = false
            null
        }

        val cases = try {
            client.select("cases", "select=*&order=created_at.desc&limit=50")
                .mapObjects(::parseCase)
        } catch (e: Exception) {
            connected = false
            emptyList()
        }

        val hearings = try {
            client.select("hearings", "select=*,cases(title)&order=scheduled_at.asc&limit=50")
                .mapObjects(::parseHearing)
        } catch (e: Exception) {
            connected = false
            emptyList()
        }

        val documents = try {
            client.select(
                "documents",
                "select=*&is_archived=eq.false&order=created_at.desc&limit=50"
            ).mapObjects(::parseDocument)
        } catch (e: Exception) {
            connected = false
            emptyList()
        }

        val invoices = try {
            client.select("invoices", "select=*&order=created_at.desc&limit=50")
                .mapObjects(::parseInvoice)
        } catch (e: Exception) {
            connected = false
            emptyList()
        }

        return PortalData(
            profile = profile,
            cases = cases,
            hearings = hearings,
            documents = documents,
            invoices = invoices,
            connected = connected
        )
    }

    suspend fun requestConsultation(mode: String, subject: String, details: String): Boolean {
        val userId = client.session?.userId ?: return false
        val payload = JSONObject()
            .put("client_id", userId)
            .put("mode", mode)
            .put("subject", subject)
            .put("details", details)
            .put("status", "requested")
        client.insert("consultations", payload)
        return true
    }

    suspend fun archiveDocument(documentId: String, reason: String) {
        client.rpc(
            "archive_document",
            JSONObject()
                .put("p_document_id", documentId)
                .put("p_reason", reason)
        )
    }

    private fun parseProfile(json: JSONObject) = Profile(
        fullName = json.optString("full_name"),
        phone = json.optString("phone").ifBlank { null },
        email = json.optString("email").ifBlank { null },
        role = json.optString("role", "client")
    )

    private fun parseCase(json: JSONObject) = CaseRecord(
        id = json.optString("id"),
        caseNumber = json.optString("case_number"),
        title = json.optString("title"),
        status = json.optString("status", "active"),
        court = json.optString("court").ifBlank { null },
        progress = json.optInt("progress", 0),
        nextHearingAt = json.optString("next_hearing_at").ifBlank { null }
    )

    private fun parseHearing(json: JSONObject) = HearingRecord(
        id = json.optString("id"),
        caseId = json.optString("case_id").ifBlank { null },
        caseTitle = json.optJSONObject("cases")?.optString("title")?.ifBlank { null },
        scheduledAt = json.optString("scheduled_at"),
        courtroom = json.optString("courtroom").ifBlank { null },
        purpose = json.optString("purpose").ifBlank { null },
        status = json.optString("status", "scheduled")
    )

    private fun parseDocument(json: JSONObject) = DocumentRecord(
        id = json.optString("id"),
        title = json.optString("title"),
        category = json.optString("category", "other"),
        mimeType = json.optString("mime_type").ifBlank { null },
        sizeBytes = json.optLong("size_bytes", 0L),
        isArchived = json.optBoolean("is_archived", false),
        createdAt = json.optString("created_at")
    )

    private fun parseInvoice(json: JSONObject) = InvoiceRecord(
        id = json.optString("id"),
        invoiceNumber = json.optString("invoice_number"),
        total = json.optDouble("total_amount", 0.0),
        paid = json.optDouble("paid_amount", 0.0),
        status = json.optString("status", "unpaid")
    )
}

private fun <T> JSONArray.mapObjects(parser: (JSONObject) -> T): List<T> {
    val result = ArrayList<T>(length())
    for (index in 0 until length()) {
        optJSONObject(index)?.let { result.add(parser(it)) }
    }
    return result
}

package com.najjarlaw.office.data

import org.json.JSONArray
import org.json.JSONObject

class LawRepository(private val client: SupabaseClient) {

    suspend fun loadPortal(): PortalData {
        var connected = true

        val profile = try {
            val userId = client.session?.userId
            val query = if (userId != null) {
                "select=*&id=eq.$userId&limit=1"
            } else {
                "select=*&limit=1"
            }
            client.select("profiles", query)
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

    /** Loads only the signed-in user's profile (used to check approval status). */
    suspend fun loadProfile(): Profile? {
        val userId = client.session?.userId ?: return null
        return client.select("profiles", "select=*&id=eq.$userId&limit=1")
            .optJSONObject(0)
            ?.let(::parseProfile)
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

    suspend fun createCase(
        caseNumber: String,
        title: String,
        court: String,
        status: String
    ): Boolean {
        val userId = client.session?.userId ?: return false
        val payload = JSONObject()
            .put("case_number", caseNumber.trim())
            .put("title", title.trim())
            .put("court", court.trim().ifBlank { JSONObject.NULL })
            .put("status", status)
            .put("client_id", userId)
            .put("created_by", userId)
        client.insert("cases", payload)
        return true
    }

    suspend fun createHearing(
        caseId: String,
        scheduledAt: String,
        courtroom: String,
        purpose: String
    ): Boolean {
        val payload = JSONObject()
            .put("case_id", caseId)
            .put("scheduled_at", scheduledAt)
            .put("courtroom", courtroom.trim().ifBlank { JSONObject.NULL })
            .put("purpose", purpose.trim().ifBlank { JSONObject.NULL })
            .put("status", "scheduled")
        client.insert("hearings", payload)
        return true
    }

    suspend fun createDocument(
        title: String,
        category: String,
        mimeType: String? = null
    ): Boolean {
        val userId = client.session?.userId ?: return false
        val payload = JSONObject()
            .put("owner_id", userId)
            .put("title", title.trim())
            .put("category", category)
            .put("mime_type", mimeType?.ifBlank { null } ?: JSONObject.NULL)
            .put("created_by", userId)
        client.insert("documents", payload)
        return true
    }

    suspend fun createInvoice(
        invoiceNumber: String,
        totalAmount: Double,
        paidAmount: Double,
        status: String
    ): Boolean {
        val userId = client.session?.userId ?: return false
        val payload = JSONObject()
            .put("invoice_number", invoiceNumber.trim())
            .put("client_id", userId)
            .put("total_amount", totalAmount)
            .put("paid_amount", paidAmount)
            .put("status", status)
        client.insert("invoices", payload)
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

    /** Admin only: all accounts, newest first. */
    suspend fun listUsers(): List<Profile> =
        client.select("profiles", "select=*&order=created_at.desc")
            .mapObjects(::parseProfile)

    /** Admin only: approve or reject an account. */
    suspend fun setUserStatus(userId: String, status: String) {
        client.rpc(
            "admin_set_status",
            JSONObject()
                .put("p_target", userId)
                .put("p_status", status)
        )
    }

    /** Admin only: delete an account that has no legal or financial records. */
    suspend fun deleteUser(userId: String) {
        client.rpc(
            "admin_delete_user",
            JSONObject().put("p_target", userId)
        )
    }

    suspend fun updateMyProfile(fullName: String, username: String, phone: String) {
        val payload = JSONObject()
        if (fullName.isNotBlank()) payload.put("p_full_name", fullName.trim())
        if (username.isNotBlank()) payload.put("p_username", username.trim())
        if (phone.isNotBlank()) payload.put("p_phone", phone.trim())
        client.rpc("update_my_profile", payload)
    }

    suspend fun updatePassword(newPassword: String) {
        client.updatePassword(newPassword)
    }

    private fun parseProfile(json: JSONObject) = Profile(
        id = json.optString("id"),
        fullName = json.optString("full_name"),
        username = json.optString("username").ifBlank { null },
        phone = json.optString("phone").ifBlank { null },
        email = json.optString("email").ifBlank { null },
        role = json.optString("role", "client"),
        status = json.optString("status", "approved")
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

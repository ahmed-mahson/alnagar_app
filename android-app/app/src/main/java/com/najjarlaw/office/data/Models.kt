package com.najjarlaw.office.data

data class Profile(
    val fullName: String,
    val phone: String?,
    val email: String?,
    val role: String
)

data class CaseRecord(
    val id: String,
    val caseNumber: String,
    val title: String,
    val status: String,
    val court: String?,
    val progress: Int,
    val nextHearingAt: String?
)

data class HearingRecord(
    val id: String,
    val caseId: String?,
    val caseTitle: String?,
    val scheduledAt: String,
    val courtroom: String?,
    val purpose: String?,
    val status: String
)

data class DocumentRecord(
    val id: String,
    val title: String,
    val category: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val isArchived: Boolean,
    val createdAt: String
)

data class InvoiceRecord(
    val id: String,
    val invoiceNumber: String,
    val total: Double,
    val paid: Double,
    val status: String
)

data class PortalData(
    val profile: Profile?,
    val cases: List<CaseRecord>,
    val hearings: List<HearingRecord>,
    val documents: List<DocumentRecord>,
    val invoices: List<InvoiceRecord>,
    val connected: Boolean
) {
    companion object {
        val Empty = PortalData(
            profile = null,
            cases = emptyList(),
            hearings = emptyList(),
            documents = emptyList(),
            invoices = emptyList(),
            connected = false
        )
    }
}

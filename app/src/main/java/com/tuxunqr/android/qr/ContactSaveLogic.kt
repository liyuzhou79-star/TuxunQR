package com.tuxunqr.android.qr

/**
 * Which "存為聯繫人" prefill a result should offer, if any.
 *
 * A scanned business card already has its own save-as-contact as
 * the primary action. A bare phone number or email address had no
 * way to be saved short of copying it by hand, so those two types
 * get a secondary save action prefilled with the one field they
 * carry. Everything else returns null: SMS keeps its send action
 * (its content is usually one-off), and the remaining types have
 * their own primary actions.
 */
object ContactSaveLogic {

    data class Prefill(
        val name: String?,
        val phone: String?,
        val email: String?
    )

    /** A structured data row for the contact insert intent. */
    enum class RowKind { PHONE, EMAIL, WEBSITE }

    data class ExtraRow(val kind: RowKind, val value: String)

    /**
     * Rows a business-card save should carry beyond the simple
     * name/phone/email extras (which hold only the first phone and
     * first email): every further phone and email, plus the
     * website. Decided here so the Android side only maps kinds to
     * ContactsContract mimetypes. Blank values never become rows.
     */
    fun additionalRows(contact: ScanContent.Contact): List<ExtraRow> {
        val rows = mutableListOf<ExtraRow>()
        contact.phones.drop(1).filter { it.isNotBlank() }
            .forEach { rows += ExtraRow(RowKind.PHONE, it) }
        contact.emails.drop(1).filter { it.isNotBlank() }
            .forEach { rows += ExtraRow(RowKind.EMAIL, it) }
        contact.url?.takeIf { it.isNotBlank() }
            ?.let { rows += ExtraRow(RowKind.WEBSITE, it) }
        return rows
    }

    fun prefillFor(content: ScanContent): Prefill? = when (content) {
        is ScanContent.Phone ->
            content.number.takeIf { it.isNotBlank() }
                ?.let { Prefill(name = null, phone = it, email = null) }
        is ScanContent.Email ->
            // Only the address is a contact field; the scanned
            // subject/body belong to one particular message.
            content.address.takeIf { it.isNotBlank() }
                ?.let { Prefill(name = null, phone = null, email = it) }
        else -> null
    }
}

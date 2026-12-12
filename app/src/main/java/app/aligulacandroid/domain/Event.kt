package app.aligulacandroid.domain

/** A node of Aligulac's event tree: a category, an event or a round. */
data class Event(
    val id: Int,
    val name: String,
    val fullname: String,
    val type: String?,
    /** First and last day of play, as dates in text form, when known. */
    val earliest: String?,
    val latest: String?,
    /** The event this one belongs to; null for a top-level category. */
    val parentId: Int? = null,
)

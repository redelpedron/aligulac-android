package app.aligulacandroid.domain

/** A rating period: the span of play that one ranking list was computed from. */
data class Period(val id: Int, val startDate: String?, val endDate: String?)

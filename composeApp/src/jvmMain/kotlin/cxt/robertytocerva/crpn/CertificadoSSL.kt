package cxt.robertytocerva.crpn

import java.time.LocalDate

data class CertificadoSSL(
    val id: String = "",
    val dominio: String = "",
    val emisor: String = "",
    val fechaEmision: LocalDate? = null,
    val fechaExpiracion: LocalDate? = null,
    val clavePublica: String = "",
    val revocado: Boolean = false
)

package br.com.motoboy.entregas

data class Delivery(
    val id: Long,
    val orderNumber: String,
    val source: String,
    val tracker: String,
    val address: String,
    val amount: String,
    val hasDrink: Boolean,
    val done: Boolean
)

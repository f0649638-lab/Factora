package com.example.core.navigation

object FactoraRoutes {
    const val HOME = "home"
    const val INVOICES = "invoices"
    const val CREATE_INVOICE = "create_invoice?type={type}"
    const val INVOICE_DETAIL = "invoice_detail/{invoiceId}"
    const val PRODUCTS = "products"
    const val REPORTS = "reports"
    const val MORE = "more"
    const val CUSTOMERS = "customers"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val INVENTORY = "inventory"
    const val STORES = "stores"
    const val FACTORIES = "factories"
    const val ACCOUNTING = "accounting"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val HELP = "help"

    fun createInvoice(type: String = "SALES") = "create_invoice?type=$type"
    fun invoiceDetail(invoiceId: Long) = "invoice_detail/$invoiceId"
    fun customerDetail(customerId: Long) = "customer_detail/$customerId"
}

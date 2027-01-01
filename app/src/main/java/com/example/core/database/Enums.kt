package com.example.core.database

enum class BusinessType(val labelFa: String) {
    RETAIL("فروشگاه خرده‌فروشی"),
    WHOLESALE("عمده‌فروشی"),
    FACTORY("کارخانه و تولیدی"),
    COMPANY("شرکت"),
    WORKSHOP("کارگاه"),
    DISTRIBUTOR("پخش و توزیع"),
    OTHER("سایر"),
}

enum class InvoiceType(val labelFa: String, val shortFa: String, val affectsStockOut: Boolean, val affectsStockIn: Boolean) {
    SALES("فاکتور فروش", "فروش", true, false),
    PURCHASE("فاکتور خرید", "خرید", false, true),
    PROFORMA("پیش‌فاکتور", "پیش‌فاکتور", false, false),
    RETURN("فاکتور مرجوعی", "مرجوعی", false, true),
    SERVICE("فاکتور خدمات", "خدمات", false, false),
}

enum class InvoiceStatus(val labelFa: String) {
    DRAFT("پیش‌نویس"),
    PENDING("در انتظار پرداخت"),
    PARTIALLY_PAID("پرداخت جزئی"),
    PAID("تسویه شده"),
    CANCELLED("لغو شده"),
    OVERDUE("سررسید گذشته"),
}

enum class PaymentMethod(val labelFa: String) {
    CASH("نقدی"),
    CARD("کارت‌خوان / کارت‌به‌کارت"),
    BANK_TRANSFER("انتقال بانکی"),
    CHEQUE("چک"),
    CREDIT("نسیه"),
}

enum class CustomerCategory(val labelFa: String) {
    REGULAR("عادی"),
    WHOLESALE("عمده‌فروش"),
    VIP("ویژه (VIP)"),
    CORPORATE("شرکتی / حقوقی"),
}

enum class ProductUnit(val labelFa: String) {
    PIECE("عدد"),
    KILOGRAM("کیلوگرم"),
    GRAM("گرم"),
    METER("متر"),
    LITER("لیتر"),
    BOX("جعبه"),
    PACKAGE("بسته"),
    CUSTOM("واحد دلخواه"),
}

enum class InventoryTxType(val labelFa: String, val isIncoming: Boolean) {
    STOCK_IN("ورود کالا", true),
    STOCK_OUT("خروج کالا", false),
    TRANSFER("انتقال بین انبار", false),
    ADJUSTMENT("اصلاح موجودی", true),
    SALE("فروش فاکتور", false),
    PURCHASE("خرید فاکتور", true),
    RETURN("مرجوعی", true),
    PRODUCTION_CONSUME("مصرف تولید", false),
    PRODUCTION_OUTPUT("تولید محصول", true),
}

enum class ProductionStatus(val labelFa: String) {
    PLANNED("برنامه‌ریزی شده"),
    IN_PROGRESS("در حال تولید"),
    COMPLETED("تکمیل شده"),
    CANCELLED("لغو شده"),
}

enum class ExpenseCategory(val labelFa: String) {
    RENT("اجاره"),
    SALARY("حقوق و دستمزد"),
    TRANSPORTATION("حمل‌ونقل"),
    UTILITIES("قبوض و انرژی"),
    MAINTENANCE("تعمیرات و نگهداری"),
    MARKETING("بازاریابی و تبلیغات"),
    PRODUCTION("هزینه تولید"),
    OTHER("سایر"),
}

enum class AccountType(val labelFa: String) {
    CASH("صندوق نقدی"),
    BANK("حساب بانکی"),
}

enum class FinancialTxType(val labelFa: String, val isIncome: Boolean) {
    SALE_INCOME("درآمد فروش", true),
    PAYMENT_RECEIVED("دریافت از مشتری", true),
    PURCHASE_OUTCOME("پرداخت خرید", false),
    EXPENSE("ثبت هزینه", false),
    PRODUCTION_COST("هزینه تولید", false),
    MANUAL_INCOME("درآمد متفرقه", true),
    MANUAL_OUTCOME("برداشت / پرداخت", false),
}

enum class NotificationKind(val labelFa: String) {
    LOW_STOCK("موجودی کم"),
    OVERDUE_INVOICE("فاکتور معوق"),
    UNPAID_INVOICE("فاکتور تسویه‌نشده"),
    PAYMENT("دریافت / پرداخت"),
    BACKUP("پشتیبان‌گیری"),
    SYNC("همگام‌سازی"),
    PRODUCTION("تولید"),
}

enum class ReportPeriod(val labelFa: String, val days: Int?) {
    TODAY("امروز", 0),
    YESTERDAY("دیروز", 1),
    THIS_WEEK("این هفته", 7),
    THIS_MONTH("این ماه", 30),
    THIS_YEAR("امسال", 365),
    ALL("همه", null),
}

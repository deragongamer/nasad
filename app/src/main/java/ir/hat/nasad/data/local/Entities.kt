package ir.hat.nasad.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val fullName: String,
    val role: String, // "SUPER_ADMIN", "BRANCH_MANAGER", "SELLER", "ACCOUNTANT", "WAREHOUSE_MANAGER"
    val branchId: String,
    val permissions: String, // Comma separated list of permissions: "VIEW_REPORTS", "DELETE_INVOICES", "APPLY_DISCOUNTS", "EDIT_PRICES", "EDIT_PRODUCTS", "MANAGE_USERS", "VIEW_PROFITS", "EXPORT_REPORTS"
    val phone: String = "",
    val twoFactorEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val isDemoUser: Boolean = false
)

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val phone: String,
    val managerId: String
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val barcode: String,
    val qrCode: String,
    val name: String,
    val category: String,
    val brand: String,
    val sku: String,
    val purchasePrice: Double,
    val salePrice: Double,
    val wholesalePrice: Double,
    val vipPrice: Double,
    val stockQuantity: Int,
    val minStockLevel: Int,
    val imageUri: String,
    val warehouseLocation: String,
    val description: String,
    val productionDate: String, // Jalali string or standard date
    val expirationDate: String,
    val supplierId: String,
    val taxPercentage: Double
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val nationalId: String,
    val birthday: String,
    val notes: String,
    val points: Int = 0,
    val isVip: Boolean = false,
    val totalDebt: Double = 0.0,
    val totalCredit: Double = 0.0
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val totalDebt: Double = 0.0
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val barcode: String,
    val qrCode: String,
    val customerId: String?,
    val sellerId: String,
    val branchId: String,
    val timestamp: Long,
    val totalAmount: Double,
    val discountAmount: Double,
    val taxAmount: Double,
    val paymentMethod: String, // "CASH", "CARD", "MIXED"
    val paymentDetails: String, // JSON or formatted text of split payment details
    val status: String, // "COMPLETED", "DRAFT", "RETURNED", "CANCELLED", "HOLD"
    val isSynced: Boolean = false
)

@Entity(tableName = "invoice_items")
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: String,
    val productBarcode: String,
    val productName: String,
    val quantity: Int,
    val salePrice: Double,
    val purchasePrice: Double, // Kept to calculate exact profit later
    val taxPercentage: Double
)

@Entity(tableName = "inventory_transactions")
data class InventoryTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productBarcode: String,
    val type: String, // "COUNT", "ADJUST", "TRANSFER_IN", "TRANSFER_OUT", "DAMAGED", "LOST", "EXPIRED", "WASTE"
    val quantity: Int,
    val fromBranchId: String,
    val toBranchId: String,
    val notes: String,
    val timestamp: Long,
    val userId: String
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "RENT", "ELECTRICITY", "WATER", "SALARY", "MISC"
    val amount: Double,
    val description: String,
    val timestamp: Long,
    val branchId: String,
    val registeredBy: String
)

@Entity(tableName = "checks")
data class CheckEntity(
    @PrimaryKey val id: String,
    val checkNumber: String,
    val bankName: String,
    val amount: Double,
    val type: String, // "RECEIVABLE", "PAYABLE"
    val ownerName: String,
    val dueDate: String, // Persian date
    val status: String, // "PENDING", "PASSED", "BOUNCED"
    val notes: String
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val userId: String,
    val username: String,
    val actionType: String, // "LOGIN", "LOGOUT", "PRODUCT_CREATE", "PRODUCT_EDIT", "PRICE_CHANGE", "INVOICE_CREATE", "INVOICE_DELETE", "DISCOUNT_OP", "USER_MANAGE"
    val description: String,
    val ipAddress: String = "127.0.0.1"
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderId: String,
    val senderName: String,
    val receiverId: String?, // Null means broadcast to all
    val messageText: String,
    val imageUrl: String? = null,
    val fileUrl: String? = null,
    val timestamp: Long,
    val isSynced: Boolean = false
)

@Entity(tableName = "cash_box_sessions")
data class CashBoxSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val branchId: String,
    val userId: String,
    val startTime: Long,
    val endTime: Long? = null,
    val startBalance: Double,
    val endBalance: Double? = null,
    val systemExpectedBalance: Double? = null,
    val shortage: Double = 0.0,
    val excess: Double = 0.0,
    val notes: String = ""
)

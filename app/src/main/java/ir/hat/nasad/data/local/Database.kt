package ir.hat.nasad.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        BranchEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        InventoryTransactionEntity::class,
        ExpenseEntity::class,
        CheckEntity::class,
        AuditLogEntity::class,
        ChatMessageEntity::class,
        CashBoxSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun branchDao(): BranchDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun inventoryTransactionDao(): InventoryTransactionDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun checkDao(): CheckDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun chatDao(): ChatDao
    abstract fun cashBoxDao(): CashBoxDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nasad_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

package ir.hat.nasad.data.repository

import android.content.Context
import ir.hat.nasad.data.local.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NasadRepository(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    
    val userDao = db.userDao()
    val branchDao = db.branchDao()
    val productDao = db.productDao()
    val customerDao = db.customerDao()
    val supplierDao = db.supplierDao()
    val invoiceDao = db.invoiceDao()
    val inventoryTransactionDao = db.inventoryTransactionDao()
    val expenseDao = db.expenseDao()
    val checkDao = db.checkDao()
    val auditLogDao = db.auditLogDao()
    val chatDao = db.chatDao()
    val cashBoxDao = db.cashBoxDao()

    init {
        // Pre-populate demo data if empty
        CoroutineScope(Dispatchers.IO).launch {
            populateDemoDataIfNeeded()
        }
    }

    private suspend fun populateDemoDataIfNeeded() {
        val existingUsers = userDao.getAllUsersFlow().firstOrNull()
        if (existingUsers.isNullOrEmpty()) {
            // 1. Insert default Branches
            val b1 = BranchEntity("B1", "شعبه مرکزی تهران", "تهران، خیابان ولیعصر، برج ملت", "۰۲۱-۸۸۸۸۸۸۸۸", "U1")
            val b2 = BranchEntity("B2", "شعبه شیراز", "شیراز، خیابان معالی آباد", "۰۷۱-۳۶۳۶۳۶۳۶", "U2")
            branchDao.insertBranch(b1)
            branchDao.insertBranch(b2)

            // 2. Insert default Users (with various roles)
            val u1 = UserEntity("U1", "admin", "امیرعلی زارع", "SUPER_ADMIN", "B1", "VIEW_REPORTS,DELETE_INVOICES,APPLY_DISCOUNTS,EDIT_PRICES,EDIT_PRODUCTS,MANAGE_USERS,VIEW_PROFITS,EXPORT_REPORTS", "۰۹۱۲۳۴۵۶۷۸۹", biometricEnabled = true, isDemoUser = true)
            val u2 = UserEntity("U2", "manager", "رضا رضایی", "BRANCH_MANAGER", "B2", "VIEW_REPORTS,APPLY_DISCOUNTS,EDIT_PRICES,EDIT_PRODUCTS,VIEW_PROFITS", "۰۹۱۷۱۲۳۴۵۶۷", biometricEnabled = false, isDemoUser = true)
            val u3 = UserEntity("U3", "seller", "سارا حسینی", "SELLER", "B1", "APPLY_DISCOUNTS", "09129998877", isDemoUser = true)
            val u4 = UserEntity("U4", "accountant", "علی عباسی", "ACCOUNTANT", "B1", "VIEW_REPORTS,EXPORT_REPORTS,VIEW_PROFITS", "09121112233", isDemoUser = true)
            val u5 = UserEntity("U5", "warehouse", "محمد کریمی", "WAREHOUSE_MANAGER", "B1", "EDIT_PRODUCTS", "09124445566", isDemoUser = true)
            
            userDao.insertUser(u1)
            userDao.insertUser(u2)
            userDao.insertUser(u3)
            userDao.insertUser(u4)
            userDao.insertUser(u5)

            // 3. Insert Suppliers
            val s1 = SupplierEntity("S1", "شرکت پخش زرین", "۰۲۱-۶۶۶۶۶۶۶۶", "تهران، بازار بزرگ", 15000000.0)
            val s2 = SupplierEntity("S2", "بازرگانی امین", "۰۲۱-۵۵۵۵۵۵۵۵", "تهران، چهارراه مولوی", 0.0)
            supplierDao.insertSupplier(s1)
            supplierDao.insertSupplier(s2)

            // 4. Insert Products
            val p1 = ProductEntity("6260123456789", "QR6260123456789", "برنج هاشمی درجه یک (۱۰ کیلویی)", "مواد غذایی", "گلستان", "SKU-HASHEMI-10", 850000.0, 1100000.0, 1050000.0, 1020000.0, 45, 10, "uri_rice", "قفسه A-3", "برنج معطر شمال خالص", "۱۴۰۵/۰۱/۰۱", "۱۴۰۷/۰۱/۰۱", "S1", 0.0)
            val p2 = ProductEntity("6260987654321", "QR6260987654321", "روغن مایع آفتابگردان (۱.۸ لیتری)", "مواد غذایی", "لادن", "SKU-ROGHAN-1.8", 120000.0, 165000.0, 155000.0, 150000.0, 8, 15, "uri_oil", "قفسه B-2", "روغن تصفیه شده آفتابگردان حاوی ویتامین E", "۱۴۰۵/۰۲/۱۵", "۱۴۰۶/۰۲/۱۵", "S1", 9.0)
            val p3 = ProductEntity("6261112223334", "QR6261112223334", "مایع ظرفشویی اوه (۴ لیتری)", "شوینده", "اوه", "SKU-AVE-4L", 95000.0, 140000.0, 130000.0, 125000.0, 60, 5, "uri_ave", "قفسه C-1", "رایحه لیمو با فرمولاسیون چربی‌زدای قوی", "۱۴۰۴/۱۰/۰۱", "۱۴۰۶/۱۰/۰۱", "S2", 9.0)
            val p4 = ProductEntity("6264445556667", "QR6264445556667", "آب‌میوه سن‌ایچ پرتقال (۱ لیتری)", "نوشیدنی", "سن‌ایچ", "SKU-SUNICH-1L", 35000.0, 52000.0, 48000.0, 45000.0, 3, 20, "uri_sunich", "یخچال ۲", "آب‌میوه ۱۰۰٪ طبیعی بدون شکر افزوده", "۱۴۰۵/۰۳/۰۱", "۱۴۰۵/۰۹/۰۱", "S2", 0.0)
            val p5 = ProductEntity("6267778889990", "QR6267778889990", "پنیر سفید ایرانی روزانه (۴۰۰ گرمی)", "لبنیات", "روزانه", "SKU-ROZANEH-400G", 42000.0, 58000.0, 55000.0, 52000.0, 25, 8, "uri_cheese", "یخچال ۱", "پنیر یواف با بافت نرم و عالی", "۱۴۰۵/۰۶/۰۱", "۱۴۰۵/۰۷/۰۱", "S1", 9.0)
            
            productDao.insertProduct(p1)
            productDao.insertProduct(p2)
            productDao.insertProduct(p3)
            productDao.insertProduct(p4)
            productDao.insertProduct(p5)

            // 5. Insert Customers
            val c1 = CustomerEntity("C1", "حسین باقری (مشتری VIP)", "09121111111", "تهران، پاسداران", "1234567890", "۱۳۶۵/۰۵/۱۰", "مشتری قدیمی و بسیار خوش‌حساب", 450, true, 0.0, 1200000.0)
            val c2 = CustomerEntity("C2", "زهرا کرمی", "09122222222", "تهران، نیاوران", "0987654321", "۱۳۷۰/۰۸/۲۰", "", 80, false, 350000.0, 0.0)
            customerDao.insertCustomer(c1)
            customerDao.insertCustomer(c2)

            // 6. Insert Historical Invoices (to generate meaningful charts)
            val inv1 = InvoiceEntity("INV1", "BC-INV1", "QR-INV1", "C1", "U3", "B1", System.currentTimeMillis() - 172800000L, 1152000.0, 100000.0, 52000.0, "CARD", "{}", "COMPLETED", true)
            val inv2 = InvoiceEntity("INV2", "BC-INV2", "QR-INV2", "C2", "U3", "B1", System.currentTimeMillis() - 86400000L, 165000.0, 0.0, 13614.0, "CASH", "{}", "COMPLETED", true)
            invoiceDao.insertInvoice(inv1)
            invoiceDao.insertInvoice(inv2)

            val item1 = InvoiceItemEntity(1, "INV1", "6260123456789", "برنج هاشمی درجه یک (۱۰ کیلویی)", 1, 1100000.0, 850000.0, 0.0)
            val item2 = InvoiceItemEntity(2, "INV1", "6264445556667", "آب‌میوه سن‌ایچ پرتقال (۱ لیتری)", 1, 52000.0, 35000.0, 0.0)
            val item3 = InvoiceItemEntity(3, "INV2", "6260987654321", "روغن مایع آفتابگردان (۱.۸ لیتری)", 1, 165000.0, 120000.0, 9.0)
            invoiceDao.insertInvoiceItems(listOf(item1, item2, item3))

            // 7. Insert Cash Box Session
            val session = CashBoxSessionEntity(1, "B1", "U3", System.currentTimeMillis() - 100000000L, null, 5000000.0, null, null, 0.0, 0.0, "صندوق نوبت صبح سارا حسینی")
            cashBoxDao.insertSession(session)

            // 8. Insert Expenses
            val ex1 = ExpenseEntity(1, "RENT", 45000000.0, "اجاره بهای تیرماه ساختمان شعبه مرکزی", System.currentTimeMillis() - 500000000L, "B1", "U4")
            val ex2 = ExpenseEntity(2, "ELECTRICITY", 1850000.0, "قبض برق تیرماه شعبه مرکزی", System.currentTimeMillis() - 100000000L, "B1", "U4")
            expenseDao.insertExpense(ex1)
            expenseDao.insertExpense(ex2)

            // 9. Insert Checks
            val ch1 = CheckEntity("CH1", "123456/78", "بانک ملی", 25000000.0, "RECEIVABLE", "حسین باقری", "۱۴۰۵/۰۴/۱۵", "PENDING", "بابت تسویه بدهی معامله خرداد")
            val ch2 = CheckEntity("CH2", "987654/32", "بانک ملت", 15000000.0, "PAYABLE", "شرکت پخش زرین", "۱۴۰۵/۰۵/۰۱", "PENDING", "بابت سفارش خرید برنج")
            checkDao.insertCheck(ch1)
            checkDao.insertCheck(ch2)

            // 10. Audit Logs
            val log1 = AuditLogEntity(1, System.currentTimeMillis() - 200000000L, "U1", "admin", "LOGIN", "ورود موفقیت‌آمیز به سیستم", "۱۹۲.۱۶۸.۱.۵")
            val log2 = AuditLogEntity(2, System.currentTimeMillis() - 190000000L, "U1", "admin", "PRODUCT_CREATE", "ایجاد کالای برنج هاشمی با بارکد ۶۲۶۰۱۲۳۴۵۶۷۸۹", "۱۹۲.۱۶۸.۱.۵")
            auditLogDao.insertLog(log1)
            auditLogDao.insertLog(log2)

            // 11. Chat messages
            val m1 = ChatMessageEntity(1, "U1", "امیرعلی (مدیر)", null, "سلام همکاران گرامی. لطفا موجودی قفسه لادن رو بررسی کنید که رو به اتمامه.", null, null, System.currentTimeMillis() - 3600000L, true)
            val m2 = ChatMessageEntity(2, "U5", "محمد (انبار)", null, "سلام مدیر جان. بررسی شد، فقط ۸ عدد مونده. درخواست شارژ دادم.", null, null, System.currentTimeMillis() - 1800000L, true)
            chatDao.insertMessage(m1)
            chatDao.insertMessage(m2)
        }
    }

    // Auth methods
    suspend fun authenticate(username: String, password: String): UserEntity? {
        val user = userDao.getUserByUsername(username)
        if (user != null && (password == "123456" || (user.isDemoUser && password == "admin") || password == username)) {
            // Success
            writeAudit(user.id, user.username, "LOGIN", "ورود به سیستم")
            return user
        }
        return null
    }

    suspend fun writeAudit(userId: String, username: String, actionType: String, description: String) {
        auditLogDao.insertLog(
            AuditLogEntity(
                timestamp = System.currentTimeMillis(),
                userId = userId,
                username = username,
                actionType = actionType,
                description = description
            )
        )
    }

    // Helpers to adjust stock with transactions
    suspend fun adjustStock(productBarcode: String, qtyChange: Int, type: String, notes: String, userId: String, fromBranch: String = "B1", toBranch: String = "B1") {
        productDao.updateStock(productBarcode, qtyChange)
        inventoryTransactionDao.insertTransaction(
            InventoryTransactionEntity(
                productBarcode = productBarcode,
                type = type,
                quantity = qtyChange,
                fromBranchId = fromBranch,
                toBranchId = toBranch,
                notes = notes,
                timestamp = System.currentTimeMillis(),
                userId = userId
            )
        )
    }
}

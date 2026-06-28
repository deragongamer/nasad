package ir.hat.nasad.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.hat.nasad.data.api.GeminiClient
import ir.hat.nasad.data.local.*
import ir.hat.nasad.data.repository.NasadRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class NasadViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NasadRepository(application)
    private val geminiClient = GeminiClient()

    // Auth State
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    // Navigation State
    private val _currentScreen = MutableStateFlow("splash")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    // DB Flow States
    val users = repository.userDao.getAllUsersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val branches = repository.branchDao.getAllBranchesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products = repository.productDao.getAllProductsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers = repository.customerDao.getAllCustomersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers = repository.supplierDao.getAllSuppliersFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices = repository.invoiceDao.getAllInvoicesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions = repository.inventoryTransactionDao.getAllTransactionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses = repository.expenseDao.getAllExpensesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val checks = repository.checkDao.getAllChecksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs = repository.auditLogDao.getAllLogsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages = repository.chatDao.getAllMessagesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashSessions = repository.cashBoxDao.getAllSessionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cash Box Session Active State
    private val _activeCashSession = MutableStateFlow<CashBoxSessionEntity?>(null)
    val activeCashSession: StateFlow<CashBoxSessionEntity?> = _activeCashSession.asStateFlow()

    // Basket / POS State
    private val _basketItems = MutableStateFlow<List<BasketItem>>(emptyList())
    val basketItems: StateFlow<List<BasketItem>> = _basketItems.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomer: StateFlow<CustomerEntity?> = _selectedCustomer.asStateFlow()

    private val _discountAmount = MutableStateFlow(0.0)
    val discountAmount: StateFlow<Double> = _discountAmount.asStateFlow()

    private val _paymentMethod = MutableStateFlow("CARD") // "CASH", "CARD", "MIXED"
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    // Smart Alerts List
    private val _smartAlerts = MutableStateFlow<List<SmartAlert>>(emptyList())
    val smartAlerts: StateFlow<List<SmartAlert>> = _smartAlerts.asStateFlow()

    // AI Assistant State
    private val _aiResponse = MutableStateFlow<String?>(null)
    val aiResponse: StateFlow<String?> = _aiResponse.asStateFlow()
    
    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    init {
        checkActiveSession()
        generateSmartAlerts()
    }

    private fun checkActiveSession() {
        viewModelScope.launch {
            _activeCashSession.value = repository.cashBoxDao.getActiveSession()
        }
    }

    fun generateSmartAlerts() {
        viewModelScope.launch {
            val alerts = mutableListOf<SmartAlert>()
            // 1. Check stock
            products.value.forEach { p ->
                if (p.stockQuantity <= p.minStockLevel) {
                    alerts.add(SmartAlert("کالای ${p.name} دارای موجودی بحرانی (${p.stockQuantity} عدد) است.", "LOW_STOCK", "موجودی کالا پایین‌تر از حد مجاز انبار است. سفارش خرید صادر شود."))
                }
                if (p.salePrice < p.purchasePrice) {
                    alerts.add(SmartAlert("قیمت فروش ${p.name} کمتر از قیمت خرید است!", "PRICE_ERROR", "قیمت خرید: ${p.purchasePrice} ریال | قیمت فروش: ${p.salePrice} ریال."))
                }
            }
            // 2. Check customer debt
            customers.value.forEach { c ->
                if (c.totalDebt > 1000000.0) {
                    alerts.add(SmartAlert("بدهی مشتری ${c.name} به بیش از ۱۰,۰۰۰,۰۰۰ ریال رسیده است.", "CUSTOMER_DEBT", "مجموع بدهی فعلی: ${c.totalDebt} ریال. پیگیری تماس ضروری است."))
                }
            }
            // 3. Check bank checks
            checks.value.forEach { ch ->
                if (ch.status == "PENDING") {
                    alerts.add(SmartAlert("سررسید چک شماره ${ch.checkNumber} (${ch.bankName}) نزدیک است.", "CHECK_DUE", "تاریخ سررسید: ${ch.dueDate} | مبلغ: ${ch.amount} ریال."))
                }
            }
            _smartAlerts.value = alerts
        }
    }

    // Auth Actions
    fun login(username: String, pword: String) {
        viewModelScope.launch {
            val user = repository.authenticate(username, pword)
            if (user != null) {
                _currentUser.value = user
                _loginError.value = null
                _currentScreen.value = "dashboard"
                generateSmartAlerts()
            } else {
                _loginError.value = "نام کاربری یا کلمه عبور نادرست است."
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _currentUser.value?.let {
                repository.writeAudit(it.id, it.username, "LOGOUT", "خروج از سیستم")
            }
            _currentUser.value = null
            _currentScreen.value = "login"
        }
    }

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    // Product Actions
    fun addProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.productDao.insertProduct(product)
            repository.writeAudit(
                _currentUser.value?.id ?: "SYSTEM",
                _currentUser.value?.username ?: "system",
                "PRODUCT_CREATE",
                "ایجاد کالای ${product.name}"
            )
            generateSmartAlerts()
        }
    }

    fun editProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.productDao.updateProduct(product)
            repository.writeAudit(
                _currentUser.value?.id ?: "SYSTEM",
                _currentUser.value?.username ?: "system",
                "PRODUCT_EDIT",
                "ویرایش کالای ${product.name}"
            )
            generateSmartAlerts()
        }
    }

    fun deleteProduct(barcode: String) {
        viewModelScope.launch {
            val p = repository.productDao.getProductByBarcode(barcode)
            repository.productDao.deleteProduct(barcode)
            p?.let {
                repository.writeAudit(
                    _currentUser.value?.id ?: "SYSTEM",
                    _currentUser.value?.username ?: "system",
                    "PRODUCT_EDIT",
                    "حذف کالای ${it.name}"
                )
            }
            generateSmartAlerts()
        }
    }

    fun adjustStock(productBarcode: String, qtyChange: Int, type: String, notes: String, userId: String) {
        viewModelScope.launch {
            val p = repository.productDao.getProductByBarcode(productBarcode)
            if (p != null) {
                val newQty = p.stockQuantity + qtyChange
                repository.productDao.updateProduct(p.copy(stockQuantity = newQty))
                
                repository.inventoryTransactionDao.insertTransaction(
                    InventoryTransactionEntity(
                        productBarcode = productBarcode,
                        quantity = qtyChange,
                        type = type,
                        timestamp = System.currentTimeMillis(),
                        notes = notes,
                        fromBranchId = _currentUser.value?.branchId ?: "B1",
                        toBranchId = _currentUser.value?.branchId ?: "B1",
                        userId = userId
                    )
                )
                
                repository.writeAudit(
                    userId,
                    _currentUser.value?.username ?: "system",
                    "INVENTORY_ADJUST",
                    "تعدیل موجودی کالای ${p.name} به تعداد ${qtyChange}"
                )
                generateSmartAlerts()
            }
        }
    }

    // Customer Actions
    fun addCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.customerDao.insertCustomer(customer)
            repository.writeAudit(
                _currentUser.value?.id ?: "SYSTEM",
                _currentUser.value?.username ?: "system",
                "USER_MANAGE",
                "ایجاد مشتری ${customer.name}"
            )
            generateSmartAlerts()
        }
    }

    fun deleteCustomer(id: String) {
        viewModelScope.launch {
            repository.customerDao.deleteCustomer(id)
        }
    }

    // Supplier Actions
    fun addSupplier(supplier: SupplierEntity) {
        viewModelScope.launch {
            repository.supplierDao.insertSupplier(supplier)
        }
    }

    fun deleteSupplier(id: String) {
        viewModelScope.launch {
            repository.supplierDao.deleteSupplier(id)
        }
    }

    // Branch Actions
    fun addBranch(branch: BranchEntity) {
        viewModelScope.launch {
            repository.branchDao.insertBranch(branch)
        }
    }

    // Check Actions
    fun addCheck(check: CheckEntity) {
        viewModelScope.launch {
            repository.checkDao.insertCheck(check)
            generateSmartAlerts()
        }
    }

    fun updateCheck(check: CheckEntity) {
        viewModelScope.launch {
            repository.checkDao.updateCheck(check)
            generateSmartAlerts()
        }
    }

    // Expenses Actions
    fun addExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.expenseDao.insertExpense(expense)
        }
    }

    // Chat Actions
    fun sendChatMessage(text: String, receiverId: String? = null) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val message = ChatMessageEntity(
                senderId = user.id,
                senderName = user.fullName,
                receiverId = receiverId,
                messageText = text,
                timestamp = System.currentTimeMillis(),
                isSynced = true
            )
            repository.chatDao.insertMessage(message)
        }
    }

    // Cash Box Actions
    fun openCashBox(startBalance: Double, notes: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val session = CashBoxSessionEntity(
                branchId = user.branchId,
                userId = user.id,
                startTime = System.currentTimeMillis(),
                startBalance = startBalance,
                notes = notes
            )
            repository.cashBoxDao.insertSession(session)
            checkActiveSession()
        }
    }

    fun closeCashBox(endBalance: Double, notes: String) {
        viewModelScope.launch {
            val active = _activeCashSession.value ?: return@launch
            val expected = active.startBalance + calculateTotalCashInvoices()
            val shortage = if (endBalance < expected) expected - endBalance else 0.0
            val excess = if (endBalance > expected) endBalance - expected else 0.0

            val updated = active.copy(
                endTime = System.currentTimeMillis(),
                endBalance = endBalance,
                systemExpectedBalance = expected,
                shortage = shortage,
                excess = excess,
                notes = notes
            )
            repository.cashBoxDao.updateSession(updated)
            _activeCashSession.value = null
            checkActiveSession()
        }
    }

    private fun calculateTotalCashInvoices(): Double {
        // Find invoices made during active cash session with paymentMethod = CASH
        val active = _activeCashSession.value ?: return 0.0
        return invoices.value.filter {
            it.timestamp >= active.startTime && it.paymentMethod == "CASH" && it.status == "COMPLETED"
        }.sumOf { it.totalAmount }
    }

    // POS / Basket Actions
    fun addToBasket(product: ProductEntity) {
        val current = _basketItems.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.product.barcode == product.barcode }
        if (existingIndex >= 0) {
            val item = current[existingIndex]
            current[existingIndex] = item.copy(quantity = item.quantity + 1)
        } else {
            current.add(BasketItem(product, 1))
        }
        _basketItems.value = current
    }

    fun removeFromBasket(barcode: String) {
        val current = _basketItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.barcode == barcode }
        if (index >= 0) {
            val item = current[index]
            if (item.quantity > 1) {
                current[index] = item.copy(quantity = item.quantity - 1)
            } else {
                current.removeAt(index)
            }
        }
        _basketItems.value = current
    }

    fun setDiscount(amount: Double) {
        _discountAmount.value = amount
    }

    fun setPaymentMethod(method: String) {
        _paymentMethod.value = method
    }

    fun selectCustomer(customer: CustomerEntity?) {
        _selectedCustomer.value = customer
    }

    fun clearPOS() {
        _basketItems.value = emptyList()
        _selectedCustomer.value = null
        _discountAmount.value = 0.0
        _paymentMethod.value = "CARD"
    }

    fun submitInvoice() {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val items = _basketItems.value
            if (items.isEmpty()) return@launch

            val totalNoTax = items.sumOf { it.product.salePrice * it.quantity }
            val taxTotal = items.sumOf { (it.product.salePrice * it.quantity) * (it.product.taxPercentage / 100.0) }
            val totalToPay = totalNoTax + taxTotal - _discountAmount.value

            val invoiceId = "INV-${UUID.randomUUID().toString().take(6).uppercase()}"
            val invoice = InvoiceEntity(
                id = invoiceId,
                barcode = "BC-$invoiceId",
                qrCode = "QR-$invoiceId",
                customerId = _selectedCustomer.value?.id,
                sellerId = user.id,
                branchId = user.branchId,
                timestamp = System.currentTimeMillis(),
                totalAmount = totalToPay,
                discountAmount = _discountAmount.value,
                taxAmount = taxTotal,
                paymentMethod = _paymentMethod.value,
                paymentDetails = "{}",
                status = "COMPLETED",
                isSynced = true
            )

            val invoiceItems = items.map {
                InvoiceItemEntity(
                    invoiceId = invoiceId,
                    productBarcode = it.product.barcode,
                    productName = it.product.name,
                    quantity = it.quantity,
                    salePrice = it.product.salePrice,
                    purchasePrice = it.product.purchasePrice,
                    taxPercentage = it.product.taxPercentage
                )
            }

            // Save to DB
            repository.invoiceDao.insertInvoice(invoice)
            repository.invoiceDao.insertInvoiceItems(invoiceItems)

            // Update Stock
            items.forEach {
                repository.productDao.updateStock(it.product.barcode, -it.quantity)
            }

            // Write Audit Log
            repository.writeAudit(
                user.id,
                user.username,
                "INVOICE_CREATE",
                "ثبت فاکتور فروش $invoiceId به مبلغ $totalToPay ریال"
            )

            // Smart check for customer loyalty points
            _selectedCustomer.value?.let { customer ->
                val addedPoints = (totalToPay / 100000).toInt() // 1 point for each 100k
                repository.customerDao.updateCustomer(customer.copy(points = customer.points + addedPoints))
            }

            clearPOS()
            generateSmartAlerts()
        }
    }

    fun deleteInvoice(invoiceId: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val inv = repository.invoiceDao.getInvoiceById(invoiceId) ?: return@launch
            val items = repository.invoiceDao.getItemsForInvoice(invoiceId)

            // Return stock
            items.forEach {
                repository.productDao.updateStock(it.productBarcode, it.quantity)
            }

            repository.invoiceDao.deleteInvoice(invoiceId)
            repository.invoiceDao.deleteInvoiceItems(invoiceId)

            repository.writeAudit(
                user.id,
                user.username,
                "INVOICE_DELETE",
                "حذف فاکتور $invoiceId به دلیل لغو خرید"
            )
            generateSmartAlerts()
        }
    }

    // AI Assistant Action
    fun askAiAssistant(query: String) {
        _aiLoading.value = true
        viewModelScope.launch {
            // Build business context for the prompt
            val prodSummary = products.value.take(10).joinToString("\n") { 
                "- ${it.name}: موجودی ${it.stockQuantity} (حداقل ${it.minStockLevel})، فروش ${it.salePrice}، خرید ${it.purchasePrice}"
            }
            val invoicesSum = invoices.value.size
            val salesTotal = invoices.value.sumOf { it.totalAmount }
            
            val systemInstruction = """
                شما یک دستیار هوشمند تجاری و حسابداری برای اپلیکیشن مدیریت فروشگاه "نسد" (Nasad) هستید.
                پاسخ‌ها باید کاملاً کاربردی، مختصر، به زبان فارسی و همراه با پیشنهادات دقیق مالی و خرید یا مدیریت انبار باشند.
                از لحن بسیار حرفه‌ای و اداری استفاده کنید.
                اطلاعات فروشگاه:
                تعداد کل فاکتورها: $invoicesSum فاکتور
                مجموع فروش کل: $salesTotal ریال
                برخی کالاها:
                $prodSummary
            """.trimIndent()

            val response = geminiClient.analyzeBusiness(query, systemInstruction)
            _aiResponse.value = response
            _aiLoading.value = false
        }
    }

    // Checking Permissions
    fun hasPermission(permission: String): Boolean {
        val user = _currentUser.value ?: return false
        if (user.role == "SUPER_ADMIN") return true
        return user.permissions.split(",").contains(permission)
    }
}

data class BasketItem(
    val product: ProductEntity,
    val quantity: Int
)

data class SmartAlert(
    val title: String,
    val type: String, // "LOW_STOCK", "PRICE_ERROR", "CUSTOMER_DEBT", "CHECK_DUE"
    val description: String
)

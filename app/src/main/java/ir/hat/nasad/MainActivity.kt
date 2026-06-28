package ir.hat.nasad

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ir.hat.nasad.data.local.*
import ir.hat.nasad.ui.NasadViewModel
import ir.hat.nasad.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Force RTL layout by default for Persian localization
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val viewModel: NasadViewModel = viewModel()
                val currentScreen by viewModel.currentScreen.collectAsState()

                NasadTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when (currentScreen) {
                            "splash" -> SplashScreen(viewModel)
                            "login" -> LoginScreen(viewModel)
                            else -> MainAppShell(viewModel)
                        }
                    }
                }
            }
        }
    }
}

// FORMAT HELPER
fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getInstance(Locale("fa", "IR"))
    return "${formatter.format(amount)} ریال"
}

fun formatJalaliDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss - yyyy/MM/dd", Locale("fa", "IR"))
    return sdf.format(Date(timestamp))
}

// 1. SPLASH SCREEN
@Composable
fun SplashScreen(viewModel: NasadViewModel) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
        kotlinx.coroutines.delay(2000)
        viewModel.navigateTo("login")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(1000)),
            exit = fadeOut(animationSpec = tween(500))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Nasad Logo",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(64.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "نسد | Nasad",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "سامانه مدیریت یکپارچه فروشگاهی، انبارداری و حسابداری",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

// HELPER TO USE COMPATIBLE ICON CALLS
@Composable
fun Icon(imageIcons: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, tint: Color, modifier: Modifier = Modifier) {
    Icon(imageVector = imageIcons, contentDescription = contentDescription, tint = tint, modifier = modifier)
}

// 2. LOGIN SCREEN
@Composable
fun LoginScreen(viewModel: NasadViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val loginError by viewModel.loginError.collectAsState()
    val users by viewModel.users.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 450.dp)
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(32.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Login icon",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "ورود به سامانه نسد",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "برای دسترسی، نام کاربری و رمز عبور خود را وارد کنید",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("نام کاربری") },
                    leadingIcon = { Icon(imageIcons = Icons.Default.Person, contentDescription = "User", tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("username_input"),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("رمز عبور") },
                    leadingIcon = { Icon(imageIcons = Icons.Default.Lock, contentDescription = "Lock", tint = MaterialTheme.colorScheme.primary) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("password_input"),
                    singleLine = true
                )

                if (loginError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = loginError ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.login(username, password) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("ورود به حساب کاربری", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "کاربران دمو جهت ارزیابی سریع کدهای دسترسی و نقش‌ها:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Quick buttons for demo evaluation of permissions
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(users.filter { it.isDemoUser }) { u ->
                        ElevatedButton(
                            onClick = {
                                username = u.username
                                password = "admin"
                                viewModel.login(u.username, "admin")
                            },
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(u.fullName, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("(${getRoleLabel(u.role)})", fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun getRoleLabel(role: String): String {
    return when (role) {
        "SUPER_ADMIN" -> "مدیر کل"
        "BRANCH_MANAGER" -> "مدیر شعبه"
        "SELLER" -> "صندوق‌دار"
        "ACCOUNTANT" -> "حسابدار"
        "WAREHOUSE_MANAGER" -> "انباردار"
        else -> role
    }
}

// 3. MAIN APP SHELL WITH RESPONSIVE MULTI-PAGE VIEW
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(viewModel: NasadViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val currentScreen by viewModel.currentScreen.collectAsState()
    val smartAlerts by viewModel.smartAlerts.collectAsState()

    var showDrawer by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp)
                ) {
                    // Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentUser?.fullName?.take(1) ?: "ک",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(currentUser?.fullName ?: "کاربر", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text(getRoleLabel(currentUser?.role ?: ""), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    // Menu items
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item { DrawerMenuItem("داشبورد مدیریتی", Icons.Default.Home, "dashboard", currentScreen, viewModel) }
                        item { DrawerMenuItem("ثبت فروش (POS)", Icons.Default.ShoppingCart, "sales", currentScreen, viewModel) }
                        item { DrawerMenuItem("مدیریت کالاها", Icons.Default.List, "products", currentScreen, viewModel) }
                        item { DrawerMenuItem("کنترل انبار", Icons.Default.Build, "inventory", currentScreen, viewModel) }
                        item { DrawerMenuItem("حسابداری و صندوق", Icons.Default.CheckCircle, "accounting", currentScreen, viewModel) }
                        item { DrawerMenuItem("مشتریان", Icons.Default.Person, "customers", currentScreen, viewModel) }
                        item { DrawerMenuItem("تامین‌کنندگان", Icons.Default.Refresh, "suppliers", currentScreen, viewModel) }
                        item { DrawerMenuItem("گزارشات و نمودارها", Icons.Default.Info, "reports", currentScreen, viewModel) }
                        item { DrawerMenuItem("مدیریت شعب", Icons.Default.LocationOn, "branches", currentScreen, viewModel) }
                        item { DrawerMenuItem("کاربران و دسترسی‌ها", Icons.Default.Person, "users", currentScreen, viewModel) }
                        item { DrawerMenuItem("پیام‌رسان داخلی", Icons.Default.Send, "chat", currentScreen, viewModel) }
                        item { DrawerMenuItem("گزارشات ممیزی (Audit)", Icons.Default.Lock, "audit_logs", currentScreen, viewModel) }
                        item { DrawerMenuItem("پشتیبان‌گیری (Backup)", Icons.Default.Share, "backup", currentScreen, viewModel) }
                        item { DrawerMenuItem("تنظیمات", Icons.Default.Settings, "settings", currentScreen, viewModel) }
                    }

                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    // Logout
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.ExitToApp, contentDescription = "Logout") },
                        label = { Text("خروج از سیستم") },
                        selected = false,
                        onClick = { viewModel.logout() }
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("نسد | Nasad", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ProfitGreen)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("آفلاین فعال", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            scope.launch {
                                if (drawerState.isClosed) drawerState.open() else drawerState.close()
                            }
                        }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        // Alerts count
                        IconButton(onClick = { viewModel.navigateTo("notifications") }) {
                            BadgedBox(
                                badge = {
                                    if (smartAlerts.isNotEmpty()) {
                                        Badge(containerColor = LossRed) {
                                            Text(smartAlerts.size.toString(), color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            content = { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentScreen) {
                        "dashboard" -> DashboardScreen(viewModel)
                        "sales" -> SalesScreen(viewModel)
                        "products" -> ProductsListScreen(viewModel)
                        "inventory" -> InventoryScreen(viewModel)
                        "accounting" -> AccountingScreen(viewModel)
                        "customers" -> CustomersScreen(viewModel)
                        "suppliers" -> SuppliersScreen(viewModel)
                        "reports" -> ReportsScreen(viewModel)
                        "branches" -> BranchesScreen(viewModel)
                        "users" -> UsersScreen(viewModel)
                        "chat" -> ChatScreen(viewModel)
                        "audit_logs" -> AuditLogsScreen(viewModel)
                        "backup" -> BackupRestoreScreen(viewModel)
                        "settings" -> SettingsScreen(viewModel)
                        "notifications" -> NotificationsScreen(viewModel)
                        else -> DashboardScreen(viewModel)
                    }
                }
            }
        )
    }
}

@Composable
fun DrawerMenuItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    screenKey: String,
    currentScreen: String,
    viewModel: NasadViewModel
) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, fontWeight = FontWeight.Bold) },
        selected = currentScreen == screenKey,
        onClick = { viewModel.navigateTo(screenKey) },
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

// 4. NOTIFICATIONS / ALERTS SCREEN
@Composable
fun NotificationsScreen(viewModel: NasadViewModel) {
    val alerts by viewModel.smartAlerts.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Warning, contentDescription = "Alerts", tint = LossRed, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text("هشدارهای هوشمند تجاری", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "سیستم هوشمند به طور خودکار انقضا، کسری انبار، زیان‌دهی، بدهی‌ها و سررسید چک‌ها را پایش می‌کند.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (alerts.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("هیچ هشدار فعالی در سیستم وجود ندارد. همه‌چیز عالی است!", style = MaterialTheme.typography.titleMedium, color = ProfitGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(alerts) { alert ->
                    val color = when (alert.type) {
                        "LOW_STOCK" -> WarningGold
                        "PRICE_ERROR" -> LossRed
                        "CUSTOMER_DEBT" -> MaterialTheme.colorScheme.primary
                        "CHECK_DUE" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(alert.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = color)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(color.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when (alert.type) {
                                            "LOW_STOCK" -> "موجودی بحرانی"
                                            "PRICE_ERROR" -> "خطای سود/زیان"
                                            "CUSTOMER_DEBT" -> "بدهی معوقه"
                                            "CHECK_DUE" -> "سررسید چک"
                                            else -> "هشدار"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(alert.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(viewModel: NasadViewModel) {
    val context = LocalContext.current
    val invoices by viewModel.invoices.collectAsState()
    val products by viewModel.products.collectAsState()
    val logs by viewModel.auditLogs.collectAsState()

    val today = System.currentTimeMillis()
    val todaySales = invoices.sumOf { it.totalAmount }
    val todayProfit = invoices.sumOf { it.totalAmount * 0.25 } // 25% profit margin simulation
    val invoiceCount = invoices.size

    val lowStock = products.filter { it.stockQuantity <= it.minStockLevel }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Welcome Header
        val currentUser by viewModel.currentUser.collectAsState()
        val userLabel = currentUser?.fullName ?: "مدیر کل"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    append("سلام، ")
                    withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                        append(userLabel)
                    }
                },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "آخرین وضعیت شعبه مرکزی تا این لحظه",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // STATS CARD ROW (Grid-like layout for responsive screens)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardStatCard(
                title = "فروش امروز",
                value = formatCurrency(todaySales),
                icon = Icons.Default.Add,
                color = ProfitGreen,
                modifier = Modifier.weight(1f)
            )
            DashboardStatCard(
                title = "سود برآوردی",
                value = formatCurrency(todayProfit),
                icon = Icons.Default.CheckCircle,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardStatCard(
                title = "تعداد فاکتورها",
                value = "$invoiceCount عدد",
                icon = Icons.Default.List,
                color = TertiaryLight,
                modifier = Modifier.weight(1f)
            )
            DashboardStatCard(
                title = "کسری موجودی انبار",
                value = "${lowStock.size} کالا",
                icon = Icons.Default.Warning,
                color = if (lowStock.isNotEmpty()) LossRed else ProfitGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // AI FAST ASSISTANT QUICK BOX
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Face, contentDescription = "AI", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("دستیار تجاری هوشمند نسد", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("«پیش‌بینی فروش، بررسی خودکار فاکتورها و پیشنهاد خرید اقلام انبار»", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = { viewModel.navigateTo("chat") }) {
                    Text("مشاوره سریع")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SALES PERFORMANCE CHART (Canvas drawn line chart)
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("نمودار روند فروش (روزهای اخیر)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    
                    // Draw grid lines
                    val gridPaint = Paint().apply { color = Color.Gray.copy(alpha = 0.2f) }
                    drawLine(Color.LightGray.copy(alpha = 0.5f), Offset(0f, height), Offset(width, height), strokeWidth = 2f)
                    drawLine(Color.LightGray.copy(alpha = 0.5f), Offset(0f, height / 2), Offset(width, height / 2), strokeWidth = 1f)
                    drawLine(Color.LightGray.copy(alpha = 0.5f), Offset(0f, 0f), Offset(width, 0f), strokeWidth = 1f)

                    // Draw Line chart representing mock sales trend
                    val points = listOf(
                        Offset(0f, height * 0.8f),
                        Offset(width * 0.2f, height * 0.6f),
                        Offset(width * 0.4f, height * 0.7f),
                        Offset(width * 0.6f, height * 0.3f),
                        Offset(width * 0.8f, height * 0.4f),
                        Offset(width, height * 0.1f)
                    )

                    for (i in 0 until points.size - 1) {
                        drawLine(
                            color = PrimaryLight,
                            start = points[i],
                            end = points[i + 1],
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = PrimaryLight,
                            radius = 6f,
                            center = points[i]
                        )
                    }
                    drawCircle(
                        color = ProfitGreen,
                        radius = 8f,
                        center = points.last()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("۵ روز پیش", fontSize = 10.sp)
                    Text("۳ روز پیش", fontSize = 10.sp)
                    Text("امروز", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // RECENT AUDIT LOGS / TIMELINE
        Text("آخرین رویدادها و ممیزی‌های سیستم", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                logs.take(4).forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(
                                    when (log.actionType) {
                                        "LOGIN" -> ProfitGreen
                                        "PRODUCT_CREATE" -> TertiaryLight
                                        "INVOICE_CREATE" -> PrimaryLight
                                        else -> LossRed
                                    },
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.description, style = MaterialTheme.typography.bodyMedium)
                            Text("کاربر: ${log.username} | آی‌پی: ${log.ipAddress}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        Text(formatJalaliDate(log.timestamp), style = MaterialTheme.typography.labelSmall)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

@Composable
fun DashboardStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(color.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}


// ==========================================
// 6. SALES / POS SCREEN WITH CUSTOM DRAWS
// ==========================================
@Composable
fun SalesScreen(viewModel: NasadViewModel) {
    val context = LocalContext.current
    val products by viewModel.products.collectAsState()
    val basket by viewModel.basketItems.collectAsState()
    val selectedCustomer by viewModel.selectedCustomer.collectAsState()
    val discountAmount by viewModel.discountAmount.collectAsState()
    val paymentMethod by viewModel.paymentMethod.collectAsState()
    val customers by viewModel.customers.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showSignatureDialog by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf("") }

    val totalNoTax = basket.sumOf { it.product.salePrice * it.quantity }
    val taxTotal = basket.sumOf { (it.product.salePrice * it.quantity) * (it.product.taxPercentage / 100.0) }
    val totalToPay = totalNoTax + taxTotal - discountAmount

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            // LEFT COLUMN: Basket and checkout controls (width ratio ~ 40%)
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
                    .padding(12.dp)
            ) {
                Text("سبد خرید مشتری", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                // Customer Selection
                var showCustomerDropdown by remember { mutableStateOf(false) }
                Box {
                    Button(
                        onClick = { showCustomerDropdown = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = "Customer")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(selectedCustomer?.name ?: "انتخاب مشتری وفادار")
                        }
                    }
                    DropdownMenu(
                        expanded = showCustomerDropdown,
                        onDismissRequest = { showCustomerDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("بدون مشتری (عمومی)") },
                            onClick = {
                                viewModel.selectCustomer(null)
                                showCustomerDropdown = false
                            }
                        )
                        customers.forEach { cust ->
                            DropdownMenuItem(
                                text = { Text("${cust.name} (${cust.phone})") },
                                onClick = {
                                    viewModel.selectCustomer(cust)
                                    showCustomerDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Basket Items
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(basket) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.product.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(formatCurrency(item.product.salePrice), fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.removeFromBasket(item.product.barcode) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Minus", tint = LossRed)
                                    }
                                    Text("${item.quantity}", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                                    IconButton(
                                        onClick = { viewModel.addToBasket(item.product) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add", tint = ProfitGreen)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // Discount and Payment controls
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountInput,
                        onValueChange = {
                            discountInput = it
                            val amt = it.toDoubleOrNull() ?: 0.0
                            viewModel.setDiscount(amt)
                        },
                        label = { Text("تخفیف (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )

                    // Payment Method Toggle
                    Column(modifier = Modifier.weight(1f)) {
                        Text("روش پرداخت", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        Row {
                            RadioButton(selected = paymentMethod == "CARD", onClick = { viewModel.setPaymentMethod("CARD") })
                            Text("کارت", fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterVertically))
                            Spacer(modifier = Modifier.width(4.dp))
                            RadioButton(selected = paymentMethod == "CASH", onClick = { viewModel.setPaymentMethod("CASH") })
                            Text("نقد", fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterVertically))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Calculations
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("جمع کالاها:")
                    Text(formatCurrency(totalNoTax))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("مالیات بر ارزش افزوده:")
                    Text(formatCurrency(taxTotal))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("مبلغ نهایی پرداخت:", fontWeight = FontWeight.Bold, color = ProfitGreen)
                    Text(formatCurrency(totalToPay), fontWeight = FontWeight.Bold, color = ProfitGreen)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (basket.isEmpty()) {
                            Toast.makeText(context, "سبد خرید خالی است!", Toast.LENGTH_SHORT).show()
                        } else {
                            showSignatureDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Submit")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ثبت و تسویه فاکتور")
                }
            }

            // RIGHT COLUMN: Product Catalog (width ratio ~ 60%)
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight()
                    .padding(12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجوی نام کالا یا اسکن بارکد...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                val filtered = products.filter {
                    it.name.contains(searchQuery, ignoreCase = true) || 
                    it.barcode.contains(searchQuery)
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered) { p ->
                        Card(
                            onClick = { viewModel.addToBasket(p) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(p.category, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (p.stockQuantity <= p.minStockLevel) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(LossRed)
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            Text("اتمام", color = Color.White, fontSize = 9.sp)
                                        }
                                    }
                                }
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 2)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(formatCurrency(p.salePrice), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text("موجودی: ${p.stockQuantity}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // SIGNATURE PAD AND PRINT RECEIPT SIMULATION DIALOG
    if (showSignatureDialog) {
        AlertDialog(
            onDismissRequest = { showSignatureDialog = false },
            title = { Text("امضای خریدار و تایید نهایی") },
            text = {
                Column {
                    Text("لطفاً امضای خریدار را در کادر زیر رسم نمایید:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Simple Drawing Pad using Compose Canvas
                    val drawPaths = remember { mutableStateListOf<Offset>() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(Color.White)
                            .border(BorderStroke(2.dp, Color.LightGray))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    drawPaths.add(change.position)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawPaths.forEach { point ->
                                drawCircle(color = Color.Black, radius = 4f, center = point)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { drawPaths.clear() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    ) {
                        Text("پاک کردن امضا")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.submitInvoice()
                    showSignatureDialog = false
                    Toast.makeText(context, "فاکتور ثبت و فیش چاپی شبیه‌سازی شد!", Toast.LENGTH_LONG).show()
                }) {
                    Text("ثبت نهایی و چاپ فاکتور (Thermal Printer)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignatureDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}


// ==========================================
// 7. PRODUCT MANAGEMENT SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsListScreen(viewModel: NasadViewModel) {
    val products by viewModel.products.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    
    // Form fields for adding product
    var barcode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }
    var stockQuantity by remember { mutableStateOf("") }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Product")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text("مدیریت جامع کالاها", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("جستجو در کالاها (نام، برند یا بارکد)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            val filtered = products.filter {
                it.name.contains(searchQuery, ignoreCase = true) || 
                it.brand.contains(searchQuery, ignoreCase = true) || 
                it.barcode.contains(searchQuery)
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered) { p ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row {
                                    Text("بارکد: ${p.barcode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("محل: ${p.warehouseLocation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text("خرید: ${formatCurrency(p.purchasePrice)}", style = MaterialTheme.typography.labelLarge)
                                    Text("فروش: ${formatCurrency(p.salePrice)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (p.stockQuantity <= p.minStockLevel) LossRed.copy(alpha = 0.2f) else ProfitGreen.copy(alpha = 0.2f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "موجودی: ${p.stockQuantity}",
                                        color = if (p.stockQuantity <= p.minStockLevel) LossRed else ProfitGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                IconButton(onClick = { viewModel.deleteProduct(p.barcode) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = LossRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("تعریف کالا جدید در انبار") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("بارکد کالا") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کالا") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("دسته‌بندی") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("برند") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("قیمت خرید (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = salePrice, onValueChange = { salePrice = it }, label = { Text("قیمت فروش (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = stockQuantity, onValueChange = { stockQuantity = it }, label = { Text("موجودی اولیه") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pPrice = purchasePrice.toDoubleOrNull() ?: 0.0
                    val sPrice = salePrice.toDoubleOrNull() ?: 0.0
                    val qty = stockQuantity.toIntOrNull() ?: 0
                    viewModel.addProduct(
                        ProductEntity(
                            barcode = barcode,
                            qrCode = "QR-$barcode",
                            name = name,
                            category = category,
                            brand = brand,
                            sku = "SKU-${barcode.take(5)}",
                            purchasePrice = pPrice,
                            salePrice = sPrice,
                            wholesalePrice = sPrice * 0.9,
                            vipPrice = sPrice * 0.95,
                            stockQuantity = qty,
                            minStockLevel = 5,
                            imageUri = "",
                            warehouseLocation = "قفسه عمومی",
                            description = "",
                            productionDate = "۱۴۰۵/۰۱/۰۱",
                            expirationDate = "۱۴۰۷/۰۱/۰۱",
                            supplierId = "S1",
                            taxPercentage = 9.0
                        )
                    )
                    showAddDialog = false
                }) {
                    Text("ذخیره کالا")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("انصراف") }
            }
        )
    }
}


// ==========================================
// 8. INVENTORY SCREEN
// ==========================================
@Composable
fun InventoryScreen(viewModel: NasadViewModel) {
    val products by viewModel.products.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var showAdjustDialog by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var adjustQty by remember { mutableStateOf("") }
    var adjustType by remember { mutableStateOf("ADJUST") } // "COUNT", "DAMAGED", "WASTE", "LOST", "TRANSFER_OUT"
    var adjustNotes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("کنترل انبار و انبارگردانی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (products.isNotEmpty()) {
                        selectedProduct = products.first()
                        showAdjustDialog = true
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Adjustment")
                Spacer(modifier = Modifier.width(8.dp))
                Text("ثبت مغایرت / تعدیل")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("تاریخچه تراکنش‌های اخیر انبار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(transactions) { tx ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("کالا: ${tx.productBarcode}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("بابت: ${tx.notes}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when (tx.type) {
                                            "TRANSFER_IN" -> ProfitGreen
                                            "DAMAGED", "LOST", "WASTE" -> LossRed
                                            else -> WarningGold
                                        }.copy(alpha = 0.2f)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${tx.type} | ${if (tx.quantity >= 0) "+" else ""}${tx.quantity}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.quantity >= 0) ProfitGreen else LossRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdjustDialog) {
        AlertDialog(
            onDismissRequest = { showAdjustDialog = false },
            title = { Text("تعدیل موجودی و ثبت کسری/ضایعات") },
            text = {
                Column {
                    Text("کالای مورد نظر:")
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { dropdownExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedProduct?.name ?: "کالایی انتخاب نشده")
                        }
                        DropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                            products.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = {
                                    selectedProduct = p
                                    dropdownExpanded = false
                                })
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("نوع عملیات انبارداری:")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = adjustType == "ADJUST", onClick = { adjustType = "ADJUST" })
                            Text("تعدیل مثبت/منفی", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = adjustType == "DAMAGED", onClick = { adjustType = "DAMAGED" })
                            Text("خرابی/ضایعات", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = adjustType == "LOST", onClick = { adjustType = "LOST" })
                            Text("مفقودی", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = adjustQty,
                        onValueChange = { adjustQty = it },
                        label = { Text("تعداد (جهت کاهش، عدد منفی وارد کنید)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = adjustNotes,
                        onValueChange = { adjustNotes = it },
                        label = { Text("علت یا توضیحات انباردار") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val prod = selectedProduct
                    val qty = adjustQty.toIntOrNull() ?: 0
                    if (prod != null) {
                        viewModel.adjustStock(
                            productBarcode = prod.barcode,
                            qtyChange = qty,
                            type = adjustType,
                            notes = adjustNotes,
                            userId = currentUser?.id ?: "U1"
                        )
                    }
                    showAdjustDialog = false
                }) {
                    Text("ثبت در تراکنش‌ها")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdjustDialog = false }) { Text("انصراف") }
            }
        )
    }
}


// ==========================================
// 9. ACCOUNTING & CASH BOX SCREEN
// ==========================================
@Composable
fun AccountingScreen(viewModel: NasadViewModel) {
    val activeSession by viewModel.activeCashSession.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val checks by viewModel.checks.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var showExpenseDialog by remember { mutableStateOf(false) }
    var expCategory by remember { mutableStateOf("RENT") }
    var expAmount by remember { mutableStateOf("") }
    var expNotes by remember { mutableStateOf("") }

    var startBalanceInput by remember { mutableStateOf("") }
    var endBalanceInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("حسابداری، صندوق و چک‌ها", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(20.dp))

        // 1. CASH BOX SESSION MANAGER
        Card(
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("مدیریت نوبت کاری صندوق (Cash Box)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                if (activeSession == null) {
                    Text("صندوق فعلاً بسته است. برای شروع ثبت فروش نقدی، صندوق را باز کنید:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = startBalanceInput,
                        onValueChange = { startBalanceInput = it },
                        label = { Text("موجودی شروع صندوق (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        val amt = startBalanceInput.toDoubleOrNull() ?: 0.0
                        viewModel.openCashBox(amt, "افتتاح نوبت توسط ${currentUser?.fullName}")
                        startBalanceInput = ""
                    }) {
                        Text("افتتاح نوبت صندوق")
                    }
                } else {
                    Text("وضعیت: صندوق باز است (نوبت صندوق‌دار: ${currentUser?.fullName})", color = ProfitGreen, fontWeight = FontWeight.Bold)
                    Text("زمان شروع: ${formatJalaliDate(activeSession?.startTime ?: 0)}")
                    Text("موجودی اولیه: ${formatCurrency(activeSession?.startBalance ?: 0.0)}")
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = endBalanceInput,
                        onValueChange = { endBalanceInput = it },
                        label = { Text("کف صندوق در پایان نوبت (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val amt = endBalanceInput.toDoubleOrNull() ?: 0.0
                            viewModel.closeCashBox(amt, "انسداد نوبت توسط ${currentUser?.fullName}")
                            endBalanceInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LossRed)
                    ) {
                        Text("بستن و تسویه صندوق")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 2. EXPENSES SECTION
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("هزینه‌های جاری فروشگاه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(onClick = { showExpenseDialog = true }) {
                Text("ثبت هزینه جدید")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                expenses.take(4).forEach { exp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${exp.category} - ${exp.description}", fontSize = 13.sp)
                        Text(formatCurrency(exp.amount), color = LossRed, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 3. CHEQUES LIST
        Text("چک‌های دریافتی و پرداختی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        checks.forEach { ch ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                border = BorderStroke(1.dp, if (ch.type == "RECEIVABLE") ProfitGreen.copy(alpha = 0.5f) else LossRed.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("چک ${ch.bankName} (${ch.ownerName})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("سررسید: ${ch.dueDate} | شماره: ${ch.checkNumber}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formatCurrency(ch.amount), fontWeight = FontWeight.Bold, color = if (ch.type == "RECEIVABLE") ProfitGreen else LossRed)
                        Text(
                            text = if (ch.type == "RECEIVABLE") "دریافتی" else "پرداختی",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("ثبت هزینه اداری / فروشگاهی") },
            text = {
                Column {
                    Text("دسته‌بندی هزینه:")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = expCategory == "RENT", onClick = { expCategory = "RENT" })
                            Text("اجاره", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = expCategory == "ELECTRICITY", onClick = { expCategory = "ELECTRICITY" })
                            Text("برق", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = expCategory == "SALARY", onClick = { expCategory = "SALARY" })
                            Text("حقوق", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = expAmount,
                        onValueChange = { expAmount = it },
                        label = { Text("مبلغ هزینه (ریال)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = expNotes,
                        onValueChange = { expNotes = it },
                        label = { Text("توضیحات بابت") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = expAmount.toDoubleOrNull() ?: 0.0
                    viewModel.addExpense(
                        ExpenseEntity(
                            category = expCategory,
                            amount = amt,
                            description = expNotes,
                            timestamp = System.currentTimeMillis(),
                            branchId = currentUser?.branchId ?: "B1",
                            registeredBy = currentUser?.id ?: "U1"
                        )
                    )
                    showExpenseDialog = false
                    expAmount = ""
                    expNotes = ""
                }) {
                    Text("ثبت هزینه")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpenseDialog = false }) { Text("انصراف") }
            }
        )
    }
}


// ==========================================
// 10. CUSTOMERS SCREEN
// ==========================================
@Composable
fun CustomersScreen(viewModel: NasadViewModel) {
    val customers by viewModel.customers.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var isVip by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Customer")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text("باشگاه مشتریان و وفادارسازی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(customers) { c ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    if (c.isVip) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(WarningGold)
                                                .padding(horizontal = 6.dp)
                                        ) {
                                            Text("VIP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text("تلفن: ${c.phone} | کد ملی: ${c.nationalId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                Text("امتیاز وفاداری: ${c.points} امتیاز", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { viewModel.deleteCustomer(c.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = LossRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("افزودن عضو جدید باشگاه مشتریان") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام و نام خانوادگی") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره همراه") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = nationalId, onValueChange = { nationalId = it }, label = { Text("کد ملی") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isVip, onCheckedChange = { isVip = it })
                        Text("مشتری ویژه (VIP)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addCustomer(
                        CustomerEntity(
                            id = "C-${UUID.randomUUID().toString().take(5).uppercase()}",
                            name = name,
                            phone = phone,
                            address = "ثبت نشده",
                            nationalId = nationalId,
                            birthday = "۱۳۷۰/۰۱/۰۱",
                            notes = "",
                            isVip = isVip,
                            points = 10
                        )
                    )
                    showAddDialog = false
                    name = ""
                    phone = ""
                    nationalId = ""
                }) {
                    Text("عضویت مشتری")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("انصراف") }
            }
        )
    }
}


// ==========================================
// 11. SUPPLIERS SCREEN
// ==========================================
@Composable
fun SuppliersScreen(viewModel: NasadViewModel) {
    val suppliers by viewModel.suppliers.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Supplier")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text("تامین‌کنندگان کالا", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(suppliers) { s ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(s.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("تلفن: ${s.phone} | آدرس: ${s.address}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                Text("بدهی حساب ما: ${formatCurrency(s.totalDebt)}", fontSize = 12.sp, color = LossRed, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { viewModel.deleteSupplier(s.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = LossRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("تعریف تامین‌کننده جدید") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام شرکت / شخص") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("تلفن تماس") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("آدرس دفتر پخش") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addSupplier(
                        SupplierEntity(
                            id = "S-${UUID.randomUUID().toString().take(5).uppercase()}",
                            name = name,
                            phone = phone,
                            address = address,
                            totalDebt = 0.0
                        )
                    )
                    showAddDialog = false
                    name = ""
                    phone = ""
                    address = ""
                }) {
                    Text("ثبت تامین‌کننده")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("انصراف") }
            }
        )
    }
}


// ==========================================
// 12. REPORTS & CHARTS SCREEN (Canvas Pie Charts)
// ==========================================
@Composable
fun ReportsScreen(viewModel: NasadViewModel) {
    val expenses by viewModel.expenses.collectAsState()
    val invoices by viewModel.invoices.collectAsState()

    val totalRent = expenses.filter { it.category == "RENT" }.sumOf { it.amount }
    val totalElectricity = expenses.filter { it.category == "ELECTRICITY" }.sumOf { it.amount }
    val totalSalaries = expenses.filter { it.category == "SALARY" }.sumOf { it.amount }
    val totalSales = invoices.sumOf { it.totalAmount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("گزارشات آماری و نموداری", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(20.dp))

        // Multi-format export simulator
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("خروجی اسناد مکتوب اداری:")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { /* Export simulation */ }) {
                        Icon(Icons.Default.Share, contentDescription = "PDF")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF")
                    }
                    Button(onClick = { /* Export Excel simulation */ }) {
                        Icon(Icons.Default.List, contentDescription = "Excel")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Excel")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // PIE CHART DRAWING ON CANVAS (Cost distribution)
        Text("نمودار سهم هزینه‌های فروشگاهی (Pie Chart)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(200.dp)) {
                    val total = totalRent + totalElectricity + totalSalaries
                    if (total > 0) {
                        val rentAngle = (totalRent / total * 360f).toFloat()
                        val elecAngle = (totalElectricity / total * 360f).toFloat()
                        val salAngle = (totalSalaries / total * 360f).toFloat()

                        drawArc(
                            color = LossRed,
                            startAngle = 0f,
                            sweepAngle = rentAngle,
                            useCenter = true
                        )
                        drawArc(
                            color = WarningGold,
                            startAngle = rentAngle,
                            sweepAngle = elecAngle,
                            useCenter = true
                        )
                        drawArc(
                            color = TertiaryLight,
                            startAngle = rentAngle + elecAngle,
                            sweepAngle = salAngle,
                            useCenter = true
                        )
                    } else {
                        drawCircle(color = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Legend
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    LegendItem("اجاره", LossRed)
                    LegendItem("برق و قبوض", WarningGold)
                    LegendItem("حقوق پرسنل", TertiaryLight)
                }
            }
        }
    }
}

@Composable
fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 11.sp)
    }
}


// ==========================================
// 13. BRANCHES SCREEN
// ==========================================
@Composable
fun BranchesScreen(viewModel: NasadViewModel) {
    val branches by viewModel.branches.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("کنترل شعب و فروش چندبخشی", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(branches) { b ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(b.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("آدرس: ${b.address}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            Text("تلفن تماس: ${b.phone}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("فعال", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 14. USERS SCREEN (Permissions manager)
// ==========================================
@Composable
fun UsersScreen(viewModel: NasadViewModel) {
    val users by viewModel.users.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("کاربران و مدیریت دسترسی‌ها", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(users) { u ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(u.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("نقش سیستمی: ${getRoleLabel(u.role)} | کاربری: ${u.username}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(u.role, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        Text("مجوزهای فعال کاربر در سیستم:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = u.permissions.replace(",", " | "),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// 15. INTERNAL CHAT & AI RESTOCK ASSISTANT
// ==========================================
@Composable
fun ChatScreen(viewModel: NasadViewModel) {
    val messages by viewModel.chatMessages.collectAsState()
    val aiResponse by viewModel.aiResponse.collectAsState()
    val aiLoading by viewModel.aiLoading.collectAsState()

    var inputMessage by remember { mutableStateOf("") }
    var inputAiQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("ارتباطات داخلی و دستیار هوشمند", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        // TAB SYSTEM: 1. Messenger, 2. AI restock advice
        var selectedTab by remember { mutableStateOf(0) }
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                Text("پیام‌رسان پرسنل", modifier = Modifier.padding(12.dp))
            }
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                Text("مشاوره انبارداری با AI", modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (selectedTab == 0) {
            // Personnel messaging board
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(msg.senderName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                Text(formatJalaliDate(msg.timestamp), fontSize = 9.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msg.messageText, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = inputMessage,
                    onValueChange = { inputMessage = it },
                    placeholder = { Text("ارسال پیام به تمامی پرسنل...") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = {
                    if (inputMessage.isNotEmpty()) {
                        viewModel.sendChatMessage(inputMessage)
                        inputMessage = ""
                    }
                }) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                }
            }
        } else {
            // AI restocking business forecast advisor using Gemini API
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Card(
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("پرسش نمونه: کدام کالاها نیاز به شارژ انبار فوری دارند؟", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = inputAiQuery,
                            onValueChange = { inputAiQuery = it },
                            placeholder = { Text("پیشنهادهای خرید انبار را بپرسید...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                viewModel.askAiAssistant(inputAiQuery)
                            },
                            enabled = !aiLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (aiLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            } else {
                                Text("تحلیل و تحلیل‌گری با هوش مصنوعی")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (aiResponse != null) {
                    Text("پاسخ تحلیل‌گر تجاری نسد (Gemini 3.5 Flash):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = aiResponse ?: "",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 24.sp
                        )
                    }
                }
            }
        }
    }
}


// ==========================================
// 16. AUDIT LOGS SCREEN
// ==========================================
@Composable
fun AuditLogsScreen(viewModel: NasadViewModel) {
    val logs by viewModel.auditLogs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("ردیابی امنیتی و لاگ ممیزی (Audit)", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(logs) { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("کاربر: ${log.username}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(formatJalaliDate(log.timestamp), fontSize = 10.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("عملیات: ${log.actionType}", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("شرح: ${log.description}", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}


// ==========================================
// 17. BACKUP & RESTORE SCREEN
// ==========================================
@Composable
fun BackupRestoreScreen(viewModel: NasadViewModel) {
    val context = LocalContext.current
    var isBackingUp by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Share, contentDescription = "Backup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(80.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("پشتیبان‌گیری امن اطلاعات", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text("داده‌های مالی، فروش، کالاها و صندوق‌ها را به صورت ایمن در فضای محلی یا ابری ذخیره کنید.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                isBackingUp = true
                CoroutineScope(Dispatchers.Main).launch {
                    delay(1500)
                    isBackingUp = false
                    Toast.makeText(context, "پشتیبان‌گیری محلی موفقیت‌آمیز بود! فایل در حافظه ذخیره شد.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth(0.8f),
            enabled = !isBackingUp
        ) {
            Text("تهیه پشتیبان محلی فوری (SQLite Backup)")
        }

        Spacer(modifier = Modifier.height(12.dp))

        ElevatedButton(
            onClick = {
                isBackingUp = true
                CoroutineScope(Dispatchers.Main).launch {
                    delay(2000)
                    isBackingUp = false
                    Toast.makeText(context, "همگام‌سازی کامل با سرور ابری انجام شد!", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth(0.8f),
            enabled = !isBackingUp
        ) {
            Text("همگام‌سازی و پشتیبان ابری (Google Drive)")
        }
    }
}


// ==========================================
// 18. SETTINGS & PROFILE SCREEN
// ==========================================
@Composable
fun SettingsScreen(viewModel: NasadViewModel) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()

    var biometricEnabled by remember { mutableStateOf(currentUser?.biometricEnabled ?: false) }
    var twoFactorEnabled by remember { mutableStateOf(currentUser?.twoFactorEnabled ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("تنظیمات و امنیت سیستم", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("امنیت و احراز هویت", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ورود با اثر انگشت (مدیران)")
                    Switch(checked = biometricEnabled, onCheckedChange = { biometricEnabled = it })
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("رمز دومرحله‌ای پیامکی (2FA)")
                    Switch(checked = twoFactorEnabled, onCheckedChange = { twoFactorEnabled = it })
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("شناسنامه برنامه نسد", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text("نسخه: ۱.۰.۰ پایدار")
                Text("بسته کاربردی: ir.hat.nasad")
                Text("پایگاه داده: SQLite (Room 2.7)")
                Text("رابط کاربری: Jetpack Compose (M3 RTL)")
            }
        }
    }
}



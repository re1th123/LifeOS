package com.example

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.*

// Helper to safely convert hex values into Compose colors
fun parseColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color.Gray
    }
}

// Helper to map category IDs to premium Material Icons instead of raw emojis
fun getCategoryIcon(categoryId: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (categoryId) {
        "c_food_dining" -> Icons.Default.ShoppingCart
        "c_transportation" -> Icons.Default.LocationOn
        "c_accommodation" -> Icons.Default.Home
        "c_family_support" -> Icons.Default.Face
        "c_debt_repayment" -> Icons.Default.List
        "c_temple_religious" -> Icons.Default.Star
        "c_medical_health" -> Icons.Default.Favorite
        "c_shopping_clothing" -> Icons.Default.ShoppingCart
        "c_shopping_personal" -> Icons.Default.Face
        "c_groceries_household" -> Icons.Default.ShoppingCart
        "c_electronics_accessories" -> Icons.Default.Settings
        "c_entertainment" -> Icons.Default.PlayArrow
        "c_investments" -> Icons.Default.List
        "c_utilities_home" -> Icons.Default.Home
        "c_education_documentation" -> Icons.Default.List
        "c_taxes_government" -> Icons.Default.Info
        "c_gifts_social" -> Icons.Default.Favorite
        "c_miscellaneous" -> Icons.Default.Info
        else -> Icons.Default.Star
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Prevent screenshots, screen recordings, and secure overview/recents previews (Commented out temporarily to allow emulator streaming)
        // window.setFlags(
        //     android.view.WindowManager.LayoutParams.FLAG_SECURE,
        //     android.view.WindowManager.LayoutParams.FLAG_SECURE
        // )
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                QuantoApp()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuantoApp(viewModel: QuantoViewModel = viewModel()) {
    var currentTab by remember { mutableStateOf(0) } // Tabs: 0=Home, 1=Analytics, 2=Add(triggers Dialog), 3=Budgets, 4=Settings
    var showAddDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    
    val pagerState = rememberPagerState(initialPage = 0) { 4 }

    // Sync Pager state back to active tab for Bottom Bar outline
    LaunchedEffect(pagerState.currentPage) {
        val targetTab = when (pagerState.currentPage) {
            0 -> 0
            1 -> 1
            2 -> 3
            3 -> 4
            else -> 0
        }
        if (currentTab != targetTab) {
            currentTab = targetTab
        }
    }

    // Intercept Add selection to open full Overlay Dialog instead of swapping screens
    val onTabSelected: (Int) -> Unit = { tabIndex ->
        if (tabIndex == 2) {
            showAddDialog = true
        } else {
            currentTab = tabIndex
            coroutineScope.launch {
                val targetPage = when (tabIndex) {
                    0 -> 0
                    1 -> 1
                    3 -> 2
                    4 -> 3
                    else -> 0
                }
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0D0D0D), // Pure Black deep canvas
        bottomBar = {
            BottomNavigationBar(currentTab = currentTab, onTabSelected = onTabSelected)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Screen router with modern smooth transition & Gestures support
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> DashboardScreen(viewModel = viewModel)
                    1 -> AnalyticsScreen(viewModel = viewModel)
                    2 -> LifeHubScreen(viewModel = viewModel)
                    3 -> SettingsScreen(viewModel = viewModel)
                }
            }

            // Keypad Add Transaction Modal
            if (showAddDialog) {
                AddTransactionDialog(
                    viewModel = viewModel,
                    onDismiss = { showAddDialog = false }
                )
            }
        }
    }
}

// ==========================================
// BOTTOM TAB NAVIGATION
// ==========================================
@Composable
fun BottomNavigationBar(currentTab: Int, onTabSelected: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0D0D))
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        val shape = RoundedCornerShape(22.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xE41A1A1D))
                .border(1.dp, Color(0xFF29292E), shape)
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                NavigationTabItem(0, "Home", Icons.Default.Home),
                NavigationTabItem(1, "Analytics", Icons.Default.Star),
                NavigationTabItem(2, "Add", Icons.Default.Add, isFab = true),
                NavigationTabItem(3, "Life Hub", Icons.Default.DateRange),
                NavigationTabItem(4, "Settings", Icons.Default.Settings)
            )

            for (item in items) {
                if (item.isFab) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val fabScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.85f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                        label = "fabScale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .scale(fabScale)
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onTabSelected(item.index) }
                            .testTag("add_transaction_tab_fab")
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    val isActive = currentTab == item.index
                    val tint by animateColorAsState(
                        targetValue = if (isActive) Color.White else Color(0xFF8E8E93),
                        animationSpec = tween(220, easing = LinearOutSlowInEasing),
                        label = "tabTint"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isActive) 1.08f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "tabScale"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(56.dp)
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onTabSelected(item.index) }
                            .testTag("tab_${item.label.lowercase()}")
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(12.dp)
                                .padding(top = 1.dp)
                        ) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

data class NavigationTabItem(
    val index: Int,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val isFab: Boolean = false
)

// ==========================================
// 1. DASHBOARD (HOME)
// ==========================================
@Composable
fun DashboardScreen(viewModel: QuantoViewModel) {
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val cats by viewModel.categories.collectAsStateWithLifecycle()
    val accs by viewModel.accounts.collectAsStateWithLifecycle()
    val baseCurr by viewModel.baseCurrency.collectAsStateWithLifecycle()
    val hideBal by viewModel.hideBalances.collectAsStateWithLifecycle()
    val startDay by viewModel.monthStartDay.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()

    val filterQuickDate by viewModel.filterQuickDate.collectAsStateWithLifecycle()
    val filterCustomStartDate by viewModel.filterCustomStartDate.collectAsStateWithLifecycle()
    val filterCustomEndDate by viewModel.filterCustomEndDate.collectAsStateWithLifecycle()
    val filterSelectedCategories by viewModel.filterSelectedCategories.collectAsStateWithLifecycle()
    val filterSelectedAccounts by viewModel.filterSelectedAccounts.collectAsStateWithLifecycle()
    val filterSelectedTypes by viewModel.filterSelectedTypes.collectAsStateWithLifecycle()
    val savedPresets by viewModel.savedPresets.collectAsStateWithLifecycle()

    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    val currencySymbol = viewModel.getCurrencySymbol(baseCurr)

    // Calculate start/end of chosen period filter
    val periodRange = if (filterQuickDate == "All Time") {
        viewModel.getCurrentPeriodRange(selectedPeriod, startDay)
    } else {
        viewModel.getFilterDateRange(filterQuickDate, filterCustomStartDate, filterCustomEndDate)
    }

    // Filter transactions using both period range and custom multi-select filters
    val filteredTx = txs.filter { tx ->
        val dateOk = tx.date in periodRange.first..periodRange.second
        val categoryOk = if (filterSelectedCategories.isEmpty()) true else filterSelectedCategories.contains(tx.categoryId)
        val accountOk = if (filterSelectedAccounts.isEmpty()) true else filterSelectedAccounts.contains(tx.accountId)
        val typeOk = filterSelectedTypes.contains(tx.type) || (tx.isTransfer && filterSelectedTypes.contains("TRANSFER"))
        dateOk && categoryOk && accountOk && typeOk
    }

    // Aggregates
    val incomeTotal = filteredTx.filter { it.type == "INCOME" }.sumOf { tx ->
        viewModel.convertAmount(tx.amount, baseCurr, baseCurr) // Base converter
    }
    val expenseTotal = filteredTx.filter { it.type == "EXPENSE" }.sumOf { tx ->
        viewModel.convertAmount(tx.amount, baseCurr, baseCurr)
    }
    val netBalance = incomeTotal - expenseTotal

    val categoryExpenses = filteredTx.filter { it.type == "EXPENSE" && !it.isTransfer }
        .groupBy { it.categoryId }
        .mapValues { entry ->
            entry.value.sumOf { it.amount }
        }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Title Row with Hide Balance Toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "QUANTO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF8E8E93),
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "Dashboard",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Balance Visibility Fast Switch
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1C1C1E))
                        .clickable { viewModel.toggleHideBalances() }
                        .testTag("fast_hide_balances_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hideBal) Icons.Default.Close else Icons.Default.Lock,
                        contentDescription = "Hide balance icon",
                        tint = if (hideBal) Color(0xFFFFB703) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Global Collapsible Dashboard Filters Panel
        item {
            DashboardFilterPanel(
                viewModel = viewModel,
                categories = cats,
                accounts = accs,
                currentQuickDate = filterQuickDate,
                currentStartDate = filterCustomStartDate,
                currentEndDate = filterCustomEndDate,
                currentSelCategories = filterSelectedCategories,
                currentSelAccounts = filterSelectedAccounts,
                currentSelTypes = filterSelectedTypes,
                savedPresets = savedPresets
            )
        }

        // Timeframe selector tabs
        item {
            CardPeriodSelector(
                selectedPeriod = selectedPeriod,
                onPeriodSelected = { viewModel.selectPeriod(it) }
            )
        }

        // Circular Canvas Expenditure Donut Chart
        item {
            DonutChartCard(
                categoryExpenses = categoryExpenses,
                categories = cats,
                totalExpenses = expenseTotal,
                currencySymbol = currencySymbol,
                hideBalance = hideBal
            )
        }

        // Balance Summary Grid (Total Income, Total Expense, Net balance)
        item {
            BalanceSummaryGrid(
                income = incomeTotal,
                expense = expenseTotal,
                net = netBalance,
                currencySymbol = currencySymbol,
                hideBalance = hideBal
            )
        }

        // Recent Transaction Header Row
        item {
            Text(
                text = "Recent History",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (filteredTx.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No logs registered for this period.\nTap + to add a transaction.",
                            color = Color(0xFF8E8E93),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // Group transactions by date
            val groupedByDay = filteredTx.groupBy {
                val cal = Calendar.getInstance().apply { timeInMillis = it.date }
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }.toSortedMap(compareByDescending { it })

            for ((dayMillis, dayTx) in groupedByDay) {
                item {
                    val sdfDisplay = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
                    val dayLabel = when {
                        isToday(dayMillis) -> "Today"
                        isYesterday(dayMillis) -> "Yesterday"
                        else -> sdfDisplay.format(Date(dayMillis))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayLabel,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                }

                items(dayTx) { tx ->
                    val matchedCat = cats.find { it.id == tx.categoryId }
                    val matchedAcc = accs.find { it.id == tx.accountId }

                    TransactionRowItem(
                        transaction = tx,
                        category = matchedCat,
                        account = matchedAcc,
                        currencySymbol = currencySymbol,
                        hideBalance = hideBal,
                        onDeleteClick = { viewModel.deleteTransaction(tx.id) },
                        onEditClick = { editingTransaction = tx }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (editingTransaction != null) {
        EditTransactionDialog(
            transaction = editingTransaction!!,
            viewModel = viewModel,
            onDismiss = { editingTransaction = null }
        )
    }
}

@Composable
fun DashboardFilterPanel(
    viewModel: QuantoViewModel,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    currentQuickDate: String,
    currentStartDate: Long?,
    currentEndDate: Long?,
    currentSelCategories: Set<String>,
    currentSelAccounts: Set<String>,
    currentSelTypes: Set<String>,
    savedPresets: Map<String, String>
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }

    // Draft local states for filter customization
    var draftQuickDate by remember(currentQuickDate) { mutableStateOf(currentQuickDate) }
    var draftStartDate by remember(currentStartDate) { mutableStateOf(currentStartDate) }
    var draftEndDate by remember(currentEndDate) { mutableStateOf(currentEndDate) }
    var draftSelCategories by remember(currentSelCategories) { mutableStateOf(currentSelCategories) }
    var draftSelAccounts by remember(currentSelAccounts) { mutableStateOf(currentSelAccounts) }
    var draftSelTypes by remember(currentSelTypes) { mutableStateOf(currentSelTypes) }

    var presetNameInput by remember { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }

    // Helper to format dates for custom picker display
    val sdf = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_filter_panel")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Title & Collapse/Expand indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = "Filter icon",
                        tint = if (currentQuickDate != "All Time" || currentSelCategories.isNotEmpty() || currentSelAccounts.isNotEmpty()) Color(0xFF8338EC) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Filter Transactions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        // Short status string showing active filters
                        val activeFilterText = buildString {
                            if (currentQuickDate != "All Time") append(currentQuickDate)
                            else append("All Time")
                            
                            if (currentSelCategories.isNotEmpty()) {
                                append(" • ${currentSelCategories.size} Cats")
                            }
                            if (currentSelAccounts.isNotEmpty()) {
                                append(" • ${currentSelAccounts.size} Accs")
                            }
                            if (currentSelTypes.size < 3) {
                                append(" • ${currentSelTypes.joinToString(",") { it.lowercase().capitalize() }}")
                            }
                        }
                        Text(
                            text = activeFilterText,
                            fontSize = 11.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                }
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Expand/Collapse filters",
                        tint = Color.White
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(14.dp))
                Divider(color = Color(0xFF2C2C2E), thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // 2. Date Filtering Options
                Text(
                    text = "1. DATE FILTERING (QUICK FILTERS)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                val quickDateOptions = listOf(
                    "All Time", "Today", "Yesterday", "Last 7 Days", "Last 30 Days",
                    "This Month", "Last Month", "This Quarter", "Last Quarter", "This Year", "Last Year", "Custom Range"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickDateOptions.forEach { opt ->
                        val isSel = draftQuickDate == opt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSel) Color(0xFF8338EC) else Color(0xFF2C2C2E))
                                .clickable {
                                    draftQuickDate = opt
                                    if (opt != "Custom Range") {
                                        draftStartDate = null
                                        draftEndDate = null
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = opt,
                                fontSize = 12.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) Color.White else Color(0xFFD1D1D6)
                            )
                        }
                    }
                }

                if (draftQuickDate == "Custom Range") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val datePicker = android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val cal = Calendar.getInstance()
                                        cal.set(year, month, dayOfMonth, 0, 0, 0)
                                        draftStartDate = cal.timeInMillis
                                    },
                                    Calendar.getInstance().get(Calendar.YEAR),
                                    Calendar.getInstance().get(Calendar.MONTH),
                                    Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                                )
                                datePicker.show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val label = if (draftStartDate != null) sdf.format(Date(draftStartDate!!)) else "Start Date"
                            Text(text = label, color = Color.White, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val datePicker = android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val cal = Calendar.getInstance()
                                        cal.set(year, month, dayOfMonth, 23, 59, 59)
                                        draftEndDate = cal.timeInMillis
                                    },
                                    Calendar.getInstance().get(Calendar.YEAR),
                                    Calendar.getInstance().get(Calendar.MONTH),
                                    Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                                )
                                datePicker.show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val label = if (draftEndDate != null) sdf.format(Date(draftEndDate!!)) else "End Date"
                            Text(text = label, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3. Category Filtering
                Text(
                    text = "2. FILTER BY CATEGORIES (MULTI-SELECT)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isChecked = draftSelCategories.contains(cat.id)
                        val catColor = parseColor(cat.colorHex)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked) catColor.copy(alpha = 0.25f) else Color(0xFF2C2C2E))
                                .border(BorderStroke(1.dp, if (isChecked) catColor else Color.Transparent), RoundedCornerShape(8.dp))
                                .clickable {
                                    val current = draftSelCategories.toMutableSet()
                                    if (isChecked) {
                                        current.remove(cat.id)
                                    } else {
                                        current.add(cat.id)
                                    }
                                    draftSelCategories = current
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (cat.emoji.isNotEmpty()) {
                                    Text(text = cat.emoji + " ", fontSize = 14.sp)
                                }
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    color = if (isChecked) Color.White else Color(0xFFD1D1D6)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4. Account Filtering
                Text(
                    text = "3. FILTER BY ACCOUNTS (MULTI-SELECT)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accounts.forEach { acc ->
                        val isChecked = draftSelAccounts.contains(acc.id)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked) Color(0xFF8338EC).copy(alpha = 0.25f) else Color(0xFF2C2C2E))
                                .border(BorderStroke(1.dp, if (isChecked) Color(0xFF8338EC) else Color.Transparent), RoundedCornerShape(8.dp))
                                .clickable {
                                    val current = draftSelAccounts.toMutableSet()
                                    if (isChecked) {
                                        current.remove(acc.id)
                                    } else {
                                        current.add(acc.id)
                                    }
                                    draftSelAccounts = current
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = acc.name,
                                    fontSize = 12.sp,
                                    color = if (isChecked) Color.White else Color(0xFFD1D1D6)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Transaction Type Filtering
                Text(
                    text = "4. TRANSACTION TYPES (MULTI-SELECT)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                val typesConfig = listOf(
                    "INCOME" to "Income",
                    "EXPENSE" to "Expense",
                    "TRANSFER" to "Transfer"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    typesConfig.forEach { (typeKey, label) ->
                        val isChecked = draftSelTypes.contains(typeKey)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked) Color(0xFF8338EC).copy(alpha = 0.2f) else Color(0xFF2C2C2E))
                                .border(BorderStroke(1.dp, if (isChecked) Color(0xFF8338EC) else Color.Transparent), RoundedCornerShape(8.dp))
                                .clickable {
                                    val current = draftSelTypes.toMutableSet()
                                    if (isChecked) {
                                        current.remove(typeKey)
                                    } else {
                                        current.add(typeKey)
                                    }
                                    draftSelTypes = current
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                                color = if (isChecked) Color.White else Color(0xFFD1D1D6)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Divider(color = Color(0xFF2C2C2E), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // 6. Action Panel: Apply, Reset, Save Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left action: Reset Filters to default
                    TextButton(
                        onClick = {
                            draftQuickDate = "All Time"
                            draftStartDate = null
                            draftEndDate = null
                            draftSelCategories = emptySet()
                            draftSelAccounts = emptySet()
                            draftSelTypes = setOf("INCOME", "EXPENSE", "TRANSFER")
                            viewModel.resetDashboardFilters()
                            Toast.makeText(context, "Filters reset to default", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset Icon", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset All", color = Color(0xFFFF6F59), fontSize = 13.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Save Presets Option
                        Button(
                            onClick = { showSaveDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Star, contentDescription = "Save Preset", modifier = Modifier.size(14.dp), tint = Color(0xFFFFB703))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Preset", fontSize = 11.sp, color = Color.White)
                        }

                        // Apply Filters Option
                        Button(
                            onClick = {
                                viewModel.applyDashboardFilters(
                                    quickDate = draftQuickDate,
                                    customStart = draftStartDate,
                                    customEnd = draftEndDate,
                                    categoryIds = draftSelCategories,
                                    accountIds = draftSelAccounts,
                                    types = draftSelTypes
                                )
                                Toast.makeText(context, "Filters applied successfully!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Apply Filters", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 7. Render Loaded Presets list
                if (savedPresets.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "SAVED PRESETS (TAP TO APPLY)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = Color(0xFF8E8E93)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedPresets.forEach { (presetName, _) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF2C2C2E))
                                    .clickable {
                                        viewModel.applyPreset(presetName)
                                        Toast.makeText(context, "Loaded preset: $presetName", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = presetName, fontSize = 11.sp, color = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            viewModel.deletePreset(presetName)
                                            Toast.makeText(context, "Preset deleted", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Preset", tint = Color(0xFFFF6F59), modifier = Modifier.size(11.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Dialog to save preset name
                if (showSaveDialog) {
                    androidx.compose.ui.window.Dialog(
                        onDismissRequest = { showSaveDialog = false }
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF2C2C2E)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Save Current Filter Preset",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = presetNameInput,
                                    onValueChange = { presetNameInput = it },
                                    label = { Text("Preset Name (e.g. Swiggy Expenses)", color = Color(0xFF8E8E93)) },
                                    textStyle = TextStyle(color = Color.White),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF8338EC),
                                        unfocusedBorderColor = Color(0xFF2C2C2E)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { showSaveDialog = false }) {
                                        Text("Cancel", color = Color(0xFF8E8E93))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            if (presetNameInput.trim().isNotEmpty()) {
                                                // Apply current draft states first
                                                viewModel.applyDashboardFilters(
                                                    quickDate = draftQuickDate,
                                                    customStart = draftStartDate,
                                                    customEnd = draftEndDate,
                                                    categoryIds = draftSelCategories,
                                                    accountIds = draftSelAccounts,
                                                    types = draftSelTypes
                                                )
                                                viewModel.savePreset(presetNameInput.trim())
                                                presetNameInput = ""
                                                showSaveDialog = false
                                                Toast.makeText(context, "Preset saved and applied!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Please provide a valid name", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC))
                                    ) {
                                        Text("Save", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardPeriodSelector(selectedPeriod: String, onPeriodSelected: (String) -> Unit) {
    val options = listOf("Weekly", "Monthly", "Quarterly", "Yearly")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1C1C1E))
            .padding(4.dp), // Snug outer padding p-1 (4.dp)
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (opt in options) {
            val active = selectedPeriod == opt
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp)) // rounded-lg inner button shape
                    .background(if (active) Color(0xFF2C2C2E) else Color.Transparent)
                    .clickable { onPeriodSelected(opt) }
                    .padding(vertical = 8.dp), // Custom py padding
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = opt,
                    color = if (active) Color.White else Color(0xFF8E8E93),
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun DonutChartCard(
    categoryExpenses: Map<String, Double>,
    categories: List<CategoryEntity>,
    totalExpenses: Double,
    currencySymbol: String,
    hideBalance: Boolean
) {
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    
    // Automatically reset selection if expenses map changes or is cleared
    LaunchedEffect(categoryExpenses) {
        selectedCategoryId = null
    }

    // Load progress animation on first display / updates
    val loadProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(categoryExpenses) {
        loadProgress.snapTo(0f)
        loadProgress.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = 800,
                easing = androidx.compose.animation.core.LinearOutSlowInEasing
            )
        )
    }

    // Spring animation configurations for each segment's stroke width and alpha independently
    val segmentWidths = remember { mutableMapOf<String, androidx.compose.animation.core.Animatable<Float, *>>() }
    val segmentAlphas = remember { mutableMapOf<String, androidx.compose.animation.core.Animatable<Float, *>>() }

    categoryExpenses.keys.forEach { catId ->
        val widthAnim = segmentWidths.getOrPut(catId) { androidx.compose.animation.core.Animatable(24f) }
        val alphaAnim = segmentAlphas.getOrPut(catId) { androidx.compose.animation.core.Animatable(1f) }

        val isSelected = selectedCategoryId == catId
        val anySelected = selectedCategoryId != null

        val targetWidth = if (anySelected) {
            if (isSelected) 34f else 18f
        } else {
            24f
        }

        val targetAlpha = if (anySelected) {
            if (isSelected) 1f else 0.22f
        } else {
            1f
        }

        LaunchedEffect(targetWidth) {
            widthAnim.animateTo(
                targetValue = targetWidth,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        LaunchedEffect(targetAlpha) {
            alphaAnim.animateTo(
                targetValue = targetAlpha,
                animationSpec = tween(250, easing = LinearOutSlowInEasing)
            )
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF242429), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Spending Breakdown",
                fontSize = 14.sp,
                color = Color(0xFF8E8E93),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Box for the donut canvas with text overlay inside
            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(170.dp)
                        .pointerInput(categoryExpenses, totalExpenses) {
                            detectTapGestures { tapPosition ->
                                if (categoryExpenses.isEmpty() || totalExpenses == 0.0) return@detectTapGestures
                                
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dx = tapPosition.x - center.x
                                val dy = tapPosition.y - center.y
                                val distance = Math.sqrt((dx * dx + dy * dy).toDouble())
                                
                                // Precise active ring click areas
                                val minRadius = 40.dp.toPx()
                                val maxRadius = 90.dp.toPx()
                                
                                if (distance in minRadius..maxRadius) {
                                    val angleRad = Math.atan2(dy.toDouble(), dx.toDouble())
                                    val angleDeg = Math.toDegrees(angleRad)
                                    val normalizedAngle = (angleDeg + 360) % 360
                                    // Adjust for -90 degrees starting angle
                                    val arcAngle = (normalizedAngle + 90) % 360
                                    
                                    var currentAccumulatedAngle = 0f
                                    var clickedCatId: String? = null
                                    
                                    for ((catId, amt) in categoryExpenses) {
                                        val proportion = amt / totalExpenses
                                        val sweepAngle = proportion * 360f
                                        val endAngle = currentAccumulatedAngle + sweepAngle
                                        if (arcAngle >= currentAccumulatedAngle && arcAngle < endAngle) {
                                            clickedCatId = catId
                                            break
                                        }
                                        currentAccumulatedAngle = endAngle.toFloat()
                                    }
                                    
                                    selectedCategoryId = if (selectedCategoryId == clickedCatId) {
                                        null // Toggle deselect
                                    } else {
                                        clickedCatId
                                    }
                                } else {
                                    selectedCategoryId = null // Tap outside clears selection
                                }
                            }
                        }
                ) {
                    val sizeValue = size.minDimension - 40.dp.toPx()
                    val sizeObject = Size(sizeValue, sizeValue)
                    val offset = Offset((size.width - sizeValue) / 2f, (size.height - sizeValue) / 2f)

                    if (categoryExpenses.isEmpty() || totalExpenses == 0.0) {
                        drawArc(
                            color = Color(0xFF242429),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = offset,
                            size = sizeObject,
                            style = Stroke(width = 24.dp.toPx())
                        )
                    } else {
                        val gapAngle = if (categoryExpenses.size > 1) 4f else 0f
                        var startAngle = -90f
                        for ((catId, amt) in categoryExpenses) {
                            val proportion = amt / totalExpenses
                            val sweepAngle = (proportion * 360f).toFloat() * loadProgress.value

                            val widthValue = segmentWidths[catId]?.value ?: 24f
                            val alphaValue = segmentAlphas[catId]?.value ?: 1f

                            val catColorHex = categories.find { it.id == catId }?.colorHex ?: "#94A3B8"
                            val arcColor = parseColor(catColorHex).copy(alpha = alphaValue)

                            // Apply crisp gaps between segments dynamically
                            val gapToUse = if (sweepAngle > gapAngle * 2) gapAngle else sweepAngle / 3f
                            val startDrawAngle = startAngle + gapToUse / 2f
                            val sweepDrawAngle = maxOf(0.1f, sweepAngle - gapToUse)

                            drawArc(
                                color = arcColor,
                                startAngle = startDrawAngle,
                                sweepAngle = sweepDrawAngle,
                                useCenter = false,
                                topLeft = offset,
                                size = sizeObject,
                                style = Stroke(width = widthValue.dp.toPx(), cap = StrokeCap.Butt)
                            )
                            startAngle += sweepAngle
                        }
                    }
                }

                // Smoothly animated metrics overlay in the center
                Crossfade(
                    targetState = selectedCategoryId,
                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                    label = "centerMetrics"
                ) { selId ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(26.dp)
                    ) {
                        if (selId == null) {
                            val amountStr = if (hideBalance) "••••" else String.format("%.2f", totalExpenses)
                            Text(
                                text = "$currencySymbol$amountStr",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Spent",
                                fontSize = 11.sp,
                                color = Color(0xFF8E8E93),
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            val cat = categories.find { it.id == selId }
                            val color = parseColor(cat?.colorHex ?: "#94A3B8")
                            val amt = categoryExpenses[selId] ?: 0.0
                            val amountStr = if (hideBalance) "••••" else String.format("%.2f", amt)
                            val pct = if (totalExpenses > 0.0) ((amt / totalExpenses) * 100) else 0.0
                            
                            Text(
                                text = "$currencySymbol$amountStr",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${cat?.name ?: "Category"} (${String.format("%.1f", pct)}%)",
                                fontSize = 11.sp,
                                color = color,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Mini inline chips indicating categories in use
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center
            ) {
                if (categoryExpenses.isEmpty()) {
                    Text(text = "No expenses recorded", fontSize = 12.sp, color = Color(0xFF8E8E93))
                } else {
                    for ((catId, amt) in categoryExpenses) {
                        val matched = categories.find { it.id == catId } ?: continue
                        val color = parseColor(matched.colorHex)
                        val isMatchedSelected = selectedCategoryId == catId
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isMatchedSelected) color.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable {
                                    selectedCategoryId = if (isMatchedSelected) null else catId
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${matched.name} (${String.format("%.0f", (amt / totalExpenses) * 100)}%)",
                                color = if (selectedCategoryId == null || isMatchedSelected) Color.White else Color(0xFF8E8E93),
                                fontSize = 11.sp,
                                fontWeight = if (isMatchedSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BalanceSummaryGrid(
    income: Double,
    expense: Double,
    net: Double,
    currencySymbol: String,
    hideBalance: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Border y: draw horizontal lines at top and bottom
                val strokeW = 1.dp.toPx()
                drawLine(
                    color = Color(0xFF1C1C1E),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = strokeW
                )
                drawLine(
                    color = Color(0xFF1C1C1E),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = strokeW
                )
            }
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Income Column
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "INCOME",
                    color = Color(0xFF8E8E93),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val incomeStr = if (hideBalance) "••••" else String.format("%.2f", income)
                Text(
                    text = "+$currencySymbol$incomeStr",
                    color = Color(0xFF10B981), // Emerald 400
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color(0xFF1C1C1E))
            )

            // Expenses Column
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "EXPENSES",
                    color = Color(0xFF8E8E93),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val expenseStr = if (hideBalance) "••••" else String.format("%.2f", expense)
                Text(
                    text = "-$currencySymbol$expenseStr",
                    color = Color(0xFFFB7185), // Crimson/Coral 400
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color(0xFF1C1C1E))
            )

            // Balance Column
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "BALANCE",
                    color = Color(0xFF8E8E93),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                val netStr = if (hideBalance) "••••" else String.format("%.2f", net)
                Text(
                    text = "${if (net >= 0) "" else "-"}$currencySymbol${if (net >= 0) netStr else String.format("%.2f", -net)}",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    account: AccountEntity?,
    currencySymbol: String,
    hideBalance: Boolean,
    onDeleteClick: () -> Unit,
    onEditClick: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val amountColor = if (transaction.type == "INCOME") Color(0xFF06D6A0) else Color.White
    val prefix = if (transaction.type == "INCOME") "+" else "-"
    val catColor = parseColor(category?.colorHex ?: "#94A3B8")

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Vector icon bubble inside Category custom color background
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (category != null && category.emoji.isNotEmpty()) {
                        Text(
                            text = category.emoji,
                            fontSize = 20.sp,
                            style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        )
                    } else {
                        Icon(
                            imageVector = getCategoryIcon(transaction.categoryId),
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    val title = if (transaction.isTransfer) {
                        "Transferred to ${account?.name ?: "Wallet"}"
                    } else {
                        transaction.note.ifEmpty { category?.name ?: "Unknown" }
                    }
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val accText = account?.name ?: "Cash"
                        Text(
                            text = accText,
                            fontSize = 11.sp,
                            color = Color(0xFF8E8E93)
                        )
                        if (transaction.isRecurring) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF8338EC).copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Recurring",
                                    fontSize = 8.sp,
                                    color = Color(0xFFD0BCFF),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            val amtText = if (hideBalance) "••••" else String.format("%.2f", transaction.amount)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$prefix$currencySymbol$amtText",
                    color = amountColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.width(6.dp))
                // Clean delete trigger
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete item logo",
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFF1C1C1E),
            titleContentColor = Color.White,
            textContentColor = Color(0xFF8E8E93),
            title = { Text("Delete Transaction?") },
            text = { Text("This will permanently delete this record from on-device logs.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClick()
                        showDeleteConfirm = false
                    }
                ) {
                    Text("Delete", color = Color(0xFFFF6F59))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = Color.White)
                }
            }
        )
    }
}

// ==========================================
// 2. ANALYTICS / REPORTS
// ==========================================
@Composable
fun AnalyticsScreen(viewModel: QuantoViewModel) {
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val cats by viewModel.categories.collectAsStateWithLifecycle()
    val baseCurr by viewModel.baseCurrency.collectAsStateWithLifecycle()
    val hideBal by viewModel.hideBalances.collectAsStateWithLifecycle()
    val startDay by viewModel.monthStartDay.collectAsStateWithLifecycle()

    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    var periodSelected by remember { mutableStateOf("Monthly") }
    val selectedCatId by viewModel.selectedAnalyticsCategory.collectAsStateWithLifecycle()

    val currencySymbol = viewModel.getCurrencySymbol(baseCurr)

    // Calculate aggregated metrics over the pre-calculated past 6 time brackets
    // Each timeframe corresponds to a month cycle or week depending on selectors
    val nowCal = Calendar.getInstance()
    val brackets = mutableListOf<Pair<Long, Long>>() // start, end timestamps
    val labels = mutableListOf<String>()

    val sdfLabel = SimpleDateFormat("MMM", Locale.getDefault())

    // Populate past 6 monthly blocks respecting Month Start Day
    for (i in 5 downTo 0) {
        val calStart = Calendar.getInstance()
        calStart.add(Calendar.MONTH, -i)
        val currentDay = calStart.get(Calendar.DAY_OF_MONTH)
        if (currentDay < startDay) {
            calStart.add(Calendar.MONTH, -1)
        }
        calStart.set(Calendar.DAY_OF_MONTH, startDay.coerceAtMost(calStart.getActualMaximum(Calendar.DAY_OF_MONTH)))
        calStart.set(Calendar.HOUR_OF_DAY, 0)
        calStart.set(Calendar.MINUTE, 0)
        calStart.set(Calendar.SECOND, 0)
        calStart.set(Calendar.MILLISECOND, 0)
        val st = calStart.timeInMillis

        val calEnd = Calendar.getInstance()
        calEnd.timeInMillis = st
        calEnd.add(Calendar.MONTH, 1)
        calEnd.add(Calendar.DAY_OF_YEAR, -1)
        calEnd.set(Calendar.HOUR_OF_DAY, 23)
        calEnd.set(Calendar.MINUTE, 59)
        calEnd.set(Calendar.SECOND, 59)
        val nd = calEnd.timeInMillis

        brackets.add(Pair(st, nd))
        labels.add(sdfLabel.format(Date(st)))
    }

    // Measure total expense for each bracket
    val expensePerBracket = brackets.map { (st, nd) ->
        txs.filter { it.date in st..nd && it.type == "EXPENSE" && !it.isTransfer }.sumOf { it.amount }
    }
    val maxExpense = expensePerBracket.maxOrNull()?.coerceAtLeast(10.0) ?: 10.0

    // Get transactions for the current/latest bracket
    val activeBracketRange = brackets.lastOrNull() ?: Pair(0L, System.currentTimeMillis())
    val activeTx = txs.filter { it.date in activeBracketRange.first..activeBracketRange.second }

    // List of category aggregations
    val catSpends = activeTx.filter { it.type == "EXPENSE" && !it.isTransfer }
        .groupBy { it.categoryId }
        .map { (catId, items) ->
            val total = items.sumOf { it.amount }
            val matchedName = cats.find { it.id == catId }?.name ?: "Other"
            val matchedEmoji = ""
            val matchedColor = cats.find { it.id == catId }?.colorHex ?: "#94A3B8"
            CategoryAgg(catId, matchedName, matchedEmoji, matchedColor, total)
        }.sortedByDescending { it.amount }

    val totalSpent = catSpends.sumOf { it.amount }

    // Filter transactions list for custom drilldown
    val listToShow = activeTx.filter {
        it.type == "EXPENSE" && (selectedCatId == null || it.categoryId == selectedCatId)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 24.dp)) {
                Text(
                    text = "QUANTO",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Analytics",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Custom drawn bar chart using Canvas blocks
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Last 6 Cycles Expenditure",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        for (i in 0 until 6) {
                            val amt = expensePerBracket.getOrNull(i) ?: 0.0
                            val label = labels.getOrNull(i) ?: ""
                            val ratio = (amt / maxExpense).toFloat().coerceIn(0.04f, 1.0f)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                val amountStr = if (hideBal) "••" else String.format("%.0f", amt)
                                Text(
                                    text = "$currencySymbol$amountStr",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight(ratio)
                                        .width(26.dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(
                                            if (i == 5) Color(0xFF8338EC) else Color(0xFF333336)
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    color = Color(0xFF8E8E93),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category breakdown headers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Category Breakdown",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (selectedCatId != null) {
                    Text(
                        text = "Clear filter",
                        fontSize = 12.sp,
                        color = Color(0xFF06D6A0),
                        modifier = Modifier
                            .clickable { viewModel.selectAnalyticsCategory(null) }
                            .padding(4.dp)
                    )
                }
            }
        }

        if (catSpends.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(text = "No category data available.", color = Color(0xFF8E8E93), fontSize = 13.sp)
                    }
                }
            }
        } else {
            items(catSpends) { catItem ->
                val ratio = if (totalSpent > 0) catItem.amount / totalSpent else 0.0
                val active = selectedCatId == catItem.id

                CategoryBreakdownRow(
                    catAgg = catItem,
                    percent = ratio,
                    currencySymbol = currencySymbol,
                    hideBalance = hideBal,
                    isSelected = active,
                    onRowClick = {
                        viewModel.selectAnalyticsCategory(
                            if (active) null else catItem.id
                        )
                    }
                )
            }
        }

        // Drilldown log items header
        if (listToShow.isNotEmpty()) {
            item {
                Text(
                    text = if (selectedCatId == null) "All Logged Items" else "Filtered Items",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(listToShow) { tx ->
                val matchedCat = cats.find { it.id == tx.categoryId }
                val matchedAcc = viewModel.accounts.value.find { it.id == tx.accountId }
                TransactionRowItem(
                    transaction = tx,
                    category = matchedCat,
                    account = matchedAcc,
                    currencySymbol = currencySymbol,
                    hideBalance = hideBal,
                    onDeleteClick = { viewModel.deleteTransaction(tx.id) },
                    onEditClick = { editingTransaction = tx }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (editingTransaction != null) {
        EditTransactionDialog(
            transaction = editingTransaction!!,
            viewModel = viewModel,
            onDismiss = { editingTransaction = null }
        )
    }
}

data class CategoryAgg(
    val id: String,
    val name: String,
    val emoji: String,
    val colorHex: String,
    val amount: Double
)

@Composable
fun CategoryBreakdownRow(
    catAgg: CategoryAgg,
    percent: Double,
    currencySymbol: String,
    hideBalance: Boolean,
    isSelected: Boolean,
    onRowClick: () -> Unit
) {
    val color = parseColor(catAgg.colorHex)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF2C2C2E) else Color(0xFF1C1C1E)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRowClick() }
            .border(
                width = if (isSelected) 1.dp else 0.dp,
                color = if (isSelected) color else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (catAgg.emoji.isNotEmpty()) {
                            Text(
                                text = catAgg.emoji,
                                fontSize = 16.sp,
                                style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            )
                        } else {
                            Icon(
                                imageVector = getCategoryIcon(catAgg.id),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = catAgg.name,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val amountStr = if (hideBalance) "••••" else String.format("%.2f", catAgg.amount)
                Text(
                    text = "$currencySymbol$amountStr (${String.format("%.0f", percent * 100)}%)",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            // Proportional indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2E))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percent.toFloat().coerceIn(0.01f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

// ==========================================
// 3. BUDGETS
// ==========================================
@Composable
fun BudgetsScreen(viewModel: QuantoViewModel) {
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val cats by viewModel.categories.collectAsStateWithLifecycle()
    val txs by viewModel.transactions.collectAsStateWithLifecycle()
    val baseCurr by viewModel.baseCurrency.collectAsStateWithLifecycle()
    val hideBal by viewModel.hideBalances.collectAsStateWithLifecycle()
    val startDay by viewModel.monthStartDay.collectAsStateWithLifecycle()

    val currencySymbol = viewModel.getCurrencySymbol(baseCurr)

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    // Aggregate values
    val currentPeriod = viewModel.getCurrentPeriodRange("Monthly", startDay)

    val expenseList = txs.filter {
        it.date in currentPeriod.first..currentPeriod.second && it.type == "EXPENSE" && !it.isTransfer
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "QUANTO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF8E8E93),
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "Budgets",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add budget icon")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "New Plan", fontSize = 12.sp)
                }
            }
        }

        // Budget Card Listings
        if (budgets.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No budgets created.\nTap 'New Plan' to structure limits.",
                            color = Color(0xFF8E8E93),
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(budgets) { budget ->
                // Split categories bound to budget
                val boundCatIds = budget.categoryIds.split(",").filter { it.isNotEmpty() }
                val boundCategories = cats.filter { it.id in boundCatIds }

                // Sum expenses whose categories matches budget
                val spent = expenseList.filter { it.categoryId in boundCatIds }.sumOf { it.amount }

                BudgetProgessCard(
                    budget = budget,
                    cats = boundCategories,
                    spent = spent,
                    totalAllCats = cats,
                    currencySymbol = currencySymbol,
                    hideBalance = hideBal,
                    onEditClick = { editingBudget = budget },
                    onDeleteClick = { viewModel.deleteBudget(budget.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Budget Editor/Creator Dialog Modal
    if (showCreateDialog) {
        BudgetEditorDialog(
            viewModel = viewModel,
            budgetToEdit = null,
            onDismiss = { showCreateDialog = false }
        )
    }

    if (editingBudget != null) {
        BudgetEditorDialog(
            viewModel = viewModel,
            budgetToEdit = editingBudget,
            onDismiss = { editingBudget = null }
        )
    }
}

@Composable
fun BudgetProgessCard(
    budget: BudgetEntity,
    cats: List<CategoryEntity>,
    spent: Double,
    totalAllCats: List<CategoryEntity>,
    currencySymbol: String,
    hideBalance: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val limit = budget.limitAmount
    val fraction = if (limit > 0) (spent / limit).toFloat() else 0f
    val remaining = limit - spent

    // Primary accent color drawn from first selected category
    val primaryColorHex = cats.firstOrNull()?.colorHex ?: "#94A3B8"
    val barColor = parseColor(primaryColorHex)

    val overSpend = spent > limit

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (overSpend) 1.dp else 0.dp,
                color = barColor.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = budget.name,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // Contributed category chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        for (cat in cats) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF2C2C2E))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = cat.name,
                                    fontSize = 10.sp,
                                    color = parseColor(cat.colorHex)
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditClick) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit budget logo", tint = Color.White)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete budget logo", tint = Color(0xFF8E8E93))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Custom ProgressBar (Calm cohesive color, no red)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2E))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val spentStr = if (hideBalance) "••••" else String.format("%.0f", spent)
                val limitStr = if (hideBalance) "••••" else String.format("%.0f", limit)

                Text(
                    text = "Spent $currencySymbol$spentStr of $currencySymbol$limitStr",
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )

                val remStr = if (hideBalance) "••••" else String.format("%.0f", Math.abs(remaining))
                if (overSpend) {
                    Text(
                        text = "Overspent by $currencySymbol$remStr",
                        fontSize = 12.sp,
                        color = barColor,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "$currencySymbol$remStr remaining",
                        fontSize = 12.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xFF1C1C1E),
            titleContentColor = Color.White,
            textContentColor = Color(0xFF8E8E93),
            title = { Text("Delete Budget Plan?") },
            text = { Text("Removing this budget will delete the tracking limit. Your logged transaction data is untouched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClick()
                        showDeleteConfirm = false
                    }
                ) {
                    Text("Remove", color = Color(0xFFFF6F59))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = Color.White)
                }
            }
        )
    }
}

// ==========================================
// BUDGET CREATOR / EDITOR MODAL
// ==========================================
@Composable
fun BudgetEditorDialog(
    viewModel: QuantoViewModel,
    budgetToEdit: BudgetEntity?,
    onDismiss: () -> Unit
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf(budgetToEdit?.name ?: "") }
    var limitInput by remember { mutableStateOf(budgetToEdit?.limitAmount?.toString() ?: "") }

    // Crucial UX detail: Hold state persistence safely and parse
    val initialSelectedList = budgetToEdit?.categoryIds?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
    var selectedCategoryIds by remember { mutableStateOf(initialSelectedList.toSet()) }

    var showError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (budgetToEdit == null) "Create Budget Plan" else "Edit Budget Plan",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plan Name (e.g. Groceries)") },
                    textStyle = TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF8338EC),
                        unfocusedBorderColor = Color(0xFF2C2C2E),
                        focusedLabelColor = Color(0xFF8338EC),
                        unfocusedLabelColor = Color(0xFF8E8E93)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it },
                    label = { Text("Limit Spending Amount") },
                    textStyle = TextStyle(color = Color.White),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF8338EC),
                        unfocusedBorderColor = Color(0xFF2C2C2E),
                        focusedLabelColor = Color(0xFF8338EC),
                        unfocusedLabelColor = Color(0xFF8E8E93)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Assign Categories",
                    fontSize = 13.sp,
                    color = Color(0xFF8E8E93),
                    fontWeight = FontWeight.Bold
                )

                // Selectable vertical list scrollable
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0D0D0D))
                        .padding(6.dp)
                ) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(categories) { cat ->
                            val isChecked = selectedCategoryIds.contains(cat.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCategoryIds = if (isChecked) {
                                            selectedCategoryIds - cat.id
                                        } else {
                                            selectedCategoryIds + cat.id
                                        }
                                    }
                                    .padding(vertical = 4.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (cat.emoji.isNotEmpty()) {
                                        Text(
                                            text = cat.emoji,
                                            fontSize = 16.sp,
                                            style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = getCategoryIcon(cat.id),
                                            contentDescription = null,
                                            tint = parseColor(cat.colorHex),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = cat.name, color = parseColor(cat.colorHex), fontSize = 13.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isChecked) parseColor(cat.colorHex) else Color(0xFF2C2C2E)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected category",
                                            tint = Color.Black,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showError) {
                    Text(
                        text = "Please complete Name, Amount, and select at least one Category.",
                        color = Color(0xFFFF6F59),
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.White)
                    }
                    Button(
                        onClick = {
                            val limitVal = limitInput.toDoubleOrNull()
                            if (name.trim().isNotEmpty() && limitVal != null && selectedCategoryIds.isNotEmpty()) {
                                if (budgetToEdit == null) {
                                    viewModel.addBudget(name, limitVal, selectedCategoryIds.toList())
                                } else {
                                    viewModel.updateBudget(budgetToEdit.id, name, limitVal, selectedCategoryIds.toList())
                                }
                                onDismiss()
                            } else {
                                showError = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC))
                    ) {
                        Text("Save Plan")
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. ADD TRANSACTION DIALOG WITH NUMERIC KEYPAD
// ==========================================
@Composable
fun AddTransactionDialog(
    viewModel: QuantoViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cats by viewModel.categories.collectAsStateWithLifecycle()
    val accs by viewModel.accounts.collectAsStateWithLifecycle()
    val baseCurr by viewModel.baseCurrency.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    var activeType by remember { mutableStateOf("EXPENSE") } // "EXPENSE" or "INCOME"
    var isTransfer by remember { mutableStateOf(false) }

    // Dynamic state trackers
    var amountEntered by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var selectedAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var selectedTargetAccount by remember { mutableStateOf<AccountEntity?>(null) } // for Transfers

    // Date Tracker (Integrates suggested date based on 15 minute memory logic)
    val suggestedDate = remember { viewModel.getSuggestedTransactionDate() }
    var chosenDateMillis by remember { mutableStateOf(suggestedDate) }

    var memoText by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) }
    var recurrenceFreq by remember { mutableStateOf("Monthly") }

    // Category Selector Sheet State
    var showCategorySheet by remember { mutableStateOf(false) }

    // Frequency sorting calculation
    val categoryFrequencies = remember(transactions) {
        transactions.filter { it.type == "EXPENSE" }
            .groupBy { it.categoryId }
            .mapValues { it.value.size }
    }
    val sortedCategories = remember(cats, categoryFrequencies) {
        cats.sortedWith(
            compareByDescending<CategoryEntity> { categoryFrequencies[it.id] ?: 0 }
                .thenBy { it.name }
        )
    }

    // Pre-select defaults safely
    LaunchedEffect(cats, accs) {
        if (selectedCategory == null && cats.isNotEmpty()) {
            selectedCategory = cats.first()
        }
        if (selectedAccount == null && accs.isNotEmpty()) {
            selectedAccount = accs.first()
        }
        if (selectedTargetAccount == null && accs.size > 1) {
            selectedTargetAccount = accs.last()
        }
    }

    // Keypad selection triggers
    val onKeyTap: (String) -> Unit = { key ->
        when (key) {
            "⌫" -> {
                if (amountEntered.isNotEmpty()) {
                    amountEntered = amountEntered.dropLast(1)
                }
            }
            "." -> {
                if (!amountEntered.contains(".")) {
                    amountEntered = if (amountEntered.isEmpty()) "0." else "$amountEntered."
                }
            }
            else -> {
                if (amountEntered == "0" && key == "0") {
                    // ignore
                } else {
                    amountEntered += key
                }
            }
        }
    }

    // Quick presets (shortcuts)
    val onShortcutTap: (ShortcutEntity) -> Unit = { sc ->
        amountEntered = sc.amount.toString()
        selectedCategory = cats.find { it.id == sc.categoryId } ?: selectedCategory
        selectedAccount = accs.find { it.id == sc.accountId } ?: selectedAccount
        memoText = sc.note
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            // Main wide dialog sheet card occupying 92% of height, full width
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF121214)),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .navigationBarsPadding()
                    .imePadding()
                    .clickable(enabled = false) {} // block clicks
                    .border(1.dp, Color(0xFF242429), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header and Close
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTransfer) "Account Transfer" else "Add Transaction Logs",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF242429))
                                        .clickable { onDismiss() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close trigger icon",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Expense/Income/Transfer segmented swapper
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0D0D0F))
                                    .border(1.dp, Color(0xFF242429), RoundedCornerShape(14.dp))
                                    .padding(4.dp)
                            ) {
                                listOf(
                                    "EXPENSE" to "Expense",
                                    "INCOME" to "Income",
                                    "TRANSFER" to "Transfer"
                                ).forEach { (typeKey, label) ->
                                    val isSelected = if (typeKey == "TRANSFER") isTransfer else (activeType == typeKey && !isTransfer)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) Color(0xFF242429) else Color.Transparent)
                                            .clickable {
                                                if (typeKey == "TRANSFER") {
                                                    isTransfer = true
                                                    activeType = "EXPENSE"
                                                } else {
                                                    isTransfer = false
                                                    activeType = typeKey
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color.White else Color(0xFF8E8E93),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Mega Display Amount Card
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0D0D0F))
                                    .border(1.dp, Color(0xFF242429), RoundedCornerShape(16.dp))
                                    .padding(20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                val displayAmt = if (amountEntered.isEmpty()) "0.00" else amountEntered
                                val displayColor = when {
                                    isTransfer -> Color(0xFFD0BCFF)
                                    activeType == "INCOME" -> Color(0xFF06D6A0)
                                    else -> Color.White
                                }
                                Text(
                                    text = "${viewModel.getCurrencySymbol(baseCurr)} $displayAmt",
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Black,
                                    color = displayColor
                                )
                            }
                        }

                        // Presets row (Shortcuts)
                        if (shortcuts.isNotEmpty() && !isTransfer) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Preset Shortcuts",
                                        color = Color(0xFF8E8E93),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (sc in shortcuts) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFF1C1C1E))
                                                    .border(1.dp, Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                                                    .clickable { onShortcutTap(sc) }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Text(text = sc.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selector Elements: Side-by-Side Account Selector & Category Trigger Button
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // 1. Account Selection List
                                Text(
                                    text = if (isTransfer) "From Account / Source Wallet" else "Payment Wallet / Account",
                                    color = Color(0xFF8E8E93),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (acc in accs) {
                                        val active = selectedAccount?.id == acc.id
                                        val color = parseColor(acc.colorHex)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active) color else Color(0xFF1C1C1E))
                                                .border(1.dp, if (active) Color.Transparent else Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                                                .clickable { selectedAccount = acc }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = acc.name,
                                                color = if (active) Color.Black else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                // 2. Category Trigger Selector (Hidden in transfer)
                                if (!isTransfer) {
                                    Text(
                                        text = "Category Selection",
                                        color = Color(0xFF8E8E93),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val catColor = parseColor(selectedCategory?.colorHex ?: "#94A3B8")
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, Color(0xFF2C2C32), RoundedCornerShape(14.dp))
                                            .clickable { showCategorySheet = true }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(catColor.copy(alpha = 0.15f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val selCat = selectedCategory
                                                    if (selCat != null && selCat.emoji.isNotEmpty()) {
                                                        Text(
                                                            text = selCat.emoji,
                                                            fontSize = 18.sp,
                                                            style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = getCategoryIcon(selCat?.id ?: "c_miscellaneous"),
                                                            contentDescription = null,
                                                            tint = catColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = selectedCategory?.name ?: "No Category Selected",
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Tap to swap category",
                                                        color = Color(0xFF8E8E93),
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Dropdown Chevron",
                                                tint = Color(0xFF8E8E93)
                                            )
                                        }
                                    }
                                }

                                // 3. Target Account Selector (Transfer Exclusive)
                                if (isTransfer) {
                                    Text(
                                        text = "To Account / Target Wallet",
                                        color = Color(0xFF8E8E93),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (acc in accs) {
                                            if (acc.id == selectedAccount?.id) continue
                                            val active = selectedTargetAccount?.id == acc.id
                                            val color = parseColor(acc.colorHex)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (active) color else Color(0xFF1C1C1E))
                                                    .border(1.dp, if (active) Color.Transparent else Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                                                    .clickable { selectedTargetAccount = acc }
                                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = acc.name,
                                                    color = if (active) Color.Black else Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Wide Premium Keypad
                        item {
                            val keys = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf(".", "0", "⌫")
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0D0D0F), shape = RoundedCornerShape(18.dp))
                                    .border(1.dp, Color(0xFF242429), RoundedCornerShape(18.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (row in keys) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (key in row) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(2.2f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF161618))
                                                    .clickable { onKeyTap(key) }
                                                    .testTag("keypad_key_$key"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = key,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Dates & Cycles selection
                        item {
                            val sdfFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                            val dateLabel = sdfFormatter.format(Date(chosenDateMillis))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Date Picker Card
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1C1C1E))
                                        .border(1.dp, Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val calendar = Calendar.getInstance().apply { timeInMillis = chosenDateMillis }
                                            DatePickerDialog(
                                                context,
                                                { _, y, m, d ->
                                                    val out = Calendar.getInstance().apply {
                                                        set(Calendar.YEAR, y)
                                                        set(Calendar.MONTH, m)
                                                        set(Calendar.DAY_OF_MONTH, d)
                                                    }
                                                    chosenDateMillis = out.timeInMillis
                                                    viewModel.reportDateSelected(out.timeInMillis)
                                                },
                                                calendar.get(Calendar.YEAR),
                                                calendar.get(Calendar.MONTH),
                                                calendar.get(Calendar.DAY_OF_MONTH)
                                            ).show()
                                        }
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "📅  $dateLabel", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }

                                // Recurrence Selector Card
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isRecurring) Color(0xFF8338EC).copy(alpha = 0.2f) else Color(0xFF1C1C1E)
                                        )
                                        .border(
                                            1.dp,
                                            if (isRecurring) Color(0xFF8338EC) else Color(0xFF2C2C32),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { isRecurring = !isRecurring }
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isRecurring) "🔁  Every Month" else "🔁  Once off",
                                        color = if (isRecurring) Color(0xFFD0BCFF) else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Text Field Note
                        item {
                            OutlinedTextField(
                                value = memoText,
                                onValueChange = { memoText = it },
                                label = { Text("Note / Memo Details (Optional)") },
                                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                maxLines = 1,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF06D6A0),
                                    unfocusedBorderColor = Color(0xFF2C2C32),
                                    focusedLabelColor = Color(0xFF06D6A0),
                                    focusedContainerColor = Color(0xFF1C1C1E),
                                    unfocusedContainerColor = Color(0xFF1C1C1E)
                                ),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                            )
                        }

                        // CTA Submit trigger
                        item {
                            Button(
                                onClick = {
                                    val amountParsed = amountEntered.toDoubleOrNull() ?: 0.0
                                    if (amountParsed > 0.0) {
                                        if (isTransfer) {
                                            val sourceAccId = selectedAccount?.id ?: "a_debit"
                                            val destAccId = selectedTargetAccount?.id ?: "a_cash"

                                            viewModel.addTransaction(
                                                amount = amountParsed,
                                                type = "EXPENSE",
                                                categoryId = "c_miscellaneous",
                                                accountId = sourceAccId,
                                                date = chosenDateMillis,
                                                note = memoText.ifEmpty { "Fund Transfer" },
                                                isRecurring = isRecurring,
                                                recurringFrequency = if (isRecurring) recurrenceFreq else null,
                                                isTransfer = true,
                                                transferTargetAccountId = destAccId
                                            )
                                        } else {
                                            viewModel.addTransaction(
                                                amount = amountParsed,
                                                type = activeType,
                                                categoryId = selectedCategory?.id ?: "c_miscellaneous",
                                                accountId = selectedAccount?.id ?: "a_debit",
                                                date = chosenDateMillis,
                                                note = memoText,
                                                isRecurring = isRecurring,
                                                recurringFrequency = if (isRecurring) recurrenceFreq else null
                                            )
                                        }
                                        onDismiss()
                                    } else {
                                        Toast.makeText(context, "Please configure an amount first.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF06D6A0)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("keypad_confirm_button")
                            ) {
                                Text(text = "Save Record Logs", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }

                    // Sliding Category Bottom Sheet Overlay (55% Height)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showCategorySheet,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.5f))
                                .clickable { showCategorySheet = false },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.58f)
                                    .navigationBarsPadding()
                                    .imePadding()
                                    .clickable(enabled = false) {}
                                    .border(1.dp, Color(0xFF28282D), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = 8.dp)
                                ) {
                                    // Drag indicator bar
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .width(42.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF323238))
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Sheet title & query
                                    Text(
                                        text = "Select Category Tag",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    )

                                    var searchQuery by remember { mutableStateOf("") }
                                    val filteredCategories = remember(sortedCategories, searchQuery) {
                                        if (searchQuery.isBlank()) {
                                            sortedCategories
                                        } else {
                                            sortedCategories.filter { it.name.contains(searchQuery, ignoreCase = true) }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Search transactions category name...", color = Color(0xFF727278), fontSize = 13.sp) },
                                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search icon label", tint = Color(0xFF727278), modifier = Modifier.size(18.dp)) },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF06D6A0),
                                            unfocusedBorderColor = Color(0xFF2C2C32),
                                            focusedContainerColor = Color(0xFF0D0D0F),
                                            unfocusedContainerColor = Color(0xFF0D0D0F)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    )

                                    LazyColumn(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentPadding = PaddingValues(bottom = 80.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val chunkedCategories = filteredCategories.chunked(3)
                                        items(chunkedCategories) { chunk ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                for (cat in chunk) {
                                                    val isSelected = selectedCategory?.id == cat.id
                                                    val cardColor = parseColor(cat.colorHex)
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(if (isSelected) cardColor.copy(alpha = 0.15f) else Color(0xFF0D0D0F))
                                                            .border(
                                                                width = 1.dp,
                                                                color = if (isSelected) cardColor else Color(0xFF242429),
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                            .clickable {
                                                                selectedCategory = cat
                                                                showCategorySheet = false
                                                            }
                                                            .padding(vertical = 14.dp, horizontal = 4.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            if (cat.emoji.isNotEmpty()) {
                                                                Text(
                                                                    text = cat.emoji,
                                                                    fontSize = 24.sp,
                                                                    style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                                                    modifier = Modifier.size(24.dp)
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = getCategoryIcon(cat.id),
                                                                    contentDescription = null,
                                                                    tint = cardColor,
                                                                    modifier = Modifier.size(24.dp)
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            Text(
                                                                text = cat.name,
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            val usageCount = categoryFrequencies[cat.id] ?: 0
                                                            if (usageCount > 0) {
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(
                                                                    text = "$usageCount uses",
                                                                    color = Color(0xFF8E8E93),
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (chunk.size < 3) {
                                                    repeat(3 - chunk.size) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                        item {
                                            Spacer(modifier = Modifier.height(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(viewModel: QuantoViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val monthStartDay by viewModel.monthStartDay.collectAsStateWithLifecycle()
    val baseCurr by viewModel.baseCurrency.collectAsStateWithLifecycle()
    val hideBal by viewModel.hideBalances.collectAsStateWithLifecycle()

    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()

    var customAccountName by remember { mutableStateOf("") }
    var customAccountType by remember { mutableStateOf("Debit Card") }
    var customAccountStarting by remember { mutableStateOf("") }

    var customCategoryName by remember { mutableStateOf("") }
    var customCategoryEmoji by remember { mutableStateOf("") }
    var customCategoryHex by remember { mutableStateOf("#8338EC") }

    var shortcutLabel by remember { mutableStateOf("") }
    var shortcutAmount by remember { mutableStateOf("") }
    var selectedShortcutCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var selectedShortcutAcc by remember { mutableStateOf<AccountEntity?>(null) }

    var currentImportCSV by remember { mutableStateOf("") }

    var isDataHubExpanded by remember { mutableStateOf(false) }
    var isProfileExpanded by remember { mutableStateOf(false) }
    var isAppConfigExpanded by remember { mutableStateOf(false) }
    var isWalletsExpanded by remember { mutableStateOf(false) }
    var isCategoriesExpanded by remember { mutableStateOf(false) }
    var isShortcutExpanded by remember { mutableStateOf(false) }

    val hideDiary by viewModel.hideDiaryEntries.collectAsStateWithLifecycle()

    // -------------------------------------------------------------------------
    // Launchers for Native File Export and Import
    // -------------------------------------------------------------------------
    val resolver = context.contentResolver
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // 1. Export Complete Backup File Launcher
    val exportCompleteLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val csvString = viewModel.exportCompleteBackupToCSV() ?: ""
                    resolver.openOutputStream(uri)?.use { outStream ->
                        outStream.write(csvString.toByteArray(Charsets.UTF_8))
                    }
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "LifeOS Complete Backup CSV Saved!", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "Failed to save backup: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // 2. Import Complete Backup File Launcher
    val importCompleteLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val csvString = resolver.openInputStream(uri)?.use { inStream ->
                        inStream.readBytes().toString(Charsets.UTF_8)
                    } ?: ""
                    val success = viewModel.importCompleteBackupFromCSV(csvString)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (success) {
                            Toast.makeText(context, "LifeOS Complete Backup Restored Successfully!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Import failed: Invalid backup CSV file.", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "Failed to import backup: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // 3. Export Finance Logs File Launcher
    val exportFinanceLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val csvString = viewModel.exportToCSV()
                    resolver.openOutputStream(uri)?.use { outStream ->
                        outStream.write(csvString.toByteArray(Charsets.UTF_8))
                    }
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "Financial Logs CSV Saved!", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "Failed to save financial logs: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // 4. Import Finance Logs File Launcher
    val importFinanceLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val csvString = resolver.openInputStream(uri)?.use { inStream ->
                        inStream.readBytes().toString(Charsets.UTF_8)
                    } ?: ""
                    val success = viewModel.importFromCSV(csvString)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (success) {
                            Toast.makeText(context, "Financial Logs CSV Imported Successfully!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Import failed: Invalid financial CSV file.", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        Toast.makeText(context, "Failed to import financial logs: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    LaunchedEffect(categories, accounts) {
        if (selectedShortcutCat == null && categories.isNotEmpty()) {
            selectedShortcutCat = categories.first()
        }
        if (selectedShortcutAcc == null && accounts.isNotEmpty()) {
            selectedShortcutAcc = accounts.first()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D))
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 24.dp)) {
                Text(
                    text = "LIFEOSMOBILE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Settings",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Section 0: Unified Data & Backup Hub
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isDataHubExpanded = !isDataHubExpanded }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Data Hub Icon",
                                tint = Color(0xFF0DCA9D),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Data & Backup Hub",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Icon(
                            imageVector = if (isDataHubExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand/Collapse Data Hub",
                            tint = Color.White
                        )
                    }

                    if (isDataHubExpanded) {
                        Text(
                            text = "Manage your data natively. Export backups directly as CSV files to save to your device storage, and restore them anytime.",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8E93)
                        )

                        // Subsection 1: Complete LifeOS Backup
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF202022)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Complete LifeOS Backup",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0DCA9D)
                                )
                                Text(
                                    "Backup all profiles, goals, milestones, diary entries, recommendations, coaching advice, financials, and configurations.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF8E8E93)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            exportCompleteLauncher.launch("life_os_complete_backup.csv")
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0DCA9D),
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Export Backup", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            importCompleteLauncher.launch(arrayOf("text/*", "application/*"))
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2E2E33),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF444449))
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Restore Backup", fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // Subsection 2: Finance Logs Only
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF202022)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Financial Log Export",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF24A0ED)
                                )
                                Text(
                                    "Export ONLY simple income and expense transaction logs. Ideal for viewing and filtering in Excel or spreadsheet tools.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF8E8E93)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            exportFinanceLauncher.launch("quanto_finance_logs.csv")
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF24A0ED),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Export Logs", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            importFinanceLauncher.launch(arrayOf("text/*", "application/*"))
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2E2E33),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF444449))
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Import Logs", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    
        // Section 1: About Me / User Profile Context (MANDATORY FOR PERSONALIZED AI)
        item {
            val profileName by viewModel.profileName.collectAsStateWithLifecycle()
            val profileAge by viewModel.profileAge.collectAsStateWithLifecycle()
            val profileOccupation by viewModel.profileOccupation.collectAsStateWithLifecycle()
            val profileEducation by viewModel.profileEducation.collectAsStateWithLifecycle()
            val profileLocation by viewModel.profileLocation.collectAsStateWithLifecycle()
            val profileIncome by viewModel.profileIncome.collectAsStateWithLifecycle()
            val profileSavings by viewModel.profileSavings.collectAsStateWithLifecycle()
            val profileSkillLevel by viewModel.profileSkillLevel.collectAsStateWithLifecycle()
            val profileChallenges by viewModel.profileChallenges.collectAsStateWithLifecycle()
            val profileAvailableTime by viewModel.profileAvailableTime.collectAsStateWithLifecycle()
            val profileInterests by viewModel.profileInterests.collectAsStateWithLifecycle()

            var editName by remember(profileName) { mutableStateOf(profileName) }
            var editAge by remember(profileAge) { mutableStateOf(profileAge) }
            var editOccupation by remember(profileOccupation) { mutableStateOf(profileOccupation) }
            var editEducation by remember(profileEducation) { mutableStateOf(profileEducation) }
            var editLocation by remember(profileLocation) { mutableStateOf(profileLocation) }
            var editIncome by remember(profileIncome) { mutableStateOf(profileIncome) }
            var editSavings by remember(profileSavings) { mutableStateOf(profileSavings) }
            var editSkillLevel by remember(profileSkillLevel) { mutableStateOf(profileSkillLevel) }
            var editChallenges by remember(profileChallenges) { mutableStateOf(profileChallenges) }
            var editAvailableTime by remember(profileAvailableTime) { mutableStateOf(profileAvailableTime) }
            var editInterests by remember(profileInterests) { mutableStateOf(profileInterests) }

            val allInterests = listOf("Technology", "Entrepreneurship", "Fitness", "Reading", "Investing", "Other Interests")

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (viewModel.isProfileComplete()) Color(0xFF0DCA9D).copy(alpha = 0.3f) else Color(0xFFFF6F59).copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isProfileExpanded = !isProfileExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "About Me • Life Context Profile",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (viewModel.isProfileComplete()) Color(0x1500FF00) else Color(0x15FF0000))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (viewModel.isProfileComplete()) "Profile Complete" else "Incomplete",
                                    color = if (viewModel.isProfileComplete()) Color(0xFF0DCA9D) else Color(0xFFFF6F59),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Icon(
                            imageVector = if (isProfileExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand/Collapse Profile",
                            tint = Color.White
                        )
                    }

                    if (isProfileExpanded) {
                        Text(
                            text = "Must be finalized to unlock context-aware predictions & strategic AI coaching recommendations.",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )

                    // Personal Info Row
                    Text("Personal Information", color = Color(0xFFA78BFA), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Name") },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF8338EC),
                            unfocusedBorderColor = Color(0xFF2C2C2E)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editAge,
                            onValueChange = { editAge = it },
                            label = { Text("Age") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editLocation,
                            onValueChange = { editLocation = it },
                            label = { Text("Location (Optional)") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editOccupation,
                            onValueChange = { editOccupation = it },
                            label = { Text("Occupation") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editEducation,
                            onValueChange = { editEducation = it },
                            label = { Text("Education Degree") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Situation Row
                    Text("Current Situation & Constraints", color = Color(0xFFA78BFA), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editIncome,
                            onValueChange = { editIncome = it },
                            label = { Text("Income ($/m)") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editSavings,
                            onValueChange = { editSavings = it },
                            label = { Text("Total Savings ($)") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editSkillLevel,
                            onValueChange = { editSkillLevel = it },
                            label = { Text("Skill Level") },
                            placeholder = { Text("e.g. Junior Dev") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editAvailableTime,
                            onValueChange = { editAvailableTime = it },
                            label = { Text("Free Time (hrs/day)") },
                            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = editChallenges,
                        onValueChange = { editChallenges = it },
                        label = { Text("Current Major Challenges") },
                        placeholder = { Text("e.g. Budget discipline, career shift") },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF8338EC),
                            unfocusedBorderColor = Color(0xFF2C2C2E)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Interests Rows
                    Text("Personal Interests", color = Color(0xFFA78BFA), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val firstRow = listOf("Technology", "Entrepreneurship", "Fitness")
                        val secondRow = listOf("Reading", "Investing", "Other Interests")
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            firstRow.forEach { interest ->
                                val selected = editInterests.contains(interest)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) Color(0xFF8338EC) else Color(0xFF2D2D30))
                                        .clickable {
                                            editInterests = if (selected) editInterests - interest else editInterests + interest
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(interest, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            secondRow.forEach { interest ->
                                val selected = editInterests.contains(interest)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) Color(0xFF8338EC) else Color(0xFF2D2D30))
                                        .clickable {
                                            editInterests = if (selected) editInterests - interest else editInterests + interest
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(interest, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            viewModel.saveUserProfile(
                                name = editName,
                                age = editAge,
                                occupation = editOccupation,
                                education = editEducation,
                                location = editLocation,
                                income = editIncome,
                                savings = editSavings,
                                skillLevel = editSkillLevel,
                                challenges = editChallenges,
                                availableTime = editAvailableTime,
                                interests = editInterests
                            )
                            Toast.makeText(context, "Life Context Profile updated successfully!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Profile Details", fontWeight = FontWeight.Bold)
                    }

                    // Adaptive Diagnostic Dashboard Section
                    HorizontalDivider(color = Color(0xFF2C2C2E), modifier = Modifier.padding(vertical = 4.dp))
                    
                    val pStrengths by viewModel.profileStrengths.collectAsStateWithLifecycle()
                    val pWeaknesses by viewModel.profileWeaknesses.collectAsStateWithLifecycle()
                    val pWorkingStyle by viewModel.profileWorkingStyle.collectAsStateWithLifecycle()

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(modifier = Modifier.size(6.dp)) { drawCircle(Color(0xFF0DCA9D)) }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Adaptive Profile Model (AI Evaluated)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0DCA9D))
                        }
                        
                        Text(
                            text = "Based on goal completion speeds, weekly feedback roadblocks, and daily activity logs, the AI adapts these layers:",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            lineHeight = 14.sp
                        )

                        Text(
                            text = "Strengths: " + if(pStrengths.isEmpty()) "Evaluating..." else pStrengths.joinToString(", "),
                            fontSize = 11.sp,
                            color = Color(0xFFE5E5EA),
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = "Weaknesses: " + if(pWeaknesses.isEmpty()) "Evaluating..." else pWeaknesses.joinToString(", "),
                            fontSize = 11.sp,
                            color = Color(0xFFFF453A),
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            text = "Preferred Style: $pWorkingStyle",
                            fontSize = 11.sp,
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedButton(
                            onClick = {
                                viewModel.evolveUserProfile()
                                Toast.makeText(context, "Scanning system habits to evolve profile...", Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA78BFA)),
                            border = BorderStroke(1.dp, Color(0xFFA78BFA)),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Manually Evolve Profile Intelligence", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } // End of if (isProfileExpanded)
            }
        }
    }

        // Section A: Core app settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isAppConfigExpanded = !isAppConfigExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Configurations",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Icon(
                            imageVector = if (isAppConfigExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand/Collapse Configurations",
                            tint = Color.White
                        )
                    }

                    if (isAppConfigExpanded) {
                        // Month Start Day selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Month Start Day", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Coordinates budget cycles", color = Color(0xFF8E8E93), fontSize = 11.sp)
                            }

                            // Compact number slider/picker
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.setMonthStartDay(monthStartDay - 1) }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Decrement start day", tint = Color.White)
                                }
                                Text(text = "$monthStartDay", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                IconButton(onClick = { viewModel.setMonthStartDay(monthStartDay + 1) }) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = "Increment start day", tint = Color.White)
                                }
                            }
                        }

                        Divider(color = Color(0xFF2C2C2E))

                        // Global Base Currency Selection
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Base Currency", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Home conversion unit", color = Color(0xFF8E8E93), fontSize = 11.sp)
                            }

                            val available = listOf("USD", "EUR", "GBP", "INR", "PKR")
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                for (cur in available) {
                                    val act = cur == baseCurr
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (act) Color(0xFF8338EC) else Color(0xFF2C2C2E))
                                            .clickable { viewModel.setBaseCurrency(cur) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(text = cur, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Divider(color = Color(0xFF2C2C2E))

                        // Hide balance switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Hide Balances globally", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Conceals amounts across screens", color = Color(0xFF8E8E93), fontSize = 11.sp)
                            }
                            Switch(
                                checked = hideBal,
                                onCheckedChange = { viewModel.toggleHideBalances() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF06D6A0),
                                    checkedTrackColor = Color(0xFF06D6A0).copy(alpha = 0.4f)
                                )
                            )
                        }

                        Divider(color = Color(0xFF2C2C2E))

                        // Hide diary entries switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Hide Diary Entries globally", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Conceals journal entries in Diary Tab", color = Color(0xFF8E8E93), fontSize = 11.sp)
                            }
                            Switch(
                                checked = hideDiary,
                                onCheckedChange = { viewModel.toggleHideDiaryEntries() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF06D6A0),
                                    checkedTrackColor = Color(0xFF06D6A0).copy(alpha = 0.4f)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Section B: Custom Account Creator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isWalletsExpanded = !isWalletsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Wallets & Accounts",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Icon(
                            imageVector = if (isWalletsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand/Collapse Wallets",
                            tint = Color.White
                        )
                    }

                    if (isWalletsExpanded) {
                        // Created accounts list
                        for (acc in accounts) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseColor(acc.colorHex))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "${acc.name} (${acc.type})", color = Color.White, fontSize = 13.sp)
                                }
                                if (accounts.size > 1) {
                                    IconButton(
                                        onClick = { viewModel.deleteAccount(acc.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete account target", tint = Color(0xFFFF6F59))
                                    }
                                }
                            }
                        }

                        Divider(color = Color(0xFF2C2C2E), modifier = Modifier.padding(vertical = 4.dp))

                        OutlinedTextField(
                            value = customAccountName,
                            onValueChange = { customAccountName = it },
                            label = { Text("Account Name") },
                            textStyle = TextStyle(color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E),
                                focusedLabelColor = Color(0xFF8338EC)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = customAccountStarting,
                            onValueChange = { customAccountStarting = it },
                            label = { Text("Starting Balance") },
                            textStyle = TextStyle(color = Color.White),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E),
                                focusedLabelColor = Color(0xFF8338EC)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(text = "Wallet Type", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        val walletTypes = listOf(
                            "Debit Card" to "Debit (debit card)",
                            "Cash" to "Cash (cash)",
                            "Credit Card" to "Credit Card (card)"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            walletTypes.forEach { (typeKey, label) ->
                                val isSelected = customAccountType == typeKey
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF8338EC) else Color(0xFF2C2C2E))
                                        .clickable { customAccountType = typeKey }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val b = customAccountStarting.toDoubleOrNull() ?: 0.0
                                if (customAccountName.trim().isNotEmpty()) {
                                    viewModel.addAccount(
                                        customAccountName,
                                        customAccountType,
                                        b,
                                        "#06D6A0"
                                    )
                                    customAccountName = ""
                                    customAccountStarting = ""
                                    Toast.makeText(context, "Wallet added successfully", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add New Wallet")
                        }
                    }
                }
            }
        }

        // Section C: Category Management and Custom Categories
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCategoriesExpanded = !isCategoriesExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category Management",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Icon(
                            imageVector = if (isCategoriesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand/Collapse Category Management",
                            tint = Color.White
                        )
                    }

                    if (isCategoriesExpanded) {
                        // Deletion/Listing of all Categories
                        Text(
                            text = "Manage Existing Categories",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8E8E93)
                        )
                        
                        if (categories.isEmpty()) {
                            Text(text = "No categories available.", color = Color(0xFF8E8E93), fontSize = 12.sp)
                        } else {
                            // Render all categories sorted with custom ones first
                            val sortedCats = categories.sortedWith(compareByDescending<CategoryEntity> { it.isCustom }.thenBy { it.name })
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                for (cat in sortedCats) {
                                    val catColor = parseColor(cat.colorHex)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(catColor.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (cat.emoji.isNotEmpty()) {
                                                    Text(
                                                        text = cat.emoji,
                                                        fontSize = 15.sp,
                                                        style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = getCategoryIcon(cat.id),
                                                        contentDescription = null,
                                                        tint = catColor,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = cat.name,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = if (cat.isCustom) "Custom Category" else "System Category",
                                                    color = Color(0xFF8E8E93),
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                        if (cat.isCustom) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.deleteCategory(cat.id)
                                                    Toast.makeText(context, "Deleted custom category: ${cat.name}", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete custom category tag",
                                                    tint = Color(0xFFFF6F59),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = androidx.compose.material.icons.Icons.Default.Lock,
                                                contentDescription = "System category, cannot delete",
                                                tint = Color(0xFF444446),
                                                modifier = Modifier
                                                    .padding(end = 4.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Divider(color = Color(0xFF2C2C2E), modifier = Modifier.padding(vertical = 4.dp))

                        // Category Creation Form Header
                        Text(
                            text = "Create Custom Category",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8E8E93)
                        )

                        // 1. Live Preview Card - immediately reflects selected items!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F0F11))
                                .border(1.dp, Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewColor = parseColor(customCategoryHex)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(previewColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (customCategoryEmoji.isNotEmpty()) {
                                        Text(
                                            text = customCategoryEmoji,
                                            fontSize = 22.sp,
                                            style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = previewColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (customCategoryName.trim().isEmpty()) "New Category Name" else customCategoryName,
                                    color = previewColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Preview Mode",
                                    color = Color(0xFF8E8E93),
                                    fontSize = 9.sp
                                )
                            }
                        }

                        // 2. Outlined Textfield for name input
                        OutlinedTextField(
                            value = customCategoryName,
                            onValueChange = { customCategoryName = it },
                            label = { Text("Category Name (e.g. Cinema)") },
                            textStyle = TextStyle(color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 3. Horizontal Emoji Selection Picker Row
                        Text(
                            text = "Select Iconic Emoji",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        val emojiPresets = listOf(
                            "🍿", "🍔", "🚗", "🛍️", "🏥", "🎮", "🏠", "📚", "✈️", "💄", "🧸", "🎁", "💰", "💡", "🐾", "⚽", "💻", "🥗", "☕", "🎟️"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            emojiPresets.forEach { emoji ->
                                val isSelected = customCategoryEmoji == emoji
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF8338EC) else Color(0xFF2C2C2E))
                                        .clickable { customCategoryEmoji = emoji }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                }
                            }
                        }

                        // Manual Backup input textfield
                        OutlinedTextField(
                            value = customCategoryEmoji,
                            onValueChange = { customCategoryEmoji = it },
                            label = { Text("Or Type Custom Emoji (e.g. 🍩)") },
                            textStyle = TextStyle(color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 4. Horizontal Color Selection Picker Row
                        Text(
                            text = "Select Color Theme",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        val colorPresets = listOf(
                            "#FF6F59", "#3A86C8", "#8338EC", "#06D6A0", "#FFB703", "#64748B", "#EC4899", "#F43F5E", "#1D4ED8", "#7C3AED"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            colorPresets.forEach { hex ->
                                val isSelected = customCategoryHex.uppercase() == hex.uppercase()
                                val presetColor = parseColor(hex)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(presetColor)
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable { customCategoryHex = hex }
                                )
                            }
                        }

                        // Save Button
                        Button(
                            onClick = {
                                if (customCategoryName.trim().isNotEmpty() && customCategoryEmoji.trim().isNotEmpty()) {
                                    viewModel.addCategory(
                                        customCategoryName,
                                        customCategoryEmoji.take(2), // preserve emojis
                                        customCategoryHex
                                    )
                                    customCategoryName = ""
                                    customCategoryEmoji = ""
                                    Toast.makeText(context, "Custom category added successfully", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Please provide both Name and Emoji Icon", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Custom Category")
                        }
                    }
                }
            }
        }

        // Section D: Shortcuts Manager creator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isShortcutExpanded = !isShortcutExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Shortcut Manager",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Icon(
                            imageVector = if (isShortcutExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand/Collapse Shortcut Manager",
                            tint = Color.White
                        )
                    }

                    if (isShortcutExpanded) {
                        // Shortcuts items
                        if (shortcuts.isEmpty()) {
                            Text(text = "No shortcuts configured. Define one below.", color = Color(0xFF8E8E93), fontSize = 12.sp)
                        } else {
                            for (sc in shortcuts) {
                                val cat = categories.find { it.id == sc.categoryId }
                                val catColorHex = cat?.colorHex ?: "#94A3B8"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (cat != null && cat.emoji.isNotEmpty()) {
                                            Text(
                                                text = cat.emoji,
                                                fontSize = 16.sp,
                                                style = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = getCategoryIcon(sc.categoryId),
                                                contentDescription = null,
                                                tint = parseColor(catColorHex),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${sc.label} - ${viewModel.getCurrencySymbol(baseCurr)}${sc.amount}",
                                            color = Color.White,
                                            fontSize = 13.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteShortcut(sc.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete shortcut button", tint = Color(0xFFFF6F59))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = shortcutLabel,
                            onValueChange = { shortcutLabel = it },
                            label = { Text("Shortcut Label (e.g. My Coffee)") },
                            textStyle = TextStyle(color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = shortcutAmount,
                            onValueChange = { shortcutAmount = it },
                            label = { Text("Amount") },
                            textStyle = TextStyle(color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val scAmt = shortcutAmount.toDoubleOrNull() ?: 0.0
                                if (shortcutLabel.trim().isNotEmpty() && scAmt > 0.0) {
                                    viewModel.addShortcut(
                                        shortcutLabel,
                                        scAmt,
                                        selectedShortcutCat?.id ?: "c_food_dining",
                                        selectedShortcutAcc?.id ?: "a_debit",
                                        "Quick Quick logger"
                                    )
                                    shortcutLabel = ""
                                    shortcutAmount = ""
                                    Toast.makeText(context, "Shortcut added successful", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Shortcut Preset")
                        }
                    }
                }
            }
        }



        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Quanto Clone • v1.4.1",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8E8E93)
                    )
                    Text(
                        text = "On-Device Storage • Zero Trackers • Zero Ads",
                        fontSize = 10.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// Helper time functions
fun isToday(millis: Long): Boolean {
    val calToday = Calendar.getInstance()
    val calTarget = Calendar.getInstance().apply { timeInMillis = millis }
    return calToday.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) &&
            calToday.get(Calendar.DAY_OF_YEAR) == calTarget.get(Calendar.DAY_OF_YEAR)
}

fun isYesterday(millis: Long): Boolean {
    val calYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val calTarget = Calendar.getInstance().apply { timeInMillis = millis }
    return calYesterday.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) &&
            calYesterday.get(Calendar.DAY_OF_YEAR) == calTarget.get(Calendar.DAY_OF_YEAR)
}

// ==========================================================================================
// LIFE MANAGEMENT HUB PLATFORM (DIARY, GOAL TRACKING, MONTH/YEAR SUMMARIES & AI COACH)
// ==========================================================================================

@Composable
fun LifeHubScreen(viewModel: QuantoViewModel) {
    var selectedSubTab by remember { mutableStateOf(0) }
    val subTabs = listOf(
        "Budgets", 
        "Daily Diary", 
        "Goals Planner", 
        "Life Reviews", 
        "AI Life Coach"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D)) // Cosmic dark deep foundation
    ) {
        // Premium horizontal scrollable category bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            subTabs.forEachIndexed { index, label ->
                val isActive = selectedSubTab == index
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (isActive) Color.White else Color(0xFF161618))
                        .border(1.dp, if (isActive) Color.White else Color(0xFF2E2E33), shape)
                        .clickable { selectedSubTab = index }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("life_hub_subtab_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isActive) Color.Black else Color(0xFF8E8E93),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFF1E1E22))
        )

        // Sub-screen rendering workspace
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            when (selectedSubTab) {
                0 -> BudgetsScreen(viewModel = viewModel) // Original budgets dashboard is 100% preserved
                1 -> DiaryTabScreen(viewModel = viewModel)
                2 -> GoalsTabScreen(viewModel = viewModel)
                3 -> ReviewsTabScreen(viewModel = viewModel)
                4 -> AiCoachTabScreen(viewModel = viewModel)
            }
        }
    }
}

// ------------------------------------------------------------------------------------------
// 1. DIARY TAB SCREEN (FEATURE 1)
// ------------------------------------------------------------------------------------------

@Composable
fun DiaryTabScreen(viewModel: QuantoViewModel) {
    val diaryList by viewModel.diaryEntries.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    var calendarViewMonth by remember { mutableStateOf(Calendar.getInstance()) }

    var showingAddDialog by remember { mutableStateOf(false) }
    var editingEntryId by remember { mutableStateOf<String?>(null) }
    var inputTitle by remember { mutableStateOf("") }
    var inputContent by remember { mutableStateOf("") }
    var attachedImages by remember { mutableStateOf<List<String>>(emptyList()) }

    var fullScreenImageUri by remember { mutableStateOf<String?>(null) }

    // Inspiration art preset samples
    val presetImages = listOf(
        "Nature Calm" to "https://images.unsplash.com/photo-1518241353330-0f7941c2d9b5?q=80&w=600",
        "Deep Focus" to "https://images.unsplash.com/photo-1451187580459-43490279c0fa?q=80&w=600",
        "Sunset Zen" to "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?q=80&w=600",
        "Finance Success" to "https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?q=80&w=600"
    )

    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        val stringUris = uris.map { it.toString() }
        attachedImages = attachedImages + stringUris
    }

    // Filter diary list for the selected calendar date
    val activeEntries = diaryList.filter { d ->
        val entryCal = Calendar.getInstance().apply { timeInMillis = d.dateMillis }
        entryCal.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                entryCal.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)
    }

    // Historical entries from previous years on the exact day/month (Reflection feature)
    val onThisDayEntries = diaryList.filter { d ->
        val entryCal = Calendar.getInstance().apply { timeInMillis = d.dateMillis }
        val isSameDayMonth = entryCal.get(Calendar.MONTH) == selectedDate.get(Calendar.MONTH) &&
                entryCal.get(Calendar.DAY_OF_MONTH) == selectedDate.get(Calendar.DAY_OF_MONTH)
        val isPastYear = entryCal.get(Calendar.YEAR) < selectedDate.get(Calendar.YEAR)
        isSameDayMonth && isPastYear
    }

    val daysInMonth = calendarViewMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthLabel = calendarViewMonth.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault()) ?: ""
    val yearLabel = calendarViewMonth.get(Calendar.YEAR)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Interactive Calendar Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF232327)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Month/Year navigation bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val prevMonth = Calendar.getInstance().apply {
                                timeInMillis = calendarViewMonth.timeInMillis
                                add(Calendar.MONTH, -1)
                            }
                            calendarViewMonth = prevMonth
                        }) {
                            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev Month", tint = Color.White)
                        }

                        Text(
                            text = "$monthLabel $yearLabel",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        IconButton(onClick = {
                            val nextMonth = Calendar.getInstance().apply {
                                timeInMillis = calendarViewMonth.timeInMillis
                                add(Calendar.MONTH, 1)
                            }
                            calendarViewMonth = nextMonth
                        }) {
                            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next Month", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Days grid strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (day in 1..daysInMonth) {
                            val dayCal = Calendar.getInstance().apply {
                                timeInMillis = calendarViewMonth.timeInMillis
                                set(Calendar.DAY_OF_MONTH, day)
                            }
                            val isSelected = selectedDate.get(Calendar.YEAR) == dayCal.get(Calendar.YEAR) &&
                                    selectedDate.get(Calendar.DAY_OF_YEAR) == dayCal.get(Calendar.DAY_OF_YEAR)

                            val hasDiary = diaryList.any { d ->
                                val entryCal = Calendar.getInstance().apply { timeInMillis = d.dateMillis }
                                entryCal.get(Calendar.YEAR) == dayCal.get(Calendar.YEAR) &&
                                        entryCal.get(Calendar.DAY_OF_YEAR) == dayCal.get(Calendar.DAY_OF_YEAR)
                            }

                            val shape = RoundedCornerShape(12.dp)
                            val dayOfWeekName = when (dayCal.get(Calendar.DAY_OF_WEEK)) {
                                Calendar.SUNDAY -> "Su"
                                Calendar.MONDAY -> "Mo"
                                Calendar.TUESDAY -> "Tu"
                                Calendar.WEDNESDAY -> "We"
                                Calendar.THURSDAY -> "Th"
                                Calendar.FRIDAY -> "Fr"
                                Calendar.SATURDAY -> "Sa"
                                else -> "Mo"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(shape)
                                    .background(if (isSelected) Color.White else Color(0xFF1C1C1E))
                                    .border(1.dp, if (isSelected) Color.White else Color(0xFF29292E), shape)
                                    .clickable { selectedDate = dayCal }
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayOfWeekName,
                                        color = if (isSelected) Color.Black else Color(0xFF8E8E93),
                                        fontSize = 11.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = day.toString(),
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hasDiary) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.Black else Color(0xFF0DCA9D))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Date label & action banner
        item {
            val dateStr = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault()).format(selectedDate.time)
            
            // Subtle, grey-colored, rotating motivational prompt
            val motivationPrompts = listOf(
                "What did you learn today that your future self will thank you for?",
                "Is your spending today aligning with your long-term wealth goals?",
                "Small daily action steps lead to monumental life opportunities.",
                "What major challenge did you overcome or document in your journal today?",
                "How can you optimize your schedule tomorrow for better wellness and peace?"
            )
            val promptIndex = selectedDate.get(Calendar.DAY_OF_MONTH) % motivationPrompts.size
            val currentPrompt = motivationPrompts[promptIndex]

            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "“$currentPrompt”",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                )

                Divider(color = Color(0xFF1E1E22), thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Reflections On:",
                            color = Color(0xFF8E8E93),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = dateStr,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeEntries.isEmpty()) {
                        Button(
                            onClick = {
                                editingEntryId = null
                                inputTitle = ""
                                inputContent = ""
                                attachedImages = emptyList()
                                showingAddDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Journal", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Entry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section B: Daily Action Coach recommendation & Feedback
        item {
            val dailyRec = viewModel.getRecommendationForSelectedDay(selectedDate)
            val feedbackLogged = viewModel.getUserFeedbackForSelectedDay(selectedDate)
            var obstacleText by remember(selectedDate) { mutableStateOf(feedbackLogged) }
            val completedKey = "completed_" + SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selectedDate.time)
            val prefs = context.getSharedPreferences("quanto_prefs", android.content.Context.MODE_PRIVATE)
            var isCompleted by remember(selectedDate) { mutableStateOf(prefs.getBoolean(completedKey, false)) }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (isCompleted) Color(0xFF0DCA9D).copy(alpha = 0.4f) else Color(0xFF8338EC).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Star, contentDescription = "Mentor Icon", tint = Color(0xFF8338EC), modifier = Modifier.size(16.dp))
                            Text("Coach Recommendation", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Checkbox(
                                checked = isCompleted,
                                onCheckedChange = { checked ->
                                    isCompleted = checked
                                    prefs.edit().putBoolean(completedKey, checked).apply()
                                    if (checked) {
                                        Toast.makeText(context, "Awesome job completing today's tailored action!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF0DCA9D))
                            )
                            Text("100% Actioned", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0D0D11), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = dailyRec,
                            color = Color(0xFFD1D5DB),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    if (!isCompleted) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "What obstacle blocked you from completing today's action plan?",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        // PILLS FOR STRUCTURED ACTION FEEDBACK
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val feedbackOptions = listOf(
                                "No time available",
                                "Too difficult",
                                "Lost interest",
                                "Higher priority task appeared",
                                "Not relevant",
                                "Other"
                            )
                            feedbackOptions.forEach { option ->
                                val isSel = obstacleText == option
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) Color(0xFF8338EC) else Color(0xFF2C2C2E))
                                        .clickable { obstacleText = option }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(option, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = obstacleText,
                            onValueChange = { obstacleText = it },
                            placeholder = { Text("Describe obstacles (burnout, fatigue, budget constraints...)", color = Color.Gray, fontSize = 11.sp) },
                            textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF8338EC),
                                unfocusedBorderColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    viewModel.saveUserFeedbackForSelectedDay(selectedDate, obstacleText)
                                    Toast.makeText(context, "Feedback logged! Next day's guidance will adapt to this roadblock.", Toast.LENGTH_LONG).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8338EC)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Log Feedback & Adapt", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Active Diary Cards for selected date
        if (activeEntries.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No diary reflections logged for this day.",
                            color = Color(0xFF636366),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap 'Add Entry' above to journal your memories.",
                            color = Color(0xFF48484A),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(activeEntries) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF232327)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (entry.title ?: "").ifEmpty { "Untitled Reflection" },
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row {
                                IconButton(onClick = {
                                    editingEntryId = entry.id
                                    inputTitle = entry.title ?: ""
                                    inputContent = entry.content ?: ""
                                    attachedImages = if ((entry.imageUris ?: "").isEmpty()) emptyList() else (entry.imageUris ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    showingAddDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "EditEntry", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    viewModel.deleteDiaryEntry(entry.id)
                                    Toast.makeText(context, "Journal entry deleted.", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "DeleteEntry", tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = entry.content ?: "",
                            color = Color(0xFFE5E5EA),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )

                        // Rendering Images
                        val ulist = if ((entry.imageUris ?: "").isEmpty()) emptyList() else (entry.imageUris ?: "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        if (ulist.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (uri in ulist) {
                                    Card(
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .size(90.dp)
                                            .clickable { fullScreenImageUri = uri }
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = "Attached Photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // On This Day Section (Reflection feature)
        if (onThisDayEntries.isNotEmpty()) {
            item {
                Text(
                    text = "On This Day (Past Years)",
                    color = Color(0xFF8E8E93),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(onThisDayEntries) { pentry ->
                val pCal = Calendar.getInstance().apply { timeInMillis = pentry.dateMillis }
                val pastYear = pCal.get(Calendar.YEAR)

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0x3B8B5CF6)), // Subtle custom purple gradient
                    border = BorderStroke(1.dp, Color(0xFF5B21B6)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "On This Day in $pastYear",
                                color = Color(0xFFA78BFA),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Reflection Star",
                                tint = Color(0xFFA78BFA),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = pentry.title ?: "",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = pentry.content ?: "",
                            color = Color(0xFFD1D5DB),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }

    // Modal Editor Dialog
    if (showingAddDialog) {
        Dialog(onDismissRequest = { showingAddDialog = false }) {
            Surface(
                color = Color(0xFF161618),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (editingEntryId == null) "Log Reflection Piece" else "Update Reflection",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = inputTitle,
                        onValueChange = { inputTitle = it },
                        label = { Text("Title") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = inputContent,
                        onValueChange = { inputContent = it },
                        label = { Text("What are your core observations today?") },
                        minLines = 4,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Image attachment control area
                    Text(
                        text = "Attach Galleries (Local/Mock Presets)",
                        color = Color(0xFF8E8E93),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { imageLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E2E33)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Add Local File", fontSize = 11.sp, color = Color.White)
                        }

                        Button(
                            onClick = {
                                val randomPreset = presetImages.random()
                                attachedImages = attachedImages + randomPreset.second
                                Toast.makeText(context, "Attached Inspiration: ${randomPreset.first}", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33204C)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Inspiration Presets", fontSize = 11.sp, color = Color(0xFFC084FC))
                        }
                    }

                    // Previews of pending images
                    if (attachedImages.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (p in attachedImages) {
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clickable { attachedImages = attachedImages - p } // Tap to remove
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        AsyncImage(
                                            model = p,
                                            contentDescription = "Pending image",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .align(Alignment.TopEnd)
                                                .background(Color.Red.copy(alpha = 0.8f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("X", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showingAddDialog = false },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                if (inputContent.isBlank()) {
                                    Toast.makeText(context, "Writing observations is required.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (editingEntryId == null) {
                                    viewModel.addDiaryEntry(inputTitle, inputContent, selectedDate.timeInMillis, attachedImages)
                                    Toast.makeText(context, "Observations logged successfully.", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.updateDiaryEntry(editingEntryId!!, inputTitle, inputContent, selectedDate.timeInMillis, attachedImages)
                                    Toast.makeText(context, "Journal entry successfully updated.", Toast.LENGTH_SHORT).show()
                                }
                                showingAddDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Full screen image view overlay (Gallery view)
    if (fullScreenImageUri != null) {
        Dialog(
            onDismissRequest = { fullScreenImageUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = fullScreenImageUri,
                        contentDescription = "Full-Screen Gallery Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )

                    // Floating close button
                    IconButton(
                        onClick = { fullScreenImageUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(24.dp)
                            .background(Color.DarkGray.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close full screen", tint = Color.White)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------
// 2. GOAL CHECKLIST & PLANNING SCREEN (FEATURE 4, 6, 7)
// ------------------------------------------------------------------------------------------

@Composable
fun GoalsTabScreen(viewModel: QuantoViewModel) {
    val goalsList by viewModel.goals.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.aiIsLoading.collectAsStateWithLifecycle()
    val priorResult by viewModel.aiPrioritizationResult.collectAsStateWithLifecycle()
    val dailyPlanState by viewModel.dailyExecutionPlan.collectAsStateWithLifecycle()
    val weeklyPlanState by viewModel.weeklyExecutionPlan.collectAsStateWithLifecycle()
    val accRecommendationsState by viewModel.accelerationRecommendations.collectAsStateWithLifecycle()
    val monthlyReviewState by viewModel.monthlyAiStrategyReview.collectAsStateWithLifecycle()
    val accountabilityAlertsState by viewModel.accountabilityAlerts.collectAsStateWithLifecycle()
    
    val context = LocalContext.current

    var selectedGoalTypeFilter by remember { mutableStateOf("All") }
    var showingAddGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<com.example.data.GoalEntity?>(null) }
    var selectedStrategicTab by remember { mutableStateOf("Priorities") }

    var goalTitle by remember { mutableStateOf("") }
    var goalDesc by remember { mutableStateOf("") }
    var goalType by remember { mutableStateOf("Monthly") }
    var goalPriority by remember { mutableStateOf("Medium") }
    var goalMilestones by remember { mutableStateOf("") }
    var goalNotes by remember { mutableStateOf("") }
    var goalParentId by remember { mutableStateOf<String?>(null) }

    var showOnboarding by remember { mutableStateOf(!viewModel.isOnboardingShown("goal_planner")) }
    if (showOnboarding) {
        OnboardingWalkthroughDialog(
            title = "Goal Planner",
            steps = listOf(
                "Create a Long-Term Goal" to "Start by defining your big vision, like becoming an expert.",
                "Break to Yearly Goals" to "Break your vision into concrete yearly milestones.",
                "Break to Monthly Goals" to "Turn yearly goals into monthly targets.",
                "AI Strategy Plan" to "Let AI suggest action plans.",
                "Track Progress" to "Stay accountable and track your progress."
            ),
            onFinish = {
                showOnboarding = false
                viewModel.setOnboardingShown("goal_planner")
            }
        )
    }
    var parentAddDropdownExpanded by remember { mutableStateOf(false) }

    val filteredList = goalsList.filter {
        selectedGoalTypeFilter == "All" || it.type == selectedGoalTypeFilter
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // PERSONAL CEO STRATEGIC INTELLIGENCE WORKSPACE
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101012)),
                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Personal CEO Intelligence HQ",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Leverage advanced heuristics to synthesize alignment, map progress, find shortcuts, and eliminate stagnation.",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )

                    // Tab selector row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val strategicTabs = listOf(
                            "Priorities" to "Priorities",
                            "Blueprint" to "Blueprint",
                            "Shortcuts" to "Shortcuts",
                            "Reviews" to "Strategy Review",
                            "Alerts" to "Accountability Alerts"
                        )
                        strategicTabs.forEach { (key, label) ->
                            val isSel = selectedStrategicTab == key
                            val badgeColor = if (key == "Alerts" && accountabilityAlertsState.any { !it.contains("on-track") }) Color(0xFFFF5252) else Color(0x308B5CF6)
                            
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1E1E22))
                                    .clickable { selectedStrategicTab = key }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (key == "Alerts" && accountabilityAlertsState.any { !it.contains("on-track") }) {
                                        Canvas(modifier = Modifier.size(6.dp)) { drawCircle(Color.Red) }
                                    }
                                    Text(
                                        text = label,
                                        color = if (isSel) Color.Black else Color.Gray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFF232327))

                    if (isAiLoading) {
                        LinearProgressIndicator(
                            color = Color(0xFF8B5CF6),
                            trackColor = Color(0x1F8B5CF6),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "AI Personal CEO synthesising objectives & constraints...",
                            color = Color(0xFFA78BFA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        when (selectedStrategicTab) {
                            "Priorities" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.prioritizeGoals() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Build, contentDescription = "Prioritize", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Recalculate Priorities & Dependencies", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (!priorResult.isNullOrBlank()) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
                                            border = BorderStroke(1.dp, Color(0xFF232327)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = priorResult ?: "",
                                                color = Color(0xFFD1D5DB),
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        Text("No prioritizations calculated yet.", color = Color.Gray, fontSize = 11.sp)
                                    }
                                }
                            }
                            "Blueprint" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.generateExecutionPlans() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF60A5FA)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.DateRange, contentDescription = "Blueprint", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Generate Daily/Weekly Action Blueprint", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (dailyPlanState.isNotEmpty()) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
                                            border = BorderStroke(1.dp, Color(0xFF232327)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = dailyPlanState,
                                                color = Color(0xFFD1D5DB),
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        Text("No daily execution blueprints designed yet.", color = Color.Gray, fontSize = 11.sp)
                                    }
                                }
                            }
                            "Shortcuts" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.optimizeAndAccelerateSuccessPaths() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0DCA9D)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Accelerate", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Identify Fastest Path to Success", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (accRecommendationsState.isNotEmpty()) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
                                            border = BorderStroke(1.dp, Color(0xFF232327)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = accRecommendationsState,
                                                color = Color(0xFFD1D5DB),
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        Text("No acceleration shortcuts isolated yet.", color = Color.Gray, fontSize = 11.sp)
                                    }
                                }
                            }
                            "Reviews" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.generateMonthlyStrategyReview() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = "Strategy", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Assemble Strategy & Monthly Performance Review", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (monthlyReviewState.isNotEmpty()) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
                                            border = BorderStroke(1.dp, Color(0xFF232327)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = monthlyReviewState,
                                                color = Color(0xFFD1D5DB),
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        Text("No strategy reviews synthesized yet.", color = Color.Gray, fontSize = 11.sp)
                                    }
                                }
                            }
                            "Alerts" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Warning, contentDescription = "Alerts", tint = Color(0xFFFFD60A), modifier = Modifier.size(16.dp))
                                        Text("Proactive Guardrails", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    
                                    accountabilityAlertsState.forEach { alert ->
                                        val isWarning = alert.contains("Warning") || alert.contains("Alert") || alert.contains("Roadblock")
                                        Card(
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isWarning) Color(0x20FF453A) else Color(0x200DCA9D)
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isWarning) Color(0xFFFF453A).copy(alpha = 0.4f) else Color(0xFF0DCA9D).copy(alpha = 0.4f)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = alert,
                                                color = if (isWarning) Color(0xFFFF9F0A) else Color(0xFF34D399),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                lineHeight = 15.sp,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Checklist Controls Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Horizontal category chip scroll
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf("All", "Monthly", "Yearly", "Long-Term")
                    filters.forEach { filterLabel ->
                        val isSel = selectedGoalTypeFilter == filterLabel
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color.White else Color(0xFF161618))
                                .clickable { selectedGoalTypeFilter = filterLabel }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = filterLabel,
                                color = if (isSel) Color.Black else Color.Gray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        goalTitle = ""
                        goalDesc = ""
                        goalMilestones = ""
                        goalNotes = ""
                        showingAddGoalDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Goal", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Goal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Interactive Checklist list
        if (filteredList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No active targets set in this category.",
                        color = Color(0xFF636366),
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(filteredList) { goal ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (goal.status == "Completed") Color(0x270DCA9D) else Color(0xFF141416)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp, 
                        if (goal.status == "Completed") Color(0xFF065F46) else Color(0xFF232327)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (goal.status == "Completed") Icons.Default.CheckCircle else Icons.Default.Star,
                                    contentDescription = "Priority Star",
                                    tint = when (goal.priority) {
                                        "High" -> Color(0xFFFF453A)
                                        "Medium" -> Color(0xFFBFDBFE)
                                        else -> Color.Gray
                                    },
                                    modifier = Modifier.size(18.dp)
                                )

                                Column {
                                    Text(
                                        text = goal.title,
                                        color = if (goal.status == "Completed") Color(0xFF34D399) else Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (goal.status == "Completed") androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = goal.type,
                                            color = when (goal.type) {
                                                "Long-Term" -> Color(0xFFFBBF24)
                                                "Yearly" -> Color(0xFFC084FC)
                                                else -> Color(0xFF60A5FA)
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "• Priority: ${goal.priority}",
                                            color = Color(0xFF8E8E93),
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }

                            Row {
                                if (goal.status == "Active" || goal.status == "Paused") {
                                    IconButton(onClick = {
                                        editingGoal = goal
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Goal", tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        val completedGoal = goal.copy(status = "Completed", progress = 100.0)
                                        viewModel.updateGoal(completedGoal)
                                        Toast.makeText(context, "Goal successfully ticked off as completed!", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Default.Check, contentDescription = "Tipped Off", tint = Color(0xFF0DCA9D), modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = {
                                    viewModel.deleteGoal(goal.id)
                                    Toast.makeText(context, "Goal deleted.", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "DeleteGoal", tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (goal.description.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = goal.description,
                                color = Color(0xFF8D8D93),
                                fontSize = 12.sp
                            )
                        }

                        if (goal.milestones.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Milestones:\n${goal.milestones}",
                                color = Color(0xFFD1D5DB),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }

                        if (goal.notes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Notes: ${goal.notes}",
                                color = Color(0xFFFFD60A).copy(alpha = 0.8f),
                                fontSize = 10.sp
                            )
                        }

                        // STRATEGIC RELATIONSHIPS (FEATURE 4)
                        val parentGoal = goalsList.find { it.id == goal.parentId }
                        val childGoals = goalsList.filter { it.parentId == goal.id }
                        
                        if (parentGoal != null || childGoals.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1B1E)),
                                border = BorderStroke(1.dp, Color(0xFF2C2C2E)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Strategic Goal Alignment Hierarchy",
                                        color = Color.LightGray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    
                                    if (parentGoal != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Parent Link", tint = Color(0xFFFBBF24), modifier = Modifier.size(12.dp))
                                            Text(
                                                text = "Parent: [${parentGoal.type}] ${parentGoal.title}",
                                                color = Color(0xFFE5E5EA),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    
                                    if (childGoals.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Related Child Objectives:",
                                                color = Color.Gray,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            childGoals.forEach { child ->
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.Star, contentDescription = "Child Link", tint = Color(0xFF60A5FA), modifier = Modifier.size(10.dp))
                                                    Text(
                                                        text = "[${child.type}] ${child.title} (${child.progress.toInt()}%)",
                                                        color = Color(0xFFBFDBFE),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Progress Slider bar
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progress: ${goal.progress.toInt()}%",
                                color = Color(0xFF8E8E93),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Slider(
                            value = goal.progress.toFloat(),
                            onValueChange = {
                                val updatedProgress = goal.copy(progress = it.toDouble())
                                viewModel.updateGoal(updatedProgress)
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF0DCA9D),
                                inactiveTrackColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // AI Sub-goal recommendations (Feature 6)
                        if (goal.type == "Long-Term" && goal.aiSuggestions != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E22)),
                                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "AI Strategy Planner (Sub-goals Recommendations)",
                                        color = Color(0xFFE5E5EA),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = goal.aiSuggestions ?: "",
                                        color = Color(0xFF8D8D93),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                // Create subgoals in DB
                                                viewModel.addGoal(
                                                    title = "Yearly Subgoal for: ${goal.title}",
                                                    description = "AI recommended strategized yearly milestone.",
                                                    type = "Yearly",
                                                    priority = "Medium",
                                                    milestones = "Imported Subgoal",
                                                    parentId = goal.id
                                                )
                                                viewModel.addGoal(
                                                    title = "Monthly Subgoal for: ${goal.title}",
                                                    description = "AI recommended actionable monthly target.",
                                                    type = "Monthly",
                                                    priority = "Medium",
                                                    milestones = "Imported Subgoal",
                                                    parentId = goal.id
                                                )
                                                // Remove suggestion banner
                                                viewModel.updateGoal(goal.copy(aiSuggestions = null))
                                                Toast.makeText(context, "Roadmap accepted! Added 1 Yearly & 1 Monthly subgoal.", Toast.LENGTH_LONG).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Accept Subgoals", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                // Ignore suggestions
                                                viewModel.updateGoal(goal.copy(aiSuggestions = null))
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Ignore", fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Goal creation Dialog editor
    if (showingAddGoalDialog) {
        Dialog(onDismissRequest = { showingAddGoalDialog = false }) {
            Surface(
                color = Color(0xFF161618),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Add Active Target", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it },
                        label = { Text("Goal Title") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = goalDesc,
                        onValueChange = { goalDesc = it },
                        label = { Text("Description & Motivation") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Goal Type chooser
                    Text("Target Timeline Type", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Monthly", "Yearly", "Long-Term").forEach { t ->
                            val isSel = goalType == t
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1E1E22))
                                    .clickable { goalType = t }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = t,
                                    color = if (isSel) Color.Black else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Priority Selector
                    Text("Impact Priority", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("High", "Medium", "Low").forEach { p ->
                            val isSel = goalPriority == p
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1E1E22))
                                    .clickable { goalPriority = p }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = p,
                                    color = if (isSel) Color.Black else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Parent Link Selector
                    val selectableAddParents = goalsList.filter { it.type == "Long-Term" || (goalType == "Monthly" && it.type == "Yearly") }
                    if (goalType != "Long-Term") {
                        Text("Parent Strategic Goal Link (Optional)", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E1E22))
                                .clickable { parentAddDropdownExpanded = !parentAddDropdownExpanded }
                                .padding(14.dp)
                        ) {
                            val chosenParent = goalsList.find { it.id == goalParentId }
                            Text(
                                text = chosenParent?.title ?: "No Strategic Parent Goal Linked",
                                color = if (chosenParent != null) Color.White else Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                        
                        if (parentAddDropdownExpanded) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E22)),
                                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    // Option: None
                                    Text(
                                        text = "[Clear Parent Goal Link]",
                                        color = Color(0xFFFF6F59),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                goalParentId = null
                                                parentAddDropdownExpanded = false
                                            }
                                            .padding(10.dp)
                                    )
                                    selectableAddParents.forEach { p ->
                                        Text(
                                            text = "[${p.type}] ${p.title}",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    goalParentId = p.id
                                                    parentAddDropdownExpanded = false
                                                }
                                                .padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    outLinedTextFieldMilestones(
                        goalMilestones = goalMilestones,
                        onValueChange = { goalMilestones = it }
                    )

                    OutlinedTextField(
                        value = goalNotes,
                        onValueChange = { goalNotes = it },
                        label = { Text("Special Tactics / Notes") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showingAddGoalDialog = false },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                if (goalTitle.isBlank()) {
                                    Toast.makeText(context, "Goal title cannot be blank.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addGoal(
                                    title = goalTitle,
                                    description = goalDesc,
                                    type = goalType,
                                    priority = goalPriority,
                                    milestones = goalMilestones,
                                    notes = goalNotes,
                                    parentId = goalParentId
                                )
                                showingAddGoalDialog = false
                                goalParentId = null
                                Toast.makeText(context, "Goal added.", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Goal edit Dialog editor
    if (editingGoal != null) {
        val target = editingGoal!!
        var editTitle by remember(target) { mutableStateOf(target.title) }
        var editDesc by remember(target) { mutableStateOf(target.description) }
        var editType by remember(target) { mutableStateOf(target.type) }
        var editPriority by remember(target) { mutableStateOf(target.priority) }
        var editStatus by remember(target) { mutableStateOf(target.status) }
        var editProgress by remember(target) { mutableStateOf(target.progress) }
        var editMilestones by remember(target) { mutableStateOf(target.milestones) }
        var editNotes by remember(target) { mutableStateOf(target.notes ?: "") }
        var editParentId by remember(target) { mutableStateOf(target.parentId) }
        var parentDropdownExpanded by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = { editingGoal = null }) {
            Surface(
                color = Color(0xFF161618),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Edit Active Target", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Goal Title") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("Description & Motivation") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Goal Type switcher
                    Text("Timeline Type", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Monthly", "Yearly", "Long-Term").forEach { t ->
                            val isSel = editType == t
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1E1E22))
                                    .clickable { editType = t }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = t,
                                    color = if (isSel) Color.Black else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Priority Selector
                    Text("Impact Priority", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("High", "Medium", "Low").forEach { p ->
                            val isSel = editPriority == p
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1E1E22))
                                    .clickable { editPriority = p }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = p,
                                    color = if (isSel) Color.Black else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Status Dropdown
                    Text("Current Status", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Active", "Paused", "Completed").forEach { s ->
                            val isSel = editStatus == s
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1E1E22))
                                    .clickable { 
                                        editStatus = s
                                        if (s == "Completed") editProgress = 100.0
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s,
                                    color = if (isSel) Color.Black else Color.Gray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Parent Link Selector
                    val selectableParents = goalsList.filter { it.id != target.id && (it.type == "Long-Term" || (editType == "Monthly" && it.type == "Yearly")) }
                    if (editType != "Long-Term") {
                        Text("Parent Strategic Goal Link (Optional)", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E1E22))
                                .clickable { parentDropdownExpanded = !parentDropdownExpanded }
                                .padding(14.dp)
                        ) {
                            val chosenParent = goalsList.find { it.id == editParentId }
                            Text(
                                text = chosenParent?.title ?: "No Strategic Parent Goal Linked",
                                color = if (chosenParent != null) Color.White else Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                        
                        if (parentDropdownExpanded) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E22)),
                                border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    // Option: None
                                    Text(
                                        text = "[Clear Parent Goal Link]",
                                        color = Color(0xFFFF6F59),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editParentId = null
                                                parentDropdownExpanded = false
                                            }
                                            .padding(10.dp)
                                    )
                                    selectableParents.forEach { p ->
                                        Text(
                                            text = "[${p.type}] ${p.title}",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    editParentId = p.id
                                                    parentDropdownExpanded = false
                                                }
                                                .padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    outLinedTextFieldMilestones(
                        goalMilestones = editMilestones,
                        onValueChange = { editMilestones = it }
                    )

                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Special Tactics / Notes") },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF1E1E22),
                            unfocusedContainerColor = Color(0xFF1E1E22)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Edit Progress Slider
                    if (editStatus != "Completed") {
                        Text("Goal Progress: ${editProgress.toInt()}%", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Slider(
                            value = editProgress.toFloat(),
                            onValueChange = { editProgress = it.toDouble() },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF0DCA9D),
                                inactiveTrackColor = Color(0xFF2C2C2E)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingGoal = null },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                if (editTitle.isBlank()) {
                                    Toast.makeText(context, "Goal title cannot be blank.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val updated = target.copy(
                                    title = editTitle,
                                    description = editDesc,
                                    priority = editPriority,
                                    status = editStatus,
                                    progress = editProgress,
                                    milestones = editMilestones,
                                    notes = editNotes,
                                    parentId = editParentId
                                )
                                viewModel.updateGoal(updated)
                                editingGoal = null
                                Toast.makeText(context, "Goal updated successfully!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun outLinedTextFieldMilestones(goalMilestones: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = goalMilestones,
        onValueChange = onValueChange,
        label = { Text("Milestones / Execution Plan (Comma Separated)") },
        colors = TextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = Color(0xFF1E1E22),
            unfocusedContainerColor = Color(0xFF1E1E22)
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

// ------------------------------------------------------------------------------------------
// 3. MONTHLY & YEARLY LIFE REVIEWS SCREEN (FEATURE 2, 3)
// ------------------------------------------------------------------------------------------

@Composable
fun ReviewsTabScreen(viewModel: QuantoViewModel) {
    var isMonthlyTabActive by remember { mutableStateOf(true) }
    val monthlyList by viewModel.monthlySummaries.collectAsStateWithLifecycle()
    
    var showOnboarding by remember { mutableStateOf(!viewModel.isOnboardingShown("life_review")) }
    if (showOnboarding) {
        OnboardingWalkthroughDialog(
            title = "Life Review",
            steps = listOf(
                "Track Monthly Progress" to "Summarize your month and set focus for next month.",
                "Review Yearly Aspirations" to "Align monthly actions with yearly milestones.",
                "AI Strategy Review" to "Let AI analyze your strategy and suggest improvements.",
                "Feedback Mechanism" to "Provide feedback and see recommendations."
            ),
            onFinish = {
                showOnboarding = false
                viewModel.setOnboardingShown("life_review")
            }
        )
    }
    val yearlyList by viewModel.yearlySummaries.collectAsStateWithLifecycle()
    val transactionsList by viewModel.transactions.collectAsStateWithLifecycle()
    val budgetsList by viewModel.budgets.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Current selection coordinates
    var activeYear by remember { mutableStateOf(12) } // index
    var activeMonthIndex by remember { mutableStateOf(5) } // index, June 2026

    val monthKeys = listOf(
        "2026-01", "2026-02", "2026-03", "2026-04", "2026-05", "2026-06",
        "2026-07", "2026-08", "2026-09", "2026-10", "2026-11", "2026-12"
    )
    val activeMonthKey = monthKeys[activeMonthIndex]
    val activeYearKey = "2026"

    val currentMonthlyMap = monthlyList.find { it.monthKey == activeMonthKey } ?: MonthlySummaryEntity(monthKey = activeMonthKey)
    val currentYearlyMap = yearlyList.find { it.yearKey == activeYearKey } ?: YearlySummaryEntity(yearKey = activeYearKey)

    // Editing variables
    var accomplishments by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.accomplishments) }
    var wins by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.wins) }
    var lessons by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.lessons) }
    var challenges by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.challenges) }
    var improvements by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.improvements) }

    var targetFinancial by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.targetFinancial) }
    var targetPersonal by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.targetPersonal) }
    var targetLearning by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.targetLearning) }
    var targetHealth by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.targetHealth) }
    var targetBusiness by remember(currentMonthlyMap) { mutableStateOf(currentMonthlyMap.targetBusiness) }

    // Yearly editing variables
    var yAchievements by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.achievements) }
    var yLessons by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.lessons) }
    var ySuccesses by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.successes) }
    var yFailures by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.failures) }
    var yMilestones by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.milestones) }

    var yBusinessActs by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.businessActivities) }
    var yBusinessExp by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.businessExpenses.toString()) }
    var yBusinessInv by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.investments.toString()) }
    var yRevenueNotes by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.revenueRelatedNotes) }
    var yProfessionalGrowth by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.professionalGrowth) }

    var yGoalsThis by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.currentYearGoals) }
    var yGoalsNext by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.nextYearGoals) }
    var yAspirations by remember(currentYearlyMap) { mutableStateOf(currentYearlyMap.longTermAspirations) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Toggle tabs
        TabRow(
            selectedTabIndex = if (isMonthlyTabActive) 0 else 1,
            containerColor = Color(0xFF141416),
            contentColor = Color.White,
            indicator = { tabPositions ->
                val pos = if (isMonthlyTabActive) tabPositions[0] else tabPositions[1]
                Box(
                    modifier = Modifier
                        .tabIndicatorOffset(pos)
                        .height(3.dp)
                        .background(Color.White)
                )
            }
        ) {
            Tab(
                selected = isMonthlyTabActive,
                onClick = { isMonthlyTabActive = true },
                text = { Text("Monthly Reflections", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            )
            Tab(
                selected = !isMonthlyTabActive,
                onClick = { isMonthlyTabActive = false },
                text = { Text("Yearly Strategic Review", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isMonthlyTabActive) {
                // MONTHLY SYSTEM
                item {
                    // Month Selector
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Active Month Grid:", color = Color(0xFF8E8E93), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { if (activeMonthIndex > 0) activeMonthIndex-- },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232327))
                                ) {
                                    Text("<", color = Color.White)
                                }
                                Text(activeMonthKey, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                                Button(
                                    onClick = { if (activeMonthIndex < monthKeys.size - 1) activeMonthIndex++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232327))
                                ) {
                                    Text(">", color = Color.White)
                                }
                            }
                        }
                    }
                }

                // LIVE COMPUTED spending overview statistics (No Mock data!)
                item {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, 2026)
                        set(Calendar.MONTH, activeMonthIndex)
                    }
                    val monthStart = cal.apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }.timeInMillis
                    val monthEnd = cal.apply { set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH)); set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59) }.timeInMillis

                    val monthTransactions = transactionsList.filter { it.date in monthStart..monthEnd }
                    val totalSpending = monthTransactions.filter { it.type == "Expense" }.sumOf { it.amount }
                    val totalIncome = monthTransactions.filter { it.type == "Income" }.sumOf { it.amount }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF101012)),
                        border = BorderStroke(1.dp, Color(0xFF232327)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Aggregate Review Insights ($activeMonthKey)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Actual Month Outgoings", color = Color.Gray, fontSize = 11.sp)
                                    Text("$${String.format("%.2f", totalSpending)}", color = Color(0xFFFF453A), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Actual Month Income", color = Color.Gray, fontSize = 11.sp)
                                    Text("$${String.format("%.2f", totalIncome)}", color = Color(0xFF0DCA9D), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Show comparison metrics against active budget plans
                            val activeBudgetsStr = if (budgetsList.isEmpty()) "No budget limit configured." else {
                                val exceeded = budgetsList.filter { b ->
                                    val budgetSpent = monthTransactions.filter { it.categoryId == b.id }.sumOf { it.amount }
                                    budgetSpent > b.limitAmount
                                }
                                if (exceeded.isEmpty()) "✓ All category budgets maintained securely!" else "⚠ Exceeded target limits on: ${exceeded.joinToString { it.name }}"
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Divider(color = Color(0xFF1E1E22))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Category Budgets Compliance:",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeBudgetsStr,
                                color = if (activeBudgetsStr.startsWith("✓")) Color(0xFF0DCA9D) else Color(0xFFFF9F0A),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Month Targets editor
                item {
                    Text("Customize Targets Across Multiple Areas ($activeMonthKey)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = targetFinancial,
                            onValueChange = { targetFinancial = it },
                            label = { Text("Financial targets (e.g. Save $500)") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = targetPersonal,
                            onValueChange = { targetPersonal = it },
                            label = { Text("Personal growth targets") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = targetLearning,
                            onValueChange = { targetLearning = it },
                            label = { Text("Learning & Professional milestones") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = targetHealth,
                            onValueChange = { targetHealth = it },
                            label = { Text("Health & Mindfulness targets") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = targetBusiness,
                            onValueChange = { targetBusiness = it },
                            label = { Text("Business / Work targets") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Month Reflections editor
                item {
                    Text("Reflective Evaluation ($activeMonthKey)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = accomplishments,
                            onValueChange = { accomplishments = it },
                            label = { Text("Core accomplishments") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = wins,
                            onValueChange = { wins = it },
                            label = { Text("What were your biggest wins?") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lessons,
                            onValueChange = { lessons = it },
                            label = { Text("Lessons learned") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = challenges,
                            onValueChange = { challenges = it },
                            label = { Text("Unforeseen challenges faced") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = improvements,
                            onValueChange = { improvements = it },
                            label = { Text("Plans for improvement next month") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Action row
                item {
                    Button(
                        onClick = {
                            val savedSummary = MonthlySummaryEntity(
                                monthKey = activeMonthKey,
                                accomplishments = accomplishments,
                                wins = wins,
                                lessons = lessons,
                                challenges = challenges,
                                improvements = improvements,
                                targetFinancial = targetFinancial,
                                targetPersonal = targetPersonal,
                                targetLearning = targetLearning,
                                targetHealth = targetHealth,
                                targetBusiness = targetBusiness
                            )
                            viewModel.saveMonthlySummary(savedSummary)
                            Toast.makeText(context, "Monthly reflection saved.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Reflections & Targets", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // YEARLY SYSTEM (FEATURE 3)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Annual Evaluator: $activeYearKey Overview", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Formulates extensive reflection boards across business acts, goals planning, and spending trend analysis.", color = Color.Gray, fontSize = 11.sp, lineHeight = 15.sp)
                        }
                    }
                }

                // Live spent computing for active year (No Mock data!)
                item {
                    val cal = Calendar.getInstance().apply { set(Calendar.YEAR, 2026) }
                    val yearStart = cal.apply { set(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }.timeInMillis
                    val yearEnd = cal.apply { set(Calendar.DAY_OF_YEAR, cal.getActualMaximum(Calendar.DAY_OF_YEAR)); set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59) }.timeInMillis

                    val yearTransactions = transactionsList.filter { it.date in yearStart..yearEnd }
                    val annualSpending = yearTransactions.filter { it.type == "Expense" }.sumOf { it.amount }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF101012)),
                        border = BorderStroke(1.dp, Color(0xFF232327)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Financial Review ($activeYearKey Live Spent)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$${String.format("%.2f", annualSpending)}", color = Color(0xFFFF453A), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Compute category-wise performance below or check spending trend against goals.", color = Color.Gray, fontSize = 10.sp)
                        }
                    }
                }

                // Section 1: Reflection
                item {
                    Text("Reflections & Evaluations", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = yAchievements,
                            onValueChange = { yAchievements = it },
                            label = { Text("Core accomplishments & milestones") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = yLessons,
                            onValueChange = { yLessons = it },
                            label = { Text("Significant lessons learned") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ySuccesses,
                            onValueChange = { ySuccesses = it },
                            label = { Text("Significant successes achieved") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = yFailures,
                            onValueChange = { yFailures = it },
                            label = { Text("Disappointments & failures") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Section 2: Business Review
                item {
                    Text("Business Activities & Revenue Review", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = yBusinessActs,
                            onValueChange = { yBusinessActs = it },
                            label = { Text("Summarize business activities") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = yBusinessExp,
                            onValueChange = { yBusinessExp = it },
                            label = { Text("Business Expenses ($)") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = yBusinessInv,
                            onValueChange = { yBusinessInv = it },
                            label = { Text("Investments made ($)") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = yRevenueNotes,
                            onValueChange = { yRevenueNotes = it },
                            label = { Text("Revenue / Capital notes") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Section 3: Annual Planning
                item {
                    Text("Annual Strategic Planning", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = yGoalsThis,
                            onValueChange = { yGoalsThis = it },
                            label = { Text("Review current year goals") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = yGoalsNext,
                            onValueChange = { yGoalsNext = it },
                            label = { Text("Set next year goals") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = yAspirations,
                            onValueChange = { yAspirations = it },
                            label = { Text("Long-Term aspirations") },
                            colors = TextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedContainerColor = Color(0xFF141416), unfocusedContainerColor = Color(0xFF141416)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            val savedY = YearlySummaryEntity(
                                yearKey = activeYearKey,
                                achievements = yAchievements,
                                lessons = yLessons,
                                successes = ySuccesses,
                                failures = yFailures,
                                businessActivities = yBusinessActs,
                                businessExpenses = yBusinessExp.toDoubleOrNull() ?: 0.0,
                                investments = yBusinessInv.toDoubleOrNull() ?: 0.0,
                                revenueRelatedNotes = yRevenueNotes,
                                currentYearGoals = yGoalsThis,
                                nextYearGoals = yGoalsNext,
                                longTermAspirations = yAspirations
                            )
                            viewModel.saveYearlySummary(savedY)
                            Toast.makeText(context, "Yearly Review saved.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Annual Review Portfolio", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------
// 4. AI LIFE COACH & SETTINGS SCREEN (FEATURE 5, 8, 9)
// ------------------------------------------------------------------------------------------

@Composable
fun AiCoachTabScreen(viewModel: QuantoViewModel) {
    val configuredKey by viewModel.groqApiKey.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.aiIsLoading.collectAsStateWithLifecycle()
    val coachGuidance by viewModel.aiLifeCoachGuidance.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var inputKey by remember { mutableStateOf(configuredKey) }
    var showExplanationCard by remember { mutableStateOf(true) }

    var showOnboarding by remember { mutableStateOf(!viewModel.isOnboardingShown("life_coach")) }
    if (showOnboarding) {
        OnboardingWalkthroughDialog(
            title = "Personal Life Coach",
            steps = listOf(
                "Configure API Key" to "Set up your Groq API key to enable AI coaching.",
                "Ask for Advice" to "Get personalized life advice based on your data.",
                "Review Suggestions" to "Contextual advice based on your goals and reviews."
            ),
            onFinish = {
                showOnboarding = false
                viewModel.setOnboardingShown("life_coach")
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // SECURE SETTINGS AREA FOR KEY CONFIGURATION (FEATURE 5)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                border = BorderStroke(1.dp, Color(0xFF232327)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Groq AI Configuration Portal",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "AI functionalities remain completely optional. Enter your secure Groq API key here to link the real-time goal estrategizers & coach models. Stored purely offline/on-device.",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (configuredKey.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x130DCA9D), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFF0DCA9D), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Groq Port Connected", color = Color(0xFF0DCA9D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Key: *********" + configuredKey.takeLast(4), color = Color.White, fontSize = 11.sp)
                            }
                            IconButton(onClick = {
                                viewModel.removeGroqApiKey()
                                inputKey = ""
                                Toast.makeText(context, "API Key disconnected.", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Unlink Key", tint = Color(0xFFFF453A))
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = inputKey,
                            onValueChange = { inputKey = it },
                            label = { Text("Groq API Key (gsk_...)") },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF1E1E22),
                                unfocusedContainerColor = Color(0xFF1E1E22)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                if (inputKey.isBlank()) {
                                    Toast.makeText(context, "Please enter a key first.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.validateGroqKey(inputKey) { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isAiLoading) {
                                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp))
                            } else {
                                Text("Verify Key & Secure Port", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // COMENTORING WORKSPACE (FEATURE 8, 9)
        if (configuredKey.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101012)),
                    border = BorderStroke(1.dp, Color(0xFF2E2E33)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Face,
                                contentDescription = "Mentor Illustration",
                                tint = Color(0xFFA78BFA),
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text("Consult with AI Mentor Coach", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Correlates expenses, budgets, targets, mental fatigue and streaks.", color = Color.Gray, fontSize = 10.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (isAiLoading) {
                            LinearProgressIndicator(color = Color(0xFF8B5CF6), modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Formulating holistic recommendations and scanning fatigue metrics...", color = Color(0xFFA78BFA), fontSize = 11.sp)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { viewModel.generateLifeCoachGuidance() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Invoke Mentor Consult", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                if (coachGuidance != null) {
                                    OutlinedButton(
                                        onClick = { viewModel.clearLifeCoachGuidance() },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Clear", fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // Mentorship advice presentation block
                        if (coachGuidance != null && !isAiLoading) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF161618)),
                                border = BorderStroke(1.dp, Color(0xFF232327)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Mentor Guidance Report:",
                                        color = Color(0xFF0DCA9D),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = coachGuidance ?: "",
                                        color = Color(0xFFE5E5EA),
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Life Coach Mentor is offline.",
                            color = Color(0xFF636366),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Configure your Groq Key above to activate the AI Coach.",
                            color = Color(0xFF48484A),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// EDIT TRANSACTION DIALOG
// ==========================================
@Composable
fun EditTransactionDialog(
    transaction: TransactionEntity,
    viewModel: QuantoViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cats by viewModel.categories.collectAsStateWithLifecycle()
    val accs by viewModel.accounts.collectAsStateWithLifecycle()

    var activeType by remember { mutableStateOf(transaction.type) } // "EXPENSE" or "INCOME"
    var isTransfer by remember { mutableStateOf(transaction.isTransfer) }

    var amountEntered by remember { mutableStateOf(transaction.amount.toString()) }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(cats.find { it.id == transaction.categoryId }) }
    var selectedAccount by remember { mutableStateOf<AccountEntity?>(accs.find { it.id == transaction.accountId }) }

    var chosenDateMillis by remember { mutableStateOf(transaction.date) }
    var memoText by remember { mutableStateOf(transaction.note) }
    var isRecurring by remember { mutableStateOf(transaction.isRecurring) }
    var recurrenceFreq by remember { mutableStateOf(transaction.recurringFrequency ?: "Monthly") }

    // Dropdown/sheet visibility states
    var showCategorySelector by remember { mutableStateOf(false) }
    var showAccountSelector by remember { mutableStateOf(false) }

    // Handlers for defaults if not populated
    LaunchedEffect(cats, accs) {
        if (selectedCategory == null && cats.isNotEmpty()) {
            selectedCategory = cats.find { it.id == transaction.categoryId } ?: cats.first()
        }
        if (selectedAccount == null && accs.isNotEmpty()) {
            selectedAccount = accs.find { it.id == transaction.accountId } ?: accs.first()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF141416),
            border = BorderStroke(1.dp, Color(0xFF2E2E33))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Transaction Record",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }

                // Type Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E1E22))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("EXPENSE", "INCOME").forEach { type ->
                        val active = activeType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) (if (type == "INCOME") Color(0xFF06D6A0) else Color(0xFFFF6F59)) else Color.Transparent)
                                .clickable {
                                    activeType = type
                                    if (type == "INCOME") isTransfer = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type,
                                color = if (active) Color.Black else Color.Gray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Amount Text Field Input
                OutlinedTextField(
                    value = amountEntered,
                    onValueChange = { amountEntered = it },
                    label = { Text("Amount ($)") },
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF06D6A0),
                        unfocusedBorderColor = Color(0xFF2C2C32),
                        focusedLabelColor = Color(0xFF06D6A0),
                        focusedContainerColor = Color(0xFF1C1C1E),
                        unfocusedContainerColor = Color(0xFF1C1C1E)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Date Picker trigger
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                Button(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = chosenDateMillis }
                        val datePicker = DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                val selectedCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, year)
                                    set(Calendar.MONTH, month)
                                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                }
                                chosenDateMillis = selectedCal.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        )
                        datePicker.show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E22)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Log Date & Timeline", color = Color.Gray, fontSize = 13.sp)
                        Text(sdf.format(Date(chosenDateMillis)), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Note/Memo Outlined Text Field
                OutlinedTextField(
                    value = memoText,
                    onValueChange = { memoText = it },
                    label = { Text("Note / Memo / Title / Remarks") },
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF06D6A0),
                        unfocusedBorderColor = Color(0xFF2C2C32),
                        focusedLabelColor = Color(0xFF06D6A0),
                        focusedContainerColor = Color(0xFF1C1C1E),
                        unfocusedContainerColor = Color(0xFF1C1C1E)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selector card
                if (!isTransfer) {
                    Button(
                        onClick = { showCategorySelector = !showCategorySelector },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E22)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Category Logs", color = Color.Gray, fontSize = 13.sp)
                            Text(selectedCategory?.name ?: "Select", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (showCategorySelector) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            cats.forEach { cat ->
                                val active = selectedCategory?.id == cat.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) Color(0xFF2C2C2E) else Color(0xFF1C1C1E))
                                        .border(1.dp, if (active) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable {
                                            selectedCategory = cat
                                            showCategorySelector = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(cat.name, color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Account selector card
                Button(
                    onClick = { showAccountSelector = !showAccountSelector },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E22)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Account Source", color = Color.Gray, fontSize = 13.sp)
                        Text(selectedAccount?.name ?: "Select", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (showAccountSelector) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accs.forEach { acc ->
                            val active = selectedAccount?.id == acc.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) Color(0xFF2C2C2E) else Color(0xFF1C1C1E))
                                    .border(1.dp, if (active) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedAccount = acc
                                        showAccountSelector = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(acc.name, color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Recurrence option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isRecurring) Color(0xFF8338EC).copy(alpha = 0.2f) else Color(0xFF1C1C1E))
                        .border(1.dp, if (isRecurring) Color(0xFF8338EC) else Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                        .clickable { isRecurring = !isRecurring }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRecurring) "🔁 Every Month (Active)" else "🔁 Once Off",
                        color = if (isRecurring) Color(0xFFD0BCFF) else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // CTA Action Buttons (Save/Delete)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.deleteTransaction(transaction.id)
                            Toast.makeText(context, "Transaction successfully deleted.", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF453A)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete Record", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val amt = amountEntered.toDoubleOrNull() ?: -1.0
                            if (amt < 0.0) {
                                Toast.makeText(context, "Error: Amount cannot be negative.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (memoText.isBlank() && !isTransfer) {
                                Toast.makeText(context, "Error: Notes/Memo details required.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val updatedTx = transaction.copy(
                                amount = amt,
                                type = activeType,
                                categoryId = selectedCategory?.id ?: "c_miscellaneous",
                                accountId = selectedAccount?.id ?: "a_debit",
                                date = chosenDateMillis,
                                note = memoText,
                                isRecurring = isRecurring,
                                recurringFrequency = if (isRecurring) recurrenceFreq else null
                            )

                            viewModel.updateTransaction(updatedTx)
                            Toast.makeText(context, "Changes successfully saved.", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF06D6A0)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text("Save Changes", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingWalkthroughDialog(
    title: String,
    steps: List<Pair<String, String>>, // Title, Description
    onFinish: () -> Unit
) {
    var stepIndex by remember { mutableStateOf(0) }
    val currentStep = steps[stepIndex]

    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = Color(0xFF161618),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF2E2E33)),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                
                Text(
                    text = "Step ${stepIndex + 1} of ${steps.size}",
                    color = Color(0xFF8E8E93),
                    fontSize = 12.sp
                )
                
                Text(currentStep.first, color = Color(0xFF0DCA9D), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(currentStep.second, color = Color.White, fontSize = 14.sp)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex-- },
                            modifier = Modifier.weight(1f)
                        ) { Text("Back") }
                    }
                    
                    Button(
                        onClick = {
                            if (stepIndex < steps.size - 1) {
                                stepIndex++
                            } else {
                                onFinish()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (stepIndex < steps.size - 1) "Next" else "Finish")
                    }
                }
            }
        }
    }
}

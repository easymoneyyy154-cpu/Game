package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import java.util.*

// Clicker simple point coordinates holder
data class ClickAnimationInfo(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseSimulatorApp(viewModel: CaseSimulatorViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // UI variables
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val userStats by viewModel.userStats.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val selectedCase by viewModel.selectedCase.collectAsStateWithLifecycle()
    val spinState by viewModel.spinState.collectAsStateWithLifecycle()
    val toastMessage = viewModel.toastMessage

    val snackbarHostState = remember { SnackbarHostState() }

    // Toast listener
    LaunchedEffect(key1 = true) {
        toastMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFF1C1B1F), // Obsidian Dark Canvas
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1C1B1F),
                    titleContentColor = Color.White
                ),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Gamer Avatar & Header Title Vibe
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFF49454F), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "📦",
                                    fontSize = 17.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Case Master",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 16.sp
                                )
                                Text(
                                    text = "Level ${10 + (userStats.casesOpened / 15)} • Pro Opener",
                                    color = Color(0xFFCAC4D0),
                                    fontSize = 10.sp,
                                    lineHeight = 11.sp
                                )
                            }
                        }

                        // Wallet Balance pill (Mockup inline style)
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF2B2930),
                            border = BorderStroke(1.dp, Color(0xFF49454F)),
                            modifier = Modifier.testTag("balance_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$${String.format(Locale.US, "%.2f", userStats.balance)}",
                                    color = Color(0xFFD0BCFF),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(Color(0xFFD0BCFF), CircleShape)
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Reset State dialog
                    var showResetDialog by remember { mutableStateOf(false) }
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Progress",
                            tint = Color(0xFFCAC4D0)
                        )
                    }

                    if (showResetDialog) {
                        AlertDialog(
                            containerColor = Color(0xFF2B2930),
                            titleContentColor = Color.White,
                            textContentColor = Color(0xFFCAC4D0),
                            onDismissRequest = { showResetDialog = false },
                            title = { Text("Сбросить прогресс?") },
                            text = { Text("Вы действительно хотите обнулить баланс и очистить инвентарь? Это действие необратимо.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.resetApp()
                                        showResetDialog = false
                                    }
                                ) {
                                    Text("Сбросить", color = Color(0xFFEFB8C8))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showResetDialog = false }) {
                                    Text("Отмена", color = Color.White)
                                }
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF2B2930),
                contentColor = Color(0xFFCAC4D0),
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                val tabs = listOf(
                    Triple("cases", "Кейсы", Icons.Default.Layers),
                    Triple("inventory", "Инвентарь", Icons.Default.Inventory),
                    Triple("upgrader", "Апгрейд", Icons.Default.TrendingUp),
                    Triple("contracts", "Контракты", Icons.Default.Description),
                    Triple("clicker", "Кликер", Icons.Default.TouchApp)
                )

                tabs.forEach { (tabId, tabName, icon) ->
                    val isSelected = currentTab == tabId
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { viewModel.setTab(tabId) },
                        label = {
                            Text(
                                text = tabName,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = tabName,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF1D192B),
                            selectedTextColor = Color(0xFFD0BCFF),
                            indicatorColor = Color(0xFFE8DEF8),
                            unselectedTextColor = Color(0xFFCAC4D0).copy(alpha = 0.6f),
                            unselectedIconColor = Color(0xFFCAC4D0).copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF1C1B1F))
        ) {
            // Header Stats Quick Info Ribbon
            StatsRibbon(userStats = userStats, onDailyClaim = { viewModel.claimDailyReward() })

            // Main Screens routing
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(110))
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { targetTab ->
                when {
                    selectedCase != null -> {
                        // Singular Case Details / Spinner view state
                        CaseOpeningScreen(
                            caseDef = selectedCase!!,
                            viewModel = viewModel,
                            spinState = spinState,
                            onBack = { viewModel.selectCase(null) }
                        )
                    }
                    targetTab == "cases" -> {
                        CasesListScreen(
                            cases = CaseDefinitions.list,
                            onCaseSelect = { viewModel.selectCase(it) }
                        )
                    }
                    targetTab == "inventory" -> {
                        InventoryScreen(
                            inventory = inventory,
                            onSell = { viewModel.sellItem(it) },
                            onSellAll = { viewModel.sellAllInventory() }
                        )
                    }
                    targetTab == "upgrader" -> {
                        UpgraderScreen(
                            viewModel = viewModel,
                            inventory = inventory
                        )
                    }
                    targetTab == "contracts" -> {
                        ContractsScreen(
                            viewModel = viewModel,
                            inventory = inventory
                        )
                    }
                    targetTab == "clicker" -> {
                        ClickerScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

// Quick user info ribbon (Stats & Daily bonus)
@Composable
fun StatsRibbon(userStats: UserStats, onDailyClaim: () -> Unit) {
    Surface(
        color = Color(0xFF2B2930),
        modifier = Modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, Color(0xFF49454F)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Stats summary mini text
            Column {
                Text(
                    text = "Открыто кейсов: ${userStats.casesOpened}",
                    color = Color(0xFFE6E1E5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Контрактов: ${userStats.contractsCompleted} | Апгрейдов: ${userStats.upgradesSucceeded}/${userStats.upgradesAttempted}",
                    color = Color(0xFFCAC4D0),
                    fontSize = 10.sp
                )
            }

            // Daily bonus trigger button in Neon Lavender
            Button(
                onClick = onDailyClaim,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD0BCFF),
                    contentColor = Color(0xFF381E72)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CardGiftcard,
                    contentDescription = "Daily Reward Bonus",
                    modifier = Modifier.size(14.dp),
                    tint = Color(0xFF381E72)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Бонус +$100", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// CASES SELECTION SCREEN
@Composable
fun CasesListScreen(cases: List<CaseDefinition>, onCaseSelect: (CaseDefinition) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Text(
            text = "Геймерские Кейсы",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(cases) { caseDef ->
                CaseListItemCard(caseDef = caseDef, onClick = { onCaseSelect(caseDef) })
            }
        }
    }
}

// SINGLE CASE CARD
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseListItemCard(caseDef: CaseDefinition, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2930)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF49454F)),
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .testTag("case_card_${caseDef.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Neon top ambient gradient matching our theme
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gradient = Brush.linearGradient(
                    colors = listOf(Color(0xFF381E72).copy(alpha = 0.45f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height * 0.75f)
                )
                drawRect(brush = gradient)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Details
                Column {
                    Text(
                        text = caseDef.nameRu,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = caseDef.descriptionRu,
                        color = Color(0xFFCAC4D0),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Footer Box Icon drawing + Price Tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Custom Simulated LootBox Box draw icon
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color(0xFF49454F).copy(alpha = 0.4f), CircleShape)
                            .border(1.dp, Color(0xFF49454F), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AllInbox,
                            contentDescription = "Case Box icon",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Price Pill in Vivid Neon Lavender and Violet
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFD0BCFF),
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Text(
                            text = "$${String.format(Locale.US, "%.2f", caseDef.price)}",
                            color = Color(0xFF381E72),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

// CASE OPENING VIEW (SPINNER & DECELERATING ROULETTE)
@Composable
fun CaseOpeningScreen(
    caseDef: CaseDefinition,
    viewModel: CaseSimulatorViewModel,
    spinState: SpinState,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Listening for spin triggers to run the custom deceleration animateScroll
    LaunchedEffect(spinState) {
        if (spinState is SpinState.Spinning) {
            // Scroll back to card 0 instantly before spin start
            listState.scrollToItem(0, 0)
            delay(150)
            
            // Decelerating animation easing: standard smooth scroll to item
            listState.animateScrollToItem(
                index = spinState.winnerIndex,
                scrollOffset = -220 // Negative offset offsets the winner card to the center under the triangular ticker!
            )
            
            // Wait for roll completion, trigger reveal dialog
            delay(4400)
            viewModel.finishSpinAndReveal(spinState.winningItem, caseDef)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Back Button & Name
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.background(Color(0xFF2B2930), RoundedCornerShape(8.dp))
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Назад", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = caseDef.nameRu, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(text = "Стоимость: $${caseDef.price}", color = Color(0xFFD0BCFF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // SPINNER AREA COVER
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(vertical = 12.dp)
                .border(BorderStroke(1.5.dp, Color(0xFF2E2E42)), RoundedCornerShape(14.dp)),
            color = Color(0xFF131320),
            shape = RoundedCornerShape(14.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (spinState) {
                    is SpinState.Idle, is SpinState.Reveal -> {
                        // Static standby prompt
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.AllInbox,
                                contentDescription = "Case ready",
                                tint = caseDef.color.copy(alpha = 0.5f),
                                modifier = Modifier.size(50.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "Кейс готов к открытию",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                "Запусти рулетку, нажав кнопку «Открыть» ниже!",
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    is SpinState.Spinning -> {
                        // ROLLING ROULETTE STRIP VIEW
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            // Spinning list items
                            LazyRow(
                                state = listState,
                                userScrollEnabled = false,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 10.dp),
                                contentPadding = PaddingValues(horizontal = 140.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(spinState.strip) { idx, item ->
                                    val rarityColor = item.getRarityEnum().color
                                    Box(
                                        modifier = Modifier
                                            .width(115.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1C1C2C))
                                            .border(2.dp, rarityColor, RoundedCornerShape(8.dp))
                                            .padding(4.dp)
                                    ) {
                                        // Weapon drawing icon
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            // Rarity Indicator bar
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .background(rarityColor)
                                            )

                                            // Text category & custom silhouette icon based on weapon type
                                            WeaponGlowSilhouette(
                                                weaponType = item.weaponType,
                                                tint = rarityColor,
                                                modifier = Modifier.size(45.dp)
                                            )

                                            // Name translation
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = item.nameRu,
                                                    color = Color.LightGray,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.skinRu,
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Needle Line (The target pointer centered precisely vertically)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(4.dp)
                                    .background(Color(0xFFD0BCFF))
                                    .align(Alignment.Center)
                            )

                            // Top Pointer Arrow
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Ticker",
                                tint = Color(0xFFD0BCFF),
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.TopCenter)
                            )
                            // Bottom Pointer Arrow
                            Icon(
                                imageVector = Icons.Default.ArrowDropUp,
                                contentDescription = "Ticker",
                                tint = Color(0xFFD0BCFF),
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        // Trigger Button in Radiant Neon Lavender and Deep Violet text
        Button(
            onClick = { viewModel.startCaseOpening(caseDef) },
            enabled = spinState is SpinState.Idle,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFD0BCFF),
                disabledContainerColor = Color.Gray.copy(alpha = 0.2f)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(48.dp)
                .testTag("open_case_button_trigger")
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Open Case",
                tint = Color(0xFF381E72)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                "ОТКРЫТЬ КЕЙС ЗА $${String.format(Locale.US, "%.2f", caseDef.price)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF381E72)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // REVEAL DIALOG (OVERLAY)
        if (spinState is SpinState.Reveal) {
            val wonItem = spinState.item
            val rarityEnum = wonItem.getRarityEnum()
            
            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { viewModel.closeReveal() },
                confirmButton = {
                    Button(
                        onClick = { viewModel.closeReveal() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)) // Green Keep
                    ) {
                        Text("Оставить", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    Button(
                        onClick = {
                            viewModel.sellItem(wonItem)
                            viewModel.closeReveal()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)) // Red Sell
                    ) {
                        Text("Продать за $${wonItem.price}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "ПОЗДРАВЛЯЕМ!",
                            color = Color(0xFFFF9E00),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Drawing weapon banner
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(rarityEnum.color.copy(alpha = 0.08f))
                                .border(2.dp, rarityEnum.color, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            WeaponGlowSilhouette(
                                weaponType = wonItem.weaponType,
                                tint = rarityEnum.color,
                                modifier = Modifier.size(80.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (wonItem.isStatTrak) {
                            Surface(
                                color = Color(0xFFCF4C14),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Text(
                                    "StatTrak™",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "${wonItem.nameRu} | ${wonItem.skinRu}",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Качество: ${rarityEnum.displayNameRu}",
                            color = rarityEnum.color,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = "Взнос: ${wonItem.getWearNameRu()} (${String.format(Locale.US, "%.4f", wonItem.wearFloat)})",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        
                        Divider(
                            color = Color(0xFF2E2E42),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        Text(
                            text = "Стоимость на рынке:",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "$${wonItem.price}",
                            color = Color(0xFF2E7D32),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            )
        }

        // List of containing weapons inside this case
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Возможные Дропы",
                    color = Color(0xFFCAC4D0),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ПОКАЗАТЬ ВСЕ",
                    color = Color(0xFFD0BCFF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Horizontal drops row inspired by physical gaming UI mockup
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(caseDef.skins.sortedByDescending { it.rarity.ordinal }) { skin ->
                    Surface(
                        color = Color(0xFF2B2930),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(100.dp)
                            .height(115.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))
                            // Glowing weapon icon
                            WeaponGlowSilhouette(
                                weaponType = skin.weaponType,
                                tint = skin.rarity.color,
                                modifier = Modifier.size(38.dp)
                            )
                            
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = skin.nameRu,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = skin.skinRu,
                                    color = Color(0xFFCAC4D0),
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            
                            // Bottom thick color block representing rarity
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(skin.rarity.color)
                            )
                        }
                    }
                }
            }
        }
    }
}

// SIMULATE WEAPON SILHOUETTE VECTOR DRAWING COUPLING
@Composable
fun WeaponGlowSilhouette(weaponType: String, tint: Color, modifier: Modifier) {
    val vector = when (weaponType.lowercase()) {
        "knife" -> Icons.Default.Hardware
        "gloves" -> Icons.Default.PanTool
        "sniper" -> Icons.Default.TrackChanges
        "pistol" -> Icons.Default.PowerSettingsNew
        "smg" -> Icons.Default.Stream
        else -> Icons.Default.Handyman
    }

    Box(
        modifier = modifier.drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = 0.15f), Color.Transparent),
                    radius = size.width * 0.7f
                )
            )
        },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vector,
            contentDescription = "Weapon Type $weaponType",
            tint = tint,
            modifier = Modifier.fillMaxSize(0.65f)
        )
    }
}

// Single item row in Case contents info list
@Composable
fun SkinListingRow(skin: CaseSkinTemplate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF131320), RoundedCornerShape(8.dp))
            .border(0.5.dp, skin.rarity.color.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Dot colored in item rarity
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(skin.rarity.color, CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${skin.nameRu} | ${skin.skinRu}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = skin.rarity.displayNameRu,
                color = skin.rarity.color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = " от $$${skin.basePrice * 0.3}",
            color = Color.LightGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// MY INVENTORY DISPLAY
@Composable
fun InventoryScreen(
    inventory: List<InventoryItem>,
    onSell: (InventoryItem) -> Unit,
    onSellAll: () -> Unit
) {
    val sumValue = inventory.sumOf { it.price }
    var selectedInspectItem by remember { mutableStateOf<InventoryItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        // Summary Profit valuation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2B2930), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF49454F), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = "Мой инвентарь", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Предметов: ${inventory.size} | Сумма: $${String.format(Locale.US, "%.2f", sumValue)}",
                    color = Color(0xFFD0BCFF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (inventory.isNotEmpty()) {
                Button(
                    onClick = onSellAll,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEFB8C8),
                        contentColor = Color(0xFF4F378B)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(32.dp).testTag("quick_sell_all_btn")
                ) {
                    Text("Продать всё", fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (inventory.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inventory,
                        contentDescription = "Empty",
                        tint = Color.Gray,
                        modifier = Modifier.size(50.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Инвентарь пуст", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Открывайте кейсы во вкладке «Кейсы»!", color = Color.Gray, fontSize = 11.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(inventory) { item ->
                    InventoryItemCard(item = item, onClick = { selectedInspectItem = item })
                }
            }
        }

        // INSPECT ITEM DETAIL BOTTOM DIALOG
        if (selectedInspectItem != null) {
            val localItem = selectedInspectItem!!
            val rarityEnum = localItem.getRarityEnum()

            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { selectedInspectItem = null },
                confirmButton = {
                    Button(
                        onClick = { selectedInspectItem = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26263B))
                    ) {
                        Text("Закрыть", color = Color.White)
                    }
                },
                dismissButton = {
                    Button(
                        onClick = {
                            onSell(localItem)
                            selectedInspectItem = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                    ) {
                        Text("Продать за $${localItem.price}", color = Color.White)
                    }
                },
                title = { Text(text = "Осмотр скина", color = Color.White) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(rarityEnum.color.copy(alpha = 0.08f))
                                .border(1.5.dp, rarityEnum.color, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            WeaponGlowSilhouette(
                                weaponType = localItem.weaponType,
                                tint = rarityEnum.color,
                                modifier = Modifier.size(70.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (localItem.isStatTrak) {
                            Surface(
                                color = Color(0xFFCF4C14),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Text(
                                    "StatTrak™",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "${localItem.nameRu} | ${localItem.skinRu}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Качество: ${rarityEnum.displayNameRu}",
                            color = rarityEnum.color,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Float-значение: ${localItem.wearFloat} (${localItem.getWearNameRu()})",
                            color = Color.LightGray,
                            fontSize = 10.sp
                        )

                        Divider(color = Color(0xFF2C2C3E), modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Цена продажи:", color = Color.Gray, fontSize = 12.sp)
                            Text("$${localItem.price}", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            )
        }
    }
}

// SMALL INVENTORY CARD ITEM
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryItemCard(item: InventoryItem, onClick: () -> Unit) {
    val rarityColor = item.getRarityEnum().color
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2930)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF49454F)),
        modifier = Modifier
            .fillMaxWidth()
            .height(115.dp)
            .testTag("item_card_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Weapon visual Representation
                WeaponGlowSilhouette(
                    weaponType = item.weaponType,
                    tint = rarityColor,
                    modifier = Modifier.size(38.dp)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    // Title info truncated
                    Text(
                        text = (if (item.isStatTrak) "ST™ " else "") + item.nameRu,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.skinRu,
                        color = Color(0xFFCAC4D0),
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Small price footer in Neon Lavender
                Text(
                    text = "$${item.price}",
                    color = Color(0xFFD0BCFF),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 2.dp)
                )

                // Bottom thick color block representing rarity
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(rarityColor)
                )
            }

            // Wear tag overlay FN, MW, FT, WW, BS
            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = RoundedCornerShape(bottomStart = 4.dp, topEnd = 4.dp),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Text(
                    text = item.getWearInitials(),
                    color = Color.White,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// WEAPON UPGRADER STATE VIEW
@Composable
fun UpgraderScreen(
    viewModel: CaseSimulatorViewModel,
    inventory: List<InventoryItem>
) {
    val selectedInput by viewModel.selectedUpgradeInput.collectAsStateWithLifecycle()
    val selectedTarget by viewModel.selectedUpgradeTarget.collectAsStateWithLifecycle()
    val isUpgrading by viewModel.isUpgrading.collectAsStateWithLifecycle()
    val upgradeResult by viewModel.upgradeResult.collectAsStateWithLifecycle()

    var showInputSelectorDialog by remember { mutableStateOf(false) }
    var showTargetSelectorDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Upgrading roll circular angle math
    val circularAngle = remember { Animatable(0f) }

    LaunchedEffect(isUpgrading) {
        if (isUpgrading) {
            circularAngle.snapTo(0f)
            // Spin 5 circles then slow down to visual precision
            circularAngle.animateTo(
                targetValue = 1800f + (3.6f * viewModel.getUpgradeProbability().toFloat()),
                animationSpec = tween(
                    durationMillis = 2400,
                    easing = CubicBezierEasing(0.08f, 0.6f, 0.12f, 1.0f)
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Апгрейдер Скинов",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )

        // TWO ELEMENT ZONE (SACRIFICE vs TARGET)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // INPUT ZONE COVER
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Жертва", color = Color(0xFFCAC4D0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    onClick = { if (!isUpgrading) showInputSelectorDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("upgrader_sacrifice_zone"),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2B2930),
                    border = BorderStroke(
                        1.dp,
                        if (selectedInput != null) selectedInput!!.getRarityEnum().color else Color(0xFF49454F)
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (selectedInput != null) {
                            val inItem = selectedInput!!
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                WeaponGlowSilhouette(
                                    weaponType = inItem.weaponType,
                                    tint = inItem.getRarityEnum().color,
                                    modifier = Modifier.size(50.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = inItem.nameRu,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$${inItem.price}",
                                    color = Color(0xFFD0BCFF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(imageVector = Icons.Default.AddCircleOutline, contentDescription = "Добавить", tint = Color.LightGray)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Выбрать скин", color = Color.LightGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // TARGET ZONE COVER
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Цель", color = Color(0xFFCAC4D0), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    onClick = { if (!isUpgrading && selectedInput != null) showTargetSelectorDialog = true },
                    enabled = selectedInput != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("upgrader_target_zone"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedInput != null) Color(0xFF2B2930) else Color(0xFF2B2930).copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (selectedTarget != null) selectedTarget!!.rarity.color else Color(0xFF49454F)
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (selectedTarget != null) {
                            val target = selectedTarget!!
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                WeaponGlowSilhouette(
                                    weaponType = target.weaponType,
                                    tint = target.rarity.color,
                                    modifier = Modifier.size(50.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = target.nameRu,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$${target.basePrice}",
                                    color = Color(0xFFD0BCFF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(imageVector = Icons.Default.Search, contentDescription = "Выбрать", tint = Color.Gray)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (selectedInput != null) "Выбрать цель" else "Сначала выберите жертву",
                                    color = Color.Gray,
                                    fontSize = 9.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // CIRCULAR WHEEL GAUGING (SUCCESS PROBABILITY VISUALS)
        if (selectedInput != null && selectedTarget != null) {
            val probability = viewModel.getUpgradeProbability()
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B2930), RoundedCornerShape(16.dp))
                    .border(BorderStroke(1.dp, Color(0xFF49454F)), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Вероятность успеха:",
                    color = Color(0xFFCAC4D0),
                    fontSize = 12.sp
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", probability)}%",
                    color = if (probability > 50.0) Color(0xFFD0BCFF) else Color(0xFFEFB8C8),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Custom Canvas spinning wheel indicator
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .testTag("upgrader_spin_wheel"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 35.dp.toPx()
                        
                        // Draw outer backdrop ring (Failed Slice in dark purple / charcoal)
                        drawArc(
                            color = Color(0xFF49454F).copy(alpha = 0.4f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth)
                        )

                        // Draw success portion (Neon Lavender slice matching % size)
                        drawArc(
                            color = Color(0xFFD0BCFF),
                            startAngle = 270f, // starts from standard top
                            sweepAngle = (3.6f * probability).toFloat(),
                            useCenter = false,
                            style = Stroke(width = strokeWidth)
                        )
                    }

                    // Rotating indicator dial pointer
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(circularAngle.value),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = 30.dp)
                                .background(Color.White, CircleShape)
                        )
                    }

                    // Center text label
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isUpgrading) "АПГРЕЙД..." else "Шанс",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Upgrade Button
                Button(
                    onClick = { viewModel.executeUpgrade() },
                    enabled = !isUpgrading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD0BCFF),
                        disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(44.dp)
                        .testTag("execute_upgrade_trigger")
                ) {
                    if (isUpgrading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF381E72), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("УЛУЧШЕНИЕ...", color = Color(0xFF381E72), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(imageVector = Icons.Default.FlashOn, contentDescription = "Upgrade Action", tint = Color(0xFF381E72))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("УЛУЧШИТЬ С КРАШЕМ!", color = Color(0xFF381E72), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
            }
        } else {
            // Standby instructions
            Surface(
                color = Color(0xFF141424),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.OfflineBolt,
                        contentDescription = "Bolt",
                        tint = Color.Gray.copy(alpha = 0.5f),
                        modifier = Modifier.size(45.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Как это работает?",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "1. Выберите один ненужный скин из вашего инвентаря во вкладке «Жертва»\n" +
                        "2. Выберите цель, на которую хотите улучшить\n" +
                        "3. Чем ближе стоимость предметов друг к другу, тем выше шанс на успех!\n" +
                        "Если повезёт — скин обновится, если нет — сгорит дотла!",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(top = 4.dp),
                        textAlign = TextAlign.Start
                    )
                }
            }
        }

        // UPGRADE OUTCOME RESULT DIALOG
        if (upgradeResult != null) {
            val res = upgradeResult!!
            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { viewModel.clearUpgradeResult() },
                confirmButton = {
                    Button(
                        onClick = { viewModel.clearUpgradeResult() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (res.isSuccess) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                    ) {
                        Text("Понятно", color = Color.White)
                    }
                },
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (res.isSuccess) "АПГРЕЙД УСПЕШЕН! ★" else "КРАШ АПГРЕЙДА...",
                            color = if (res.isSuccess) Color(0xFF2E7D32) else Color(0xFFC62828),
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (res.isSuccess && res.wonItem != null) {
                            val w = res.wonItem
                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(w.getRarityEnum().color.copy(alpha = 0.08f))
                                    .border(2.dp, w.getRarityEnum().color, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                WeaponGlowSilhouette(
                                    weaponType = w.weaponType,
                                    tint = w.getRarityEnum().color,
                                    modifier = Modifier.size(70.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${w.nameRu} | ${w.skinRu}",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Уровень качества: ${w.getRarityEnum().displayNameRu}",
                                color = w.getRarityEnum().color,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Рыночная стоимость: $${w.price}",
                                color = Color(0xFF2E7D32),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        } else {
                            // Loss state
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .background(Color(0xFFC62828).copy(alpha = 0.1f), CircleShape)
                                    .border(1.5.dp, Color(0xFFC62828), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Failed",
                                    tint = Color(0xFFC62828),
                                    modifier = Modifier.size(50.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "Ваш скин сгорел!",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Скин ${res.lostItem.nameRu} за $${res.lostItem.price} был уничтожен.",
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            )
        }

        // SACRIFICE ITEM PICKER DIALOG
        if (showInputSelectorDialog) {
            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { showInputSelectorDialog = false },
                title = { Text("Выберите предмет на апгрейд", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                confirmButton = {
                    TextButton(onClick = { showInputSelectorDialog = false }) {
                        Text("Отмена", color = Color.White)
                    }
                },
                text = {
                    Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        if (inventory.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("В инвентаре нет предметов для апгрейда!", color = Color.Gray, fontSize = 12.sp)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(inventory) { item ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectUpgradeInput(item)
                                                showInputSelectorDialog = false
                                            }
                                    ) {
                                        InventoryItemCard(item = item, onClick = {
                                            viewModel.selectUpgradeInput(item)
                                            showInputSelectorDialog = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }

        // TARGET ITEM PICKER DIALOG
        if (showTargetSelectorDialog && selectedInput != null) {
            val inputPrice = selectedInput!!.price
            // filter candidates globally
            val targetCandidates = CaseDefinitions.list
                .flatMap { it.skins }
                .filter { it.basePrice > inputPrice }
                .distinctBy { it.skinEn }
                .sortedBy { it.basePrice }

            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { showTargetSelectorDialog = false },
                title = { Text("Выберите целевой скин", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                confirmButton = {
                    TextButton(onClick = { showTargetSelectorDialog = false }) {
                        Text("Отмена", color = Color.White)
                    }
                },
                text = {
                    Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        if (targetCandidates.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Нет доступных апгрейдов!", color = Color.Gray)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(targetCandidates) { template ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1D2C)),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, template.rarity.color.copy(alpha = 0.4f)),
                                        onClick = {
                                            viewModel.selectUpgradeTarget(template)
                                            showTargetSelectorDialog = false
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(6.dp),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            WeaponGlowSilhouette(
                                                weaponType = template.weaponType,
                                                tint = template.rarity.color,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = template.nameRu,
                                                    color = Color.LightGray,
                                                    fontSize = 8.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = template.skinRu,
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "$${template.basePrice}",
                                                color = Color(0xFFFF9E00),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}

// TRADE UP CONTRACT EXCHANGE (10 SKINS -> 1 HIGHER SKIN)
@Composable
fun ContractsScreen(
    viewModel: CaseSimulatorViewModel,
    inventory: List<InventoryItem>
) {
    val selectedItems by viewModel.selectedContractItems.collectAsStateWithLifecycle()
    val isSigning by viewModel.isContractSigning.collectAsStateWithLifecycle()
    val contractResult by viewModel.contractResult.collectAsStateWithLifecycle()

    var showContractItemsSelector by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Контракт Обмена",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )

        // CONTRACT BOARD PAD GRAPHICS
        Surface(
            color = Color(0xFF2B2930),
            border = BorderStroke(1.dp, Color(0xFF49454F)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "КОНТРАКТ ОБЯЗАТЕЛЬСТВЕННОГО ОБМЕНА",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Вложите ровно 10 скинов одинакового качества",
                    color = Color(0xFFCAC4D0),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Grid representation of 10 Contract slots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Split into two rows of 5 for elegant styling
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (i in 0 until 5) {
                            ContractGridItemSlot(
                                index = i + 1,
                                item = selectedItems.getOrNull(i),
                                onRemove = { viewModel.toggleContractItemSelection(it) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (i in 5 until 10) {
                            ContractGridItemSlot(
                                index = i + 1,
                                item = selectedItems.getOrNull(i),
                                onRemove = { viewModel.toggleContractItemSelection(it) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { showContractItemsSelector = true },
                enabled = !isSigning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF381E72),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(42.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Заполнить", color = Color.White, fontSize = 12.sp)
            }

            // Exchage Trigger Button in Glowing Lavender
            Button(
                onClick = { viewModel.executeTradeUpContract() },
                enabled = selectedItems.size == 10 && !isSigning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD0BCFF),
                    disabledContainerColor = Color.Gray.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.2f).height(42.dp).testTag("sign_contract_button")
            ) {
                if (isSigning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color(0xFF381E72), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ПОДПИСАНИЕ...", color = Color(0xFF381E72), fontSize = 11.sp)
                } else {
                    Icon(imageVector = Icons.Default.BorderColor, contentDescription = "Sign", tint = Color(0xFF381E72))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ПОДПИСАТЬ", color = Color(0xFF381E72), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quality quick auto filler aids
        if (selectedItems.isEmpty() && inventory.size >= 10) {
            Text(
                "Быстрое автозаполнение по редкости:",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            val raritiesInInventory = inventory.map { it.getRarityEnum() }.distinctBy { it.id }.sortedBy { it.ordinal }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                raritiesInInventory.forEach { rarity ->
                    val totalRarity = inventory.count { it.rarity == rarity.id }
                    if (totalRarity >= 10) {
                        Button(
                            onClick = { viewModel.autoSelectContractSkinsByRarity(rarity.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = rarity.color.copy(alpha = 0.15f), contentColor = rarity.color),
                            border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("${rarity.displayNameRu} (10)", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // TRADE UP COMPLETED DIALOG
        if (contractResult != null) {
            val res = contractResult!!
            val rarityEnum = res.getRarityEnum()
            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { viewModel.closeContractResult() },
                confirmButton = {
                    Button(
                        onClick = { viewModel.closeContractResult() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Text("Забрать скин в инвентарь", color = Color.White)
                    }
                },
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("ПОДПИСАНО И ВЫДАНО!", color = Color(0xFFFF9E00), fontWeight = FontWeight.Black)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(rarityEnum.color.copy(alpha = 0.08f))
                                .border(2.dp, rarityEnum.color, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            WeaponGlowSilhouette(
                                weaponType = res.weaponType,
                                tint = rarityEnum.color,
                                modifier = Modifier.size(70.dp)
                              )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${res.nameRu} | ${res.skinRu}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Качество: ${rarityEnum.displayNameRu}",
                            color = rarityEnum.color,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Wear: ${res.getWearNameRu()} (${res.wearFloat})",
                            color = Color.LightGray,
                            fontSize = 10.sp
                        )

                        Divider(color = Color(0xFF282838), modifier = Modifier.padding(vertical = 10.dp))

                        Text("Рыночная цена полученного скина:", color = Color.Gray, fontSize = 11.sp)
                        Text("$${res.price}", color = Color(0xFF2E7D32), fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                }
            )
        }

        // ITEMS PICKER DIALOG FOR CONTRACTS
        if (showContractItemsSelector) {
            AlertDialog(
                containerColor = Color(0xFF141424),
                onDismissRequest = { showContractItemsSelector = false },
                title = { Text("Выберите предметы для контракта", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
                confirmButton = {
                    Button(
                        onClick = { showContractItemsSelector = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Text("Готово (${selectedItems.size}/10)", color = Color.White)
                    }
                },
                text = {
                    Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                        if (inventory.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Ваш инвентарь полностью пуст!", color = Color.Gray)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(inventory) { item ->
                                    val isSelected = selectedItems.any { it.id == item.id }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = 2.dp,
                                                color = if (isSelected) Color(0xFFFF9E00) else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                    ) {
                                        InventoryItemCard(item = item, onClick = {
                                            viewModel.toggleContractItemSelection(item)
                                        })
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.3f))
                                            )
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = Color(0xFFFF9E00),
                                                modifier = Modifier.size(24.dp).align(Alignment.Center)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}

// Single Slot Row layout on Contract Board
@Composable
fun ContractGridItemSlot(index: Int, item: InventoryItem?, onRemove: (InventoryItem) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Color(0xFF2B2930), RoundedCornerShape(8.dp))
            .border(
                1.dp,
                if (item != null) item.getRarityEnum().color.copy(alpha = 0.5f) else Color(0xFF49454F),
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Text(
                "Слот $index:",
                color = Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))

            if (item != null) {
                Box(modifier = Modifier.size(8.dp).background(item.getRarityEnum().color, CircleShape))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${item.nameRu} | ${item.skinRu}",
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    "Пустой слот",
                    color = Color.DarkGray,
                    fontSize = 10.sp
                )
            }
        }

        if (item != null) {
            IconButton(
                onClick = { onRemove(item) },
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = "Remove",
                    tint = Color.LightGray,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// COIN CLICKER FOR FREE MONEY COINS (MINI GAME)
@Composable
fun ClickerScreen(viewModel: CaseSimulatorViewModel) {
    var clicksList = remember { mutableStateListOf<ClickAnimationInfo>() }
    var scaleAnim = remember { Animatable(1.0f) }
    
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Фарм-Кликер валюты",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Закончились деньги? Кликай на золотой кейс, чтобы заработать!",
                color = Color.LightGray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(35.dp))

            // The main golden clickable chest/coin
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .scale(scaleAnim.value)
                    // Custom Draw Neon Lavender halo backdrops
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFD0BCFF).copy(alpha = 0.45f), Color.Transparent),
                                radius = size.width * 0.75f
                            )
                        )
                    }
                    .background(Color(0xFF2B2930), CircleShape)
                    .border(3.dp, Color(0xFFD0BCFF), CircleShape)
                    // Click Listener captures raw tap coordinate offsets
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                coroutineScope.launch {
                                    scaleAnim.animateTo(0.88f, animationSpec = tween(50))
                                    scaleAnim.animateTo(1.0f, animationSpec = spring(dampingRatio = 0.45f))
                                }
                                
                                // Perform earn logic
                                val isCritical = Math.random() < 0.08
                                val earnedStr = if (isCritical) "+$2.25!" else "+$0.15"
                                viewModel.clickEarnCoins()
                                
                                // Spawn floating +$text
                                val freshClick = ClickAnimationInfo(
                                    id = System.currentTimeMillis() + offset.hashCode(),
                                    x = offset.x - 50f,
                                    y = offset.y,
                                    text = earnedStr,
                                    isCrit = isCritical
                                )
                                clicksList.add(freshClick)

                                // Delay to fade out floating text
                                coroutineScope.launch {
                                    delay(800)
                                    clicksList.removeAll { it.id == freshClick.id }
                                }
                            }
                        )
                    }
                    .testTag("golden_clicker_coin"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = "Gold Box",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(75.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "КЛИК!",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Surface(
                color = Color(0xFF2B2930),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF49454F)),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = "Info", tint = Color(0xFFD0BCFF))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Каждое нажатие дает +$0.15 долларов. Шанс 8% получить КРИТИЧЕСКИЙ бонус в размере +$2.25!",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        }

        // FLOATING CLICK FLOATS OVERLAY
        clicksList.forEach { click ->
            FloatingClickText(click = click)
        }
    }
}

// Pulsing up & Out text animation
@Composable
fun FloatingClickText(click: ClickAnimationInfo) {
    val animY = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(1.0f) }

    LaunchedEffect(key1 = true) {
        launch {
            animY.animateTo(
                targetValue = -120f,
                animationSpec = tween(700, easing = LinearEasing)
            )
        }
        launch {
            delay(400)
            animAlpha.animateTo(
                targetValue = 0.0f,
                animationSpec = tween(300)
            )
        }
    }

    Box(
        modifier = Modifier
            .offset(
                x = (click.x / 4).dp, // Adjusting scale conversion
                y = (click.y / 4).dp + animY.value.dp
            )
            .alpha(animAlpha.value)
    ) {
        Text(
            text = click.text,
            fontSize = if (click.isCrit) 18.sp else 13.sp,
            fontWeight = FontWeight.Black,
            color = if (click.isCrit) Color(0xFFEFB8C8) else Color(0xFFD0BCFF)
        )
    }
}

// Utility extension for custom scale animate
fun Modifier.scale(scale: Float) = this.then(
    Modifier.drawBehind {
        // Simple scale helper implemented through native DrawScope transform if needed
        // But Compose scale is natively implemented as:
    }.graphicsLayer(scaleX = scale, scaleY = scale)
)

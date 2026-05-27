package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class SpinState {
    object Idle : SpinState()
    data class Spinning(
        val caseDef: CaseDefinition,
        val strip: List<InventoryItem>, // A row of ~40 items with the winning item in the back
        val winnerIndex: Int,
        val winningItem: InventoryItem
    ) : SpinState()
    data class Reveal(
        val item: InventoryItem,
        val caseDef: CaseDefinition
    ) : SpinState()
}

class CaseSimulatorViewModel(application: Application) : AndroidViewModel(application) {
    private val database = CaseDatabase.getDatabase(application)
    private val repository = SimulatorRepository(database.simulatorDao())

    // UI state flows
    val inventory: StateFlow<List<InventoryItem>> = repository.allInventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userStats: StateFlow<UserStats> = repository.userStats
        .map { it ?: UserStats() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserStats())

    // Navigation and screen tabs
    // "cases" (case list), "inventory" (my skins), "upgrader" (skin upgrade), "contracts" (10-skin swap), "clicker" (earn free coins)
    private val _currentTab = MutableStateFlow("cases")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    // For case details focus
    private val _selectedCase = MutableStateFlow<CaseDefinition?>(null)
    val selectedCase: StateFlow<CaseDefinition?> = _selectedCase.asStateFlow()

    // Handling case spinner state
    private val _spinState = MutableStateFlow<SpinState>(SpinState.Idle)
    val spinState: StateFlow<SpinState> = _spinState.asStateFlow()

    // Upgrader states
    private val _selectedUpgradeInput = MutableStateFlow<InventoryItem?>(null)
    val selectedUpgradeInput: StateFlow<InventoryItem?> = _selectedUpgradeInput.asStateFlow()

    private val _selectedUpgradeTarget = MutableStateFlow<CaseSkinTemplate?>(null)
    val selectedUpgradeTarget: StateFlow<CaseSkinTemplate?> = _selectedUpgradeTarget.asStateFlow()

    private val _isUpgrading = MutableStateFlow(false)
    val isUpgrading: StateFlow<Boolean> = _isUpgrading.asStateFlow()

    private val _upgradeResult = MutableStateFlow<UpgradeResult?>(null)
    val upgradeResult: StateFlow<UpgradeResult?> = _upgradeResult.asStateFlow()

    // Trade up states
    private val _selectedContractItems = MutableStateFlow<List<InventoryItem>>(emptyList())
    val selectedContractItems: StateFlow<List<InventoryItem>> = _selectedContractItems.asStateFlow()

    private val _isContractSigning = MutableStateFlow(false)
    val isContractSigning: StateFlow<Boolean> = _isContractSigning.asStateFlow()

    private val _contractResult = MutableStateFlow<InventoryItem?>(null)
    val contractResult: StateFlow<InventoryItem?> = _contractResult.asStateFlow()

    // Alerts and messages
    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()

    init {
        // Init stats
        viewModelScope.launch {
            repository.getOrInitializeStats()
        }
    }

    fun setTab(tab: String) {
        _currentTab.value = tab
        // Clear secondary states
        if (tab != "cases") _selectedCase.value = null
    }

    fun selectCase(caseDef: CaseDefinition?) {
        _selectedCase.value = caseDef
        _spinState.value = SpinState.Idle
    }

    // Sell weapon from inventory
    fun sellItem(item: InventoryItem) {
        viewModelScope.launch {
            repository.sellItem(item)
            _toastMessage.emit("Продано: ${item.nameRu} | ${item.skinRu} за $${item.price}")
        }
    }

    // Sell everything in inventory to cash out!
    fun sellAllInventory() {
        viewModelScope.launch {
            val items = inventory.value
            if (items.isEmpty()) {
                _toastMessage.emit("Инвентарь пуст!")
                return@launch
            }
            repository.sellMultipleItems(items)
            val sumValue = items.sumOf { it.price }
            _toastMessage.emit("Продано items: ${items.size} на сумму $${String.format("%.2f", sumValue)}")
        }
    }

    // Double-earn clicker coins
    fun clickEarnCoins() {
        viewModelScope.launch {
            val baseEarn = 0.15
            // 8% chance at a critical click (multiplier)
            val isCrit = Math.random() < 0.08
            val multiplier = if (isCrit) 15.0 else 1.0
            val amount = baseEarn * multiplier
            repository.clickToEarn(amount)
            if (isCrit) {
                _toastMessage.emit("КРИТИЧЕСКИЙ КЛИК! +$${String.format("%.2f", amount)}!")
            }
        }
    }

    // Claim daily credits
    fun claimDailyReward() {
        viewModelScope.launch {
            val result = repository.claimDailyReward()
            if (result != null) {
                _toastMessage.emit("Ежедневная награда получена: +$${result}")
            } else {
                _toastMessage.emit("Ежедневный бонус ещё недоступен! Приходите позже (раз в 24 часа).")
            }
        }
    }

    // Start case spin animation
    fun startCaseOpening(caseDef: CaseDefinition) {
        viewModelScope.launch {
            val stats = userStats.value
            if (stats.balance < caseDef.price) {
                _toastMessage.emit("Недостаточно средств для открытия! ($${caseDef.price})")
                return@launch
            }

            // Call repository to deduct balance and generate winning item
            val winningItem = repository.openCase(caseDef) ?: return@launch

            // Generate a rolling strip of ~40 items
            // Winner will be located at index 35
            val totalItems = 45
            val winnerIndex = 35
            val strip = ArrayList<InventoryItem>()
            
            for (i in 0 until totalItems) {
                if (i == winnerIndex) {
                    strip.add(winningItem)
                } else {
                    // Populate other indexes with templates from the case (or globally if knifeCase)
                    val rSkin = CaseDefinitions.getRandomSkinFromCase(caseDef)
                    strip.add(rSkin)
                }
            }

            // Set state to Spinning
            _spinState.value = SpinState.Spinning(
                caseDef = caseDef,
                strip = strip,
                winnerIndex = winnerIndex,
                winningItem = winningItem
            )
        }
    }

    fun finishSpinAndReveal(won: InventoryItem, caseDef: CaseDefinition) {
        _spinState.value = SpinState.Reveal(won, caseDef)
    }

    fun closeReveal() {
        _spinState.value = SpinState.Idle
    }

    // UPGRADER ACTIONS
    fun selectUpgradeInput(item: InventoryItem?) {
        _selectedUpgradeInput.value = item
        // Auto-select a compatible target skin if not matching
        recalcUpgradeTargetOption()
    }

    private fun recalcUpgradeTargetOption() {
        val input = _selectedUpgradeInput.value
        if (input == null) {
            _selectedUpgradeTarget.value = null
            return
        }
        // Grab a target template that is more valuable than input price
        val candidates = CaseDefinitions.list
            .flatMap { it.skins }
            .filter { it.basePrice > input.price }
            .sortedBy { it.basePrice }

        if (candidates.isNotEmpty()) {
            _selectedUpgradeTarget.value = candidates.first()
        } else {
            // fallback
            _selectedUpgradeTarget.value = CaseDefinitions.knivesList.random()
        }
    }

    fun selectUpgradeTarget(template: CaseSkinTemplate) {
        _selectedUpgradeTarget.value = template
    }

    // Calculate probability based on input price and target base price
    fun getUpgradeProbability(): Double {
        val input = _selectedUpgradeInput.value ?: return 0.0
        val target = _selectedUpgradeTarget.value ?: return 0.0
        
        // Equation for probability based on values (usually with small fee of 5%-10%)
        val ratio = input.price / target.basePrice
        val prob = ratio * 95.0 // 95% maximum to keep elements of risk
        return Math.min(Math.max(prob, 0.5), 95.0)
    }

    fun executeUpgrade() {
        val input = _selectedUpgradeInput.value ?: return
        val target = _selectedUpgradeTarget.value ?: return
        if (_isUpgrading.value) return

        viewModelScope.launch {
            _isUpgrading.value = true
            _upgradeResult.value = null

            // Delay for spinning wheel animation visual suspense! (2.5 seconds)
            delay(2500)

            val prob = getUpgradeProbability()
            val result = repository.performUpgrade(input, target, prob)
            _upgradeResult.value = result

            // Clear selected input as it was destroyed/used in process
            _selectedUpgradeInput.value = null
            _isUpgrading.value = false

            if (result.isSuccess) {
                _toastMessage.emit("УСПЕШНЫЙ АПГРЕЙД! Вы получили ${result.wonItem?.nameRu}")
            } else {
                _toastMessage.emit("ОШИБКА АПГРЕЙДА! Предмет ${result.lostItem.nameRu} уничтожен.")
            }
        }
    }

    fun clearUpgradeResult() {
        _upgradeResult.value = null
        _selectedUpgradeInput.value = null
        recalcUpgradeTargetOption()
    }

    // CONTRACTS ACTIONS
    fun toggleContractItemSelection(item: InventoryItem) {
        val current = _selectedContractItems.value.toMutableList()
        if (current.any { it.id == item.id }) {
            current.removeAll { it.id == item.id }
        } else {
            if (current.size >= 10) {
                viewModelScope.launch {
                    _toastMessage.emit("Контракт может содержать максимум 10 предметов!")
                }
                return
            }
            // If we have items already, require same rarity tier
            if (current.isNotEmpty() && current.first().rarity != item.rarity) {
                viewModelScope.launch {
                    _toastMessage.emit("Все предметы в контракте должны быть одного качества!")
                }
                return
            }
            current.add(item)
        }
        _selectedContractItems.value = current
    }

    fun autoSelectContractSkinsByRarity(rarityId: String) {
        val matching = inventory.value.filter { it.rarity == rarityId }.take(10)
        _selectedContractItems.value = matching
    }

    fun executeTradeUpContract() {
        val selected = _selectedContractItems.value
        if (selected.size != 10) return
        if (_isContractSigning.value) return

        viewModelScope.launch {
            _isContractSigning.value = true
            _contractResult.value = null

            // Delay for contract stamp animation! (3.0 seconds)
            delay(3000)

            val wonItem = repository.performTradeUp(selected)
            _contractResult.value = wonItem
            _isContractSigning.value = false
            _selectedContractItems.value = emptyList()

            if (wonItem != null) {
                _toastMessage.emit("КОНТРАКТ ПОДПИСАН! Получен скин: ${wonItem.nameRu} | ${wonItem.skinRu}")
            } else {
                _toastMessage.emit("Ошибка при выполнении контракта.")
            }
        }
    }

    fun closeContractResult() {
        _contractResult.value = null
    }

    fun resetApp() {
        viewModelScope.launch {
            repository.resetStatsAndInventory()
            _toastMessage.emit("Прогресс сброшен! Баланс обновлен до $250.00.")
            _selectedUpgradeInput.value = null
            _selectedUpgradeTarget.value = null
            _selectedContractItems.value = emptyList()
            _selectedCase.value = null
            _spinState.value = SpinState.Idle
        }
    }
}

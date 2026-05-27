package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class SimulatorRepository(private val dao: SimulatorDao) {

    // Expose all items in inventory
    val allInventory: Flow<List<InventoryItem>> = dao.getAllInventory().flowOn(Dispatchers.IO)

    // Expose user economics stats
    val userStats: Flow<UserStats?> = dao.getUserStatsFlow().flowOn(Dispatchers.IO)

    // Helper to get or initialize stats safely
    private suspend fun getOrInitializeStatsInternal(): UserStats {
        return dao.getUserStatsDirect() ?: UserStats().also {
            dao.insertOrUpdateStats(it)
        }
    }

    suspend fun getOrInitializeStats(): UserStats = withContext(Dispatchers.IO) {
        getOrInitializeStatsInternal()
    }

    // Opens a case, deducting balance and adding won item to the inventory
    suspend fun openCase(caseDef: CaseDefinition): InventoryItem? = withContext(Dispatchers.IO) {
        val stats = getOrInitializeStatsInternal()
        if (stats.balance >= caseDef.price) {
            // Deduct funds and record stats
            val updatedStats = stats.copy(
                balance = Math.round((stats.balance - caseDef.price) * 100.0) / 100.0,
                casesOpened = stats.casesOpened + 1
            )
            dao.insertOrUpdateStats(updatedStats)

            // Generate random won weapon
            val wonItem = CaseDefinitions.getRandomSkinFromCase(caseDef)
            val insertId = dao.insertItem(wonItem)
            
            // Return item with its newly assigned row ID
            wonItem.copy(id = insertId.toInt())
        } else {
            null // Insufficient funds
        }
    }

    // Sell a won item from inventory
    suspend fun sellItem(item: InventoryItem) = withContext(Dispatchers.IO) {
        dao.deleteItem(item)
        val stats = getOrInitializeStatsInternal()
        val updatedStats = stats.copy(
            balance = Math.round((stats.balance + item.price) * 100.0) / 100.0
        )
        dao.insertOrUpdateStats(updatedStats)
    }

    // Bulk sell products
    suspend fun sellMultipleItems(items: List<InventoryItem>) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val sumValue = items.sumOf { it.price }
        val ids = items.map { it.id }
        dao.deleteItemsByIds(ids)
        
        val stats = getOrInitializeStatsInternal()
        val updatedStats = stats.copy(
            balance = Math.round((stats.balance + sumValue) * 100.0) / 100.0
        )
        dao.insertOrUpdateStats(updatedStats)
    }

    // Add cash (from clicking mini-game)
    suspend fun clickToEarn(amount: Double) = withContext(Dispatchers.IO) {
        val stats = getOrInitializeStatsInternal()
        val updatedStats = stats.copy(
            balance = Math.round((stats.balance + amount) * 100.0) / 100.0
        )
        dao.insertOrUpdateStats(updatedStats)
    }

    // Daily Claim reward
    suspend fun claimDailyReward(): Double? = withContext(Dispatchers.IO) {
        val stats = getOrInitializeStatsInternal()
        val now = System.currentTimeMillis()
        val cooldownMillis = 24 * 60 * 60 * 1000L // 24 Hours
        
        if (now - stats.lastDailyClaim >= cooldownMillis) {
            val rewardAmount = 100.00
            val updatedStats = stats.copy(
                balance = Math.round((stats.balance + rewardAmount) * 100.0) / 100.0,
                lastDailyClaim = now
            )
            dao.insertOrUpdateStats(updatedStats)
            rewardAmount
        } else {
            null // Cooldown active
        }
    }

    // Trade-Up contract: trade 10 items of the SAME rarity for 1 item of 1 tier higher rarity
    suspend fun performTradeUp(inputItems: List<InventoryItem>): InventoryItem? = withContext(Dispatchers.IO) {
        if (inputItems.size != 10) return@withContext null
        
        // Ensure all are of the same rarity tier
        val targetRarityId = inputItems.first().rarity
        if (inputItems.any { it.rarity != targetRarityId }) return@withContext null
        
        val currentRarity = SkinRarity.entries.find { it.id == targetRarityId } ?: return@withContext null
        
        // Find next rarity tier
        val nextRarity = when (currentRarity) {
            SkinRarity.CONSUMER -> SkinRarity.MIL_SPEC
            SkinRarity.MIL_SPEC -> SkinRarity.RESTRICTED
            SkinRarity.RESTRICTED -> SkinRarity.CLASSIFIED
            SkinRarity.CLASSIFIED -> SkinRarity.COVERT
            else -> SkinRarity.SPECIAL // Covert trades to Special (Knife)
        }

        // Search the static definitions list for skins matching the new rarity tier
        val candidateTemplates = CaseDefinitions.list
            .flatMap { it.skins }
            .filter { it.rarity == nextRarity }
            .distinctBy { it.skinEn } // unique names
        
        val template = if (candidateTemplates.isNotEmpty()) {
            candidateTemplates.random()
        } else {
            // fallback if null
            CaseDefinitions.knivesList.random()
        }

        // Generate final trade-up skin
        val wonItem = template.generateItem()
        
        // Remove 10 inputs from DB
        dao.deleteItemsByIds(inputItems.map { it.id })
        
        // Insert new won item
        val newId = dao.insertItem(wonItem)
        
        // Update stats
        val stats = getOrInitializeStatsInternal()
        val updatedStats = stats.copy(
            contractsCompleted = stats.contractsCompleted + 1
        )
        dao.insertOrUpdateStats(updatedStats)

        wonItem.copy(id = newId.toInt())
    }

    // Upgrader simulation
    suspend fun performUpgrade(
        inputItem: InventoryItem,
        targetTemplate: CaseSkinTemplate,
        successProbability: Double
    ): UpgradeResult = withContext(Dispatchers.IO) {
        val stats = getOrInitializeStatsInternal()
        val luckyRoll = Math.random() // 0.0 - 1.0
        val isSuccess = luckyRoll <= (successProbability / 100.0)
        
        // Delete the input item from database regardless (it is consumed)
        dao.deleteItem(inputItem)
        
        val resultItem = if (isSuccess) {
            val won = targetTemplate.generateItem()
            val newId = dao.insertItem(won)
            won.copy(id = newId.toInt())
        } else {
            null
        }

        val updatedStats = stats.copy(
            upgradesAttempted = stats.upgradesAttempted + 1,
            upgradesSucceeded = stats.upgradesSucceeded + (if (isSuccess) 1 else 0)
        )
        dao.insertOrUpdateStats(updatedStats)

        UpgradeResult(
            isSuccess = isSuccess,
            wonItem = resultItem,
            lostItem = inputItem
        )
    }

    // For debugging/testing, provide free starter money
    suspend fun resetStatsAndInventory() = withContext(Dispatchers.IO) {
        dao.clearInventory()
        val freshStats = UserStats(id = 1, balance = 250.00, casesOpened = 0)
        dao.insertOrUpdateStats(freshStats)
    }
}

data class UpgradeResult(
    val isSuccess: Boolean,
    val wonItem: InventoryItem?,
    val lostItem: InventoryItem
)

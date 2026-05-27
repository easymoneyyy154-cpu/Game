package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.compose.ui.graphics.Color

// Rarity level definition
enum class SkinRarity(val id: String, val displayNameRu: String, val displayNameEn: String, val color: Color) {
    CONSUMER("consumer", "Ширпотреб", "Consumer Grade", Color(0xFFB0C3D9)),
    MIL_SPEC("mil_spec", "Армейское", "Mil-Spec Grade", Color(0xFF4B69FF)),
    RESTRICTED("restricted", "Запрещенное", "Restricted", Color(0xFF8847FF)),
    CLASSIFIED("classified", "Засекреченное", "Classified", Color(0xFFD32CE6)),
    COVERT("covert", "Тайное", "Covert", Color(0xFFEB4B4B)),
    SPECIAL("special", "Редкое особое ★", "Special Rare ★", Color(0xFFE4AE39))
}

// Room database representation of a user's won item
@Entity(tableName = "inventory")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nameEn: String,
    val nameRu: String,
    val skinEn: String,
    val skinRu: String,
    val weaponType: String, // Rifle, Pistol, Sniper, SMG, Knife, Gloves
    val rarity: String, // from enum
    val price: Double,
    val wearFloat: Float, // 0.0f - 1.0f
    val isStatTrak: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getWearNameRu(): String {
        return when {
            wearFloat <= 0.07f -> "Прямо с завода"
            wearFloat <= 0.15f -> "Немного поношенное"
            wearFloat <= 0.38f -> "После полевых испытаний"
            wearFloat <= 0.45f -> "Поношенное"
            else -> "Закаленное в боях"
        }
    }

    fun getWearInitials(): String {
        return when {
            wearFloat <= 0.07f -> "FN"
            wearFloat <= 0.15f -> "MW"
            wearFloat <= 0.38f -> "FT"
            wearFloat <= 0.45f -> "WW"
            else -> "BS"
        }
    }

    fun getRarityEnum(): SkinRarity {
        return SkinRarity.entries.find { it.id == rarity } ?: SkinRarity.CONSUMER
    }
}

// Room database representation of single user economics record
@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val id: Int = 1,
    val balance: Double = 150.00, // Starts with $150
    val casesOpened: Int = 0,
    val upgradesAttempted: Int = 0,
    val upgradesSucceeded: Int = 0,
    val contractsCompleted: Int = 0,
    val lastDailyClaim: Long = 0L // Timestamp of last Daily Bonus
)

// Static data representation of a templated Skin for case generation
data class CaseSkinTemplate(
    val nameEn: String,
    val nameRu: String,
    val skinEn: String,
    val skinRu: String,
    val weaponType: String,
    val rarity: SkinRarity,
    val basePrice: Double // Base price for FN. Wears will scale this!
) {
    fun generateItem(forcedFloat: Float? = null): InventoryItem {
        val fl = forcedFloat ?: (0.01f + (0.98f * Math.random().toFloat())) // Random scale
        // Wear price multiplier: Factory New is 100%, Battle-Scarred can fall to 25%-40%
        val wearMult = when {
            fl <= 0.07f -> 1.0
            fl <= 0.15f -> 0.8
            fl <= 0.38f -> 0.6
            fl <= 0.45f -> 0.45
            else -> 0.3
        }
        val finalPrice = basePrice * wearMult
        
        // 10% chance to be StatTrak (if not Special rare)
        val isST = rarity != SkinRarity.SPECIAL && Math.random() < 0.10

        return InventoryItem(
            nameEn = nameEn,
            nameRu = nameRu,
            skinEn = skinEn,
            skinRu = skinRu,
            weaponType = weaponType,
            rarity = rarity.id,
            price = Math.round(finalPrice * (if (isST) 1.3 else 1.0) * 100.0) / 100.0,
            wearFloat = fl,
            isStatTrak = isST
        )
    }
}

// Case definitions with specific templates, titles, and price.
data class CaseDefinition(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val price: Double,
    val descriptionRu: String,
    val color: Color,
    val skins: List<CaseSkinTemplate>
)

object CaseDefinitions {
    // Shared list of Knives for Special Rare slot (yellow)
    val knivesList = listOf(
        CaseSkinTemplate("Karambit", "Керамбит", "Fade", "Градиент", "Knife", SkinRarity.SPECIAL, 1200.0),
        CaseSkinTemplate("M9 Bayonet", "M9 Штык-нож", "Doppler (Phase 4)", "Волны", "Knife", SkinRarity.SPECIAL, 980.0),
        CaseSkinTemplate("Butterfly Knife", "Нож-бабочка", "Crimson Web", "Кровавая паутина", "Knife", SkinRarity.SPECIAL, 1400.0),
        CaseSkinTemplate("Skeleton Knife", "Скелетный нож", "Case Hardened", "Поверхностная закалка", "Knife", SkinRarity.SPECIAL, 750.0),
        CaseSkinTemplate("Talon Knife", "Когтевой нож", "Tiger Tooth", "Зуб тигра", "Knife", SkinRarity.SPECIAL, 680.0),
        CaseSkinTemplate("Sport Gloves", "Спортивные перчатки", "Vice", "Порок", "Gloves", SkinRarity.SPECIAL, 1800.0),
        CaseSkinTemplate("Specialist Gloves", "Перчатки спецназа", "Crimson Kimono", "Кровавое кимоно", "Gloves", SkinRarity.SPECIAL, 1100.0)
    )

    val nostagiaCase = CaseDefinition(
        id = "nostalgia",
        nameRu = "Кейс «Ностальгия»",
        nameEn = "Nostalgia Case",
        price = 2.50,
        descriptionRu = "Классические легендарные скины — Вой, Дракон и Азимов!",
        color = Color(0xFFE44A39),
        skins = listOf(
            CaseSkinTemplate("AWP", "AWP", "Dragon Lore", "История о драконе", "Sniper", SkinRarity.COVERT, 2500.0),
            CaseSkinTemplate("M4A4", "M4A4", "Howl", "Вой", "Rifle", SkinRarity.COVERT, 1800.0),
            CaseSkinTemplate("AK-47", "AK-47", "Asiimov", "Азимов", "Rifle", SkinRarity.CLASSIFIED, 240.0),
            CaseSkinTemplate("Desert Eagle", "Desert Eagle", "Kumicho Dragon", "Дракон-кумихо", "Pistol", SkinRarity.CLASSIFIED, 75.0),
            CaseSkinTemplate("Glock-18", "Glock-18", "Fade", "Градиент", "Pistol", SkinRarity.COVERT, 600.0),
            CaseSkinTemplate("AWP", "AWP", "Asiimov", "Азимов", "Sniper", SkinRarity.CLASSIFIED, 220.0),
            CaseSkinTemplate("M4A1-S", "M4A1-S", "Decimator", "Дециматор", "Rifle", SkinRarity.RESTRICTED, 35.0),
            CaseSkinTemplate("Five-SeveN", "Five-SeveN", "Angry Mob", "Разъяренная толпа", "Pistol", SkinRarity.RESTRICTED, 25.0),
            CaseSkinTemplate("USP-S", "USP-S", "Cyrex", "Сайрекс", "Pistol", SkinRarity.RESTRICTED, 15.0),
            CaseSkinTemplate("MAC-10", "MAC-10", "Neon Rider", "Неоновый гонщик", "SMG", SkinRarity.CLASSIFIED, 45.0),
            CaseSkinTemplate("Glock-18", "Glock-18", "High Beam", "Дальний свет", "Pistol", SkinRarity.MIL_SPEC, 2.5),
            CaseSkinTemplate("USP-S", "USP-S", "Lead Conduit", "Проводник", "Pistol", SkinRarity.MIL_SPEC, 2.0),
            CaseSkinTemplate("P250", "P250", "Sand Dune", "Песчаные дюны", "Pistol", SkinRarity.CONSUMER, 0.40),
            CaseSkinTemplate("Nova", "Nova", "Sand Dune", "Песчаные дюны", "Shotgun", SkinRarity.CONSUMER, 0.30)
        )
    )

    val animeCase = CaseDefinition(
        id = "anime_neon",
        nameRu = "Кейс «Аниме & Неон»",
        nameEn = "Anime & Neon Case",
        price = 5.00,
        descriptionRu = "Взрыв ярких неоновых цветов и восточной аниме-культуры!",
        color = Color(0xFFD32CE6),
        skins = listOf(
            CaseSkinTemplate("M4A4", "M4A4", "Temukau", "Темукау", "Rifle", SkinRarity.COVERT, 600.0),
            CaseSkinTemplate("AWP", "AWP", "Oni Taiji", "Они Тайдзи", "Sniper", SkinRarity.COVERT, 450.0),
            CaseSkinTemplate("AK-47", "AK-47", "Neon Revolution", "Неоновая революция", "Rifle", SkinRarity.COVERT, 120.0),
            CaseSkinTemplate("AUG", "AUG", "Akihabara Accept", "Акцепт Акихабара", "Rifle", SkinRarity.COVERT, 1800.0),
            CaseSkinTemplate("MAC-10", "MAC-10", "Pastel Ride", "Пастельный рай", "SMG", SkinRarity.CLASSIFIED, 55.0),
            CaseSkinTemplate("Glock-18", "Glock-18", "Vogue", "Мода", "Pistol", SkinRarity.RESTRICTED, 18.0),
            CaseSkinTemplate("Galil AR", "Galil AR", "Sugar Rush", "Сахарная лихорадка", "Rifle", SkinRarity.RESTRICTED, 22.0),
            CaseSkinTemplate("P90", "P90", "Shallow Grave", "Мелкая могила", "SMG", SkinRarity.RESTRICTED, 12.0),
            CaseSkinTemplate("M4A1-S", "M4A1-S", "Player Two", "Второй игрок", "Rifle", SkinRarity.CLASSIFIED, 150.0),
            CaseSkinTemplate("MP9", "MP9", "Mount Fuji", "Гора Фудзи", "SMG", SkinRarity.MIL_SPEC, 4.5),
            CaseSkinTemplate("Glock-18", "Glock-18", "Sacrifice", "Жертва", "Pistol", SkinRarity.MIL_SPEC, 2.2),
            CaseSkinTemplate("Dual Berettas", "Dual Berettas", "Melondrama", "Арбузная драма", "Pistol", SkinRarity.CLASSIFIED, 30.0),
            CaseSkinTemplate("P250", "P250", "Cassette", "Кассета", "Pistol", SkinRarity.CONSUMER, 0.50),
            CaseSkinTemplate("SG 553", "SG 553", "Aloha", "Алоха", "Rifle", SkinRarity.CONSUMER, 0.40)
        )
    )

    val knifeCase = CaseDefinition(
        id = "knives_only",
        nameRu = "Премиум «Ножевой»",
        nameEn = "Golden Knife Case",
        price = 45.00,
        descriptionRu = "Только редкие и легендарные ★ ножи и перчатки высочайшей ценности!",
        color = Color(0xFFE4AE39),
        skins = knivesList // Uses the same rare knives
    )

    val budgetCase = CaseDefinition(
        id = "budget",
        nameRu = "Кейс «Призывник»",
        nameEn = "Recruit Case",
        price = 0.80,
        descriptionRu = "Супер дешёвый стартовый кейс — отличные скины по доступной цене.",
        color = Color(0xFF4B69FF),
        skins = listOf(
            CaseSkinTemplate("AK-47", "AK-47", "Redline", "Красная линия", "Rifle", SkinRarity.CLASSIFIED, 80.0),
            CaseSkinTemplate("USP-S", "USP-S", "Cortex", "Извилины", "Pistol", SkinRarity.CLASSIFIED, 18.0),
            CaseSkinTemplate("Glock-18", "Glock-18", "Water Elemental", "Водяной элементаль", "Pistol", SkinRarity.CLASSIFIED, 22.0),
            CaseSkinTemplate("P250", "P250", "Asiimov", "Азимов", "Pistol", SkinRarity.CLASSIFIED, 25.0),
            CaseSkinTemplate("M4A1-S", "M4A1-S", "Nitro", "Нитро", "Rifle", SkinRarity.RESTRICTED, 10.0),
            CaseSkinTemplate("AWP", "AWP", "Atheris", "Древесная гадюка", "Sniper", SkinRarity.RESTRICTED, 12.0),
            CaseSkinTemplate("Desert Eagle", "Desert Eagle", "Light Rail", "Облегченная рельса", "Pistol", SkinRarity.RESTRICTED, 9.0),
            CaseSkinTemplate("AK-47", "AK-47", "Uncharted", "Затерянная земля", "Rifle", SkinRarity.MIL_SPEC, 3.5),
            CaseSkinTemplate("USP-S", "USP-S", "Flashback", "Вспышка", "Pistol", SkinRarity.MIL_SPEC, 2.5),
            CaseSkinTemplate("Ump-45", "UMP-45", "Exposure", "Облучение", "SMG", SkinRarity.MIL_SPEC, 1.2),
            CaseSkinTemplate("Glock-18", "Glock-18", "Warhawk", "Военный ястреб", "Pistol", SkinRarity.MIL_SPEC, 1.0),
            CaseSkinTemplate("M249", "M249", "Impact Drill", "Ударная дрель", "Machinegun", SkinRarity.CONSUMER, 0.40),
            CaseSkinTemplate("XM1014", "XM1014", "Blue Spruce", "Голубая ель", "Shotgun", SkinRarity.CONSUMER, 0.35),
            CaseSkinTemplate("Tec-9", "Tec-9", "Urban DDPAT", "Городской камуфляж", "Pistol", SkinRarity.CONSUMER, 0.30)
        )
    )

    val list = listOf(budgetCase, nostagiaCase, animeCase, knifeCase)

    // Selects skin weighted based on official probabilities
    fun getRandomSkinFromCase(caseDef: CaseDefinition): InventoryItem {
        // If it is knifeCase, every item is Special Rare
        if (caseDef.id == "knives_only") {
            val randomKnife = knivesList.random()
            return randomKnife.generateItem()
        }

        val rd = Math.random() * 100.0
        // Weight probabilities:
        // Special: 0.6%
        // Covert: 2.4%
        // Classified: 6.0%
        // Restricted: 16.0%
        // Mil-Spec: 30.0%
        // Consumer: 45.0%
        val selectedRarity = when {
            rd <= 0.6 -> SkinRarity.SPECIAL
            rd <= 3.0 -> SkinRarity.COVERT
            rd <= 9.0 -> SkinRarity.CLASSIFIED
            rd <= 25.0 -> SkinRarity.RESTRICTED
            rd <= 55.0 -> SkinRarity.MIL_SPEC
            else -> SkinRarity.CONSUMER
        }

        // Special Rare items are knives and globally shared
        if (selectedRarity == SkinRarity.SPECIAL) {
            return knivesList.random().generateItem()
        }

        // Filter skins in case that match selectedRarity. If none, grab whatever matches closest or random.
        var matchedSkins = caseDef.skins.filter { it.rarity == selectedRarity }
        if (matchedSkins.isEmpty()) {
            // Find any matching, degrade or upgrade
            matchedSkins = caseDef.skins.filter { it.rarity == SkinRarity.MIL_SPEC }
        }
        if (matchedSkins.isEmpty()) {
            matchedSkins = caseDef.skins
        }

        return matchedSkins.random().generateItem()
    }
}

package com.example.data

import com.example.model.CostumeItem
import com.example.model.CostumePricing

/**
 * Developer-controlled central costume catalog (equivalent to src/data/costumes.ts).
 * Uses lowercase filenames with `?v=3` CDN cache-buster on jsDelivr and automatic
 * `raw.githubusercontent.com` fallback if jsDelivr returns an error (e.g. >20 MB 403 or CDN hiccup).
 */
object CostumeCatalog {
    const val DEFAULT_COSTUME_ID = "uniform"

    private const val JSDELIVR_BASE =
        "https://cdn.jsdelivr.net/gh/NoCryLegionary/Kotobi@main/app/src/main/assets/models"
    private const val RAW_GITHUB_BASE =
        "https://raw.githubusercontent.com/NoCryLegionary/Kotobi/main/app/src/main/assets/models"

    val costumes: List<CostumeItem> = listOf(
        CostumeItem(
            id = "uniform",
            nameTr = "Günlük Üniforma",
            nameJp = "制服",
            descriptionTr = "Klasik Japon okul üniforması, sıcak kiremit kurdele ve sade günlük stil.",
            modelUrl = "$JSDELIVR_BASE/uniform.vrm?v=3",
            fallbackModelUrl = "$RAW_GITHUB_BASE/uniform.vrm",
            pricing = CostumePricing.Free,
            tagTr = "Ücretsiz",
            accentLabelJp = "日常"
        ),
        CostumeItem(
            id = "sailor",
            nameTr = "Denizci Üniforması",
            nameJp = "セーラー服",
            descriptionTr = "Klasik Japon denizci yakalı Sailor üniforması, zarif fiyonk ve canlı okul stili.",
            modelUrl = "$JSDELIVR_BASE/sailor.vrm?v=3",
            fallbackModelUrl = "$RAW_GITHUB_BASE/sailor.vrm",
            pricing = CostumePricing.SakuraCoins(amount = 150),
            tagTr = "Sailor",
            accentLabelJp = "制服"
        ),
        CostumeItem(
            id = "kimono",
            nameTr = "Geleneksel Kimono",
            nameJp = "着物",
            descriptionTr = "Sakura tonlarında zarif geleneksel kimono, obi kuşağı ve geleneksel Japon estetiği.",
            modelUrl = "$JSDELIVR_BASE/kimono.vrm?v=3",
            fallbackModelUrl = "$RAW_GITHUB_BASE/kimono.vrm",
            pricing = CostumePricing.SakuraCoins(amount = 200),
            tagTr = "Geleneksel",
            accentLabelJp = "和装"
        ),
        CostumeItem(
            id = "gacha",
            nameTr = "Özel Gacha Kostümü",
            nameJp = "特別衣装",
            descriptionTr = "Sınırlı üretim özel koleksiyon VRM kostümü, detaylı aksesuarlar ve benzersiz sahne görünümü.",
            modelUrl = "$JSDELIVR_BASE/gacha.vrm?v=3",
            fallbackModelUrl = "$RAW_GITHUB_BASE/gacha.vrm",
            pricing = CostumePricing.Premium(
                productId = "kotobi_costume_gacha_special",
                displayPriceTr = "₺79,99"
            ),
            tagTr = "Premium",
            accentLabelJp = "特別"
        )
    )

    fun byId(id: String?): CostumeItem =
        costumes.firstOrNull { it.id == id } ?: costumes.first()
}

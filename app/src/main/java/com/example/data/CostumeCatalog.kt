package com.example.data

import com.example.model.CostumeItem
import com.example.model.CostumePricing

/**
 * Developer-controlled central costume catalog (equivalent to src/data/costumes.ts).
 * Every costume loads strictly from a fixed remote VRM 1.0 modelUrl; users cannot upload external VRM files.
 */
object CostumeCatalog {
    const val DEFAULT_COSTUME_ID = "uniform"

    val costumes: List<CostumeItem> = listOf(
        CostumeItem(
            id = "uniform",
            nameTr = "Günlük Üniforma",
            nameJp = "制服",
            descriptionTr = "Klasik Japon okul üniforması, sıcak kiremit kurdele ve sade günlük stil.",
            modelUrl = "https://cdn.jsdelivr.net/gh/NoCryLegionary/Kotobi@main/app/src/main/assets/models/uniform.vrm",
            pricing = CostumePricing.Free,
            tagTr = "Ücretsiz",
            accentLabelJp = "日常"
        ),
        CostumeItem(
            id = "sailor",
            nameTr = "Denizci Üniforması",
            nameJp = "セーラー服",
            descriptionTr = "Klasik Japon denizci yakalı Sailor üniforması, zarif fiyonk ve canlı okul stili.",
            modelUrl = "https://cdn.jsdelivr.net/gh/NoCryLegionary/Kotobi@main/app/src/main/assets/models/sailor.vrm",
            pricing = CostumePricing.SakuraCoins(amount = 150),
            tagTr = "Sailor",
            accentLabelJp = "制服"
        ),
        CostumeItem(
            id = "kimono",
            nameTr = "Geleneksel Kimono",
            nameJp = "着物",
            descriptionTr = "Sakura tonlarında zarif geleneksel kimono, obi kuşağı ve geleneksel Japon estetiği.",
            modelUrl = "https://cdn.jsdelivr.net/gh/NoCryLegionary/Kotobi@main/app/src/main/assets/models/kimono.vrm",
            pricing = CostumePricing.SakuraCoins(amount = 200),
            tagTr = "Geleneksel",
            accentLabelJp = "和装"
        ),
        CostumeItem(
            id = "gacha",
            nameTr = "Özel Gacha Kostümü",
            nameJp = "特別衣装",
            descriptionTr = "Sınırlı üretim özel koleksiyon VRM kostümü, detaylı aksesuarlar ve benzersiz sahne görünümü.",
            modelUrl = "https://cdn.jsdelivr.net/gh/NoCryLegionary/Kotobi@main/app/src/main/assets/models/gacha.vrm",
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

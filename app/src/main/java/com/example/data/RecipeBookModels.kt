package com.example.data

enum class RecipeBrandId(val displayName: String, val tagline: String) {
    VITAL_BOX("Vital Box", "Ensaladas Frescas & Saludables"),
    BOX_BURGUER("Box Burguer", "Calidad y Sabor"),
    KITCHEN_BOX("Kitchen Box", "Comida Ejecutiva • Delivery"),
    PASTA_MIA("Pasta Mía", "Simple, Fresca, Deliciosa"),
    WINGS_BOX("Wings Box", "Recetario Estándar");
}

enum class IngredientGroup(val label: String) {
    BASE("Base"),
    PROTEINA("Proteína"),
    QUESO("Quesos"),
    VEGETALES("Vegetales y Toppings"),
    ADEREZO("Aderezos y Salsas"),
    GUARNICION("Guarnición y Empaque");
}

data class RecipeDish(
    val id: String,
    val category: String,
    val name: String,
    val description: String,
    val ref: String = "",
    val callout: String? = null,
    val groups: Map<IngredientGroup, List<String>> = emptyMap()
) {
    fun searchableText(): String =
        "$name $category $description ${callout.orEmpty()} ${groups.values.flatten().joinToString(" ")}".lowercase()
}

data class BrandRecipeBook(
    val brand: RecipeBrandId,
    val title: String,
    val subtitle: String,
    val generalRules: List<String>,
    val extraBannerTitle: String? = null,
    val extraBannerText: String? = null,
    val dishes: List<RecipeDish>
) {
    val categories: List<String> = dishes.map { it.category }.distinct()
}

object OfficialRecipeCatalog {
    val allBooks: List<BrandRecipeBook> by lazy {
        listOf(
            RecipesVitalAndBox.vitalBox,
            RecipesVitalAndBox.boxBurguer,
            RecipesKitchenPastaWings.kitchenBox,
            RecipesKitchenPastaWings.pastaMia,
            RecipesKitchenPastaWings.wingsBox
        )
    }

    fun bookFor(brand: RecipeBrandId): BrandRecipeBook =
        allBooks.first { it.brand == brand }
}

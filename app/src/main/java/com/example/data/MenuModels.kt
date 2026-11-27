package com.example.data

data class MenuVariant(
    val label: String,
    val price: Int
)

data class MenuItem(
    val id: String,
    val category: String,
    val name: String,
    val price: Int,
    val desc: String = "",
    val bestseller: Boolean = false,
    val variants: List<MenuVariant> = emptyList(),
    val flavors: List<String> = emptyList(),
    val hasSugarOptions: Boolean = false
) {
    val requiresCustomization: Boolean
        get() = variants.isNotEmpty() || flavors.isNotEmpty() || hasSugarOptions

    val priceRangeLabel: String
        get() = if (variants.isNotEmpty()) {
            "₱${variants.first().price} – ₱${variants.last().price}"
        } else {
            "₱$price"
        }
}

data class CartItem(
    val cartId: Long,
    val menuItemId: String,
    val name: String,
    val unitPrice: Int,
    val qty: Int,
    val details: String
) {
    val lineTotal: Int get() = unitPrice * qty
}

enum class OrderMode(val wireValue: String, val displayLabel: String) {
    DINE_IN("dinein", "Dine-in"),
    PICKUP("pickup", "Pick-up"),
    DELIVERY("delivery", "Delivery");

    fun cashPaymentLabel(): String = when (this) {
        DINE_IN -> "Pay at Table"
        PICKUP -> "Pay at Counter"
        DELIVERY -> "Cash (COD)"
    }
}

enum class PickupScheduleType {
    ASAP,
    SCHEDULED
}

enum class PaymentMethod(val label: String) {
    GCASH("GCash"),
    MAYA("Maya"),
    CASH("Cash")
}

enum class SeatingArea(val label: String) {
    ANY("Any Available"),
    INDOOR("Indoor Cafe (AC)"),
    AL_FRESCO("Al Fresco / Grill Area")
}

object MenuCatalog {
    const val FB_PAGE_USERNAME = "laluna.cmg"
    const val FB_PAGE_URL = "https://www.facebook.com/laluna.cmg"
    const val MESSENGER_BASE_URL = "https://m.me/laluna.cmg"
    const val STAMPEE_PUBLIC_SIGNUP_URL = "https://stampee.co/la-luna-grill-cafe/join/custom-1789519916201"
    const val DELIVERY_FEE = 50
    const val FREE_DELIVERY_THRESHOLD = 500
    const val POINTS_FOR_FREE_DRINK = 10

    val drinkCategories: Set<String> = setOf(
        "Coffee",
        "Frappe",
        "Fruit Shakes",
        "Milktea"
    )

    val categories: List<String> = listOf(
        "All",
        "★ Bestsellers",
        "Snacks",
        "Pasta",
        "Mains",
        "Rice Meals",
        "Coffee",
        "Frappe",
        "Fruit Shakes",
        "Milktea",
        "Dessert"
    )

    val sugarLevels: List<String> = listOf("25%", "50%", "75%", "100%")

    fun calculateCartLoyaltyPoints(cart: List<CartItem>): Int {
        if (cart.isEmpty()) return 0
        val drinkQty = cart.sumOf { cartItem ->
            val menuItem = items.firstOrNull { it.id == cartItem.menuItemId }
            if (menuItem != null && menuItem.category in drinkCategories) cartItem.qty else 0
        }
        return maxOf(1, drinkQty).coerceAtMost(10)
    }

    val items: List<MenuItem> = listOf(
        // Snacks
        MenuItem("sn1", "Snacks", "French Fries", 120, "Crispy golden salted fries."),
        MenuItem("sn2", "Snacks", "Tokyo Fries", 150, "Crispy fries topped with Japanese mayo, nori & savory glaze."),
        MenuItem("sn3", "Snacks", "Loaded Nachos", 170, "Tortilla chips smothered in cheese sauce, beef & salsa."),
        MenuItem("sn4", "Snacks", "Cheesy Hotdog", 160, "Grilled sausage in a soft bun loaded with melted cheese."),
        MenuItem("sn5", "Snacks", "Chili Con Hotdog", 170, "Topped with hearty beef chili con carne and cheese."),
        MenuItem("sn6", "Snacks", "Cheese Burger (w/ Fries)", 180, "Juicy grilled beef patty, cheddar cheese, served with fries."),
        MenuItem("sn7", "Snacks", "Bacon Burger (w/ Fries)", 240, "Our signature beef patty stacked with crispy bacon, cheese & fries.", bestseller = true),

        // Pasta
        MenuItem("pa1", "Pasta", "Carbonara", 190, "Rich creamy bacon pasta with parmesan & toasted garlic bread.", bestseller = true),
        MenuItem("pa2", "Pasta", "Seafood Marinara", 195, "Tangy tomato marinara tossed with mixed seafood & herbs."),
        MenuItem("pa3", "Pasta", "Sausage Pesto", 240, "Aromatic basil pesto pasta topped with savory grilled sausage."),

        // Mains
        MenuItem("ma1", "Mains", "Sisig Platter", 250, "Sizzling crispy pork sisig topped with egg & calamansi. Great for sharing!", bestseller = true),
        MenuItem("ma2", "Mains", "Shanghai Platter", 150, "Crispy golden lumpia shanghai served with sweet chili dip."),
        MenuItem(
            id = "ma3",
            category = "Mains",
            name = "Chicken Wings",
            price = 220,
            desc = "Crispy glazed wings. Choose 6 pcs (1 flavor) or 12 pcs (up to 2 flavors).",
            variants = listOf(MenuVariant("6 pcs", 220), MenuVariant("12 pcs", 320)),
            flavors = listOf("Honey Butter", "Soy Garlic", "Buffalo")
        ),

        // Rice Meals
        MenuItem("rm1", "Rice Meals", "R1 Grilled Quarter Leg", 160, "Flame-grilled quarter chicken leg served with 2 cups of rice."),
        MenuItem("rm2", "Rice Meals", "R2 Grilled Quarter Wing", 180, "Flame-grilled quarter chicken wing served with 2 cups of rice."),
        MenuItem("rm3", "Rice Meals", "R3 Sisig Rice w/ Egg", 160, "Solo sizzling sisig rice bowl topped with a fried egg."),
        MenuItem("rm4", "Rice Meals", "R4 Salisbury Steak", 180, "Savory beef patty in rich mushroom gravy served with rice."),

        // Coffee
        MenuItem("cf1", "Coffee", "Americano", 100, variants = listOf(MenuVariant("Hot", 100), MenuVariant("Iced", 110))),
        MenuItem("cf2", "Coffee", "Cappuccino", 130, variants = listOf(MenuVariant("Hot", 130), MenuVariant("Iced", 140))),
        MenuItem("cf3", "Coffee", "Cafe Latte", 130, variants = listOf(MenuVariant("Hot", 130), MenuVariant("Iced", 140))),
        MenuItem("cf4", "Coffee", "Spanish Latte", 135, "Sweet, creamy condensed milk latte.", bestseller = true, variants = listOf(MenuVariant("Hot", 135), MenuVariant("Iced", 145))),
        MenuItem("cf5", "Coffee", "Hazelnut Latte", 135, variants = listOf(MenuVariant("Hot", 135), MenuVariant("Iced", 145))),
        MenuItem("cf6", "Coffee", "Caramel Latte", 135, variants = listOf(MenuVariant("Hot", 135), MenuVariant("Iced", 145))),
        MenuItem("cf7", "Coffee", "Salted Caramel", 135, variants = listOf(MenuVariant("Hot", 135), MenuVariant("Iced", 145))),
        MenuItem("cf8", "Coffee", "Caramel Macchiato", 140, variants = listOf(MenuVariant("Hot", 140), MenuVariant("Iced", 145))),
        MenuItem("cf9", "Coffee", "Mocha", 145, bestseller = true, variants = listOf(MenuVariant("Hot", 145), MenuVariant("Iced", 155))),
        MenuItem("cf10", "Coffee", "White Mocha", 145, variants = listOf(MenuVariant("Hot", 145), MenuVariant("Iced", 155))),

        // Frappe
        MenuItem("fr1", "Frappe", "Biscoff Frappe", 170, "Ice-blended creamy Lotus Biscoff indulgence.", bestseller = true),
        MenuItem("fr2", "Frappe", "Nutella Frappe", 165, "Rich chocolate hazelnut ice-blended frappe."),
        MenuItem("fr3", "Frappe", "Caramel Frappe", 160, "Smooth caramel ice-blended drink topped with drizzle."),
        MenuItem("fr4", "Frappe", "Mocha Frappe", 150, "Classic espresso and chocolate ice blend."),
        MenuItem("fr5", "Frappe", "White Mocha Frappe", 150, "Sweet white chocolate espresso ice blend."),

        // Fruit Shakes
        MenuItem("fs1", "Fruit Shakes", "Mango Shake", 120, "Fresh ripe Philippine mango blended to perfection.", bestseller = true),
        MenuItem("fs2", "Fruit Shakes", "Avocado Shake", 120, "Creamy seasonal avocado shake."),
        MenuItem("fs3", "Fruit Shakes", "Buko Pandan Shake", 120, "Refreshing young coconut & pandan flavor."),

        // Milktea
        MenuItem("mt1", "Milktea", "Taro Milktea", 79, bestseller = true, variants = listOf(MenuVariant("16oz", 79), MenuVariant("22oz", 89)), hasSugarOptions = true),
        MenuItem("mt2", "Milktea", "Okinawa Milktea", 79, variants = listOf(MenuVariant("16oz", 79), MenuVariant("22oz", 89)), hasSugarOptions = true),
        MenuItem("mt3", "Milktea", "Wintermelon Milktea", 79, variants = listOf(MenuVariant("16oz", 79), MenuVariant("22oz", 89)), hasSugarOptions = true),
        MenuItem("mt4", "Milktea", "Chocolate Milktea", 85, variants = listOf(MenuVariant("16oz", 85), MenuVariant("22oz", 95)), hasSugarOptions = true),
        MenuItem("mt5", "Milktea", "Cookies & Cream Milktea", 85, variants = listOf(MenuVariant("16oz", 85), MenuVariant("22oz", 95)), hasSugarOptions = true),

        // Dessert
        MenuItem("ds1", "Dessert", "Banana Con Yelo", 100, "Sweetened saba bananas, shaved ice & creamy milk."),
        MenuItem("ds2", "Dessert", "Halo-Halo", 120, "Classic Filipino shaved ice dessert with mixed sweet toppings.", bestseller = true)
    )
}

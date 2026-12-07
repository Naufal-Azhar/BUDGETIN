package com.myduit.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIcon(name: String, type: String): ImageVector {
    val n = name.lowercase()
    return when {
        n.contains("gaji") -> Icons.Filled.Payments
        n.contains("bonus") -> Icons.Filled.CardGiftcard
        n.contains("freelance") -> Icons.Filled.Work
        n.contains("investasi") -> Icons.AutoMirrored.Filled.TrendingUp
        n.contains("hadiah") -> Icons.Filled.Redeem
        n.contains("makan") -> Icons.Filled.Restaurant
        n.contains("transport") -> Icons.Filled.DirectionsCar
        n.contains("tagihan") -> Icons.AutoMirrored.Filled.ReceiptLong
        n.contains("belanja") -> Icons.Filled.ShoppingBag
        n.contains("hiburan") -> Icons.Filled.Movie
        n.contains("sehat") -> Icons.Filled.MedicalServices
        n.contains("didik") || n.contains("pendidikan") -> Icons.Filled.School
        n.contains("darurat") -> Icons.Filled.Shield
        type == "income" -> Icons.Filled.AccountBalanceWallet
        else -> Icons.Filled.Category
    }
}

fun goalIcon(title: String): ImageVector {
    val n = title.lowercase()
    return when {
        n.contains("hp") || n.contains("phone") -> Icons.Filled.PhoneAndroid
        n.contains("sepatu") || n.contains("lari") -> Icons.AutoMirrored.Filled.DirectionsRun
        n.contains("laptop") || n.contains("komputer") -> Icons.Filled.LaptopMac
        n.contains("motor") -> Icons.Filled.TwoWheeler
        n.contains("mobil") -> Icons.Filled.DirectionsCar
        n.contains("rumah") || n.contains("kpr") -> Icons.Filled.Home
        n.contains("liburan") || n.contains("travel") -> Icons.Filled.Flight
        n.contains("nikah") || n.contains("wedding") -> Icons.Filled.Favorite
        n.contains("pendidikan") || n.contains("kuliah") -> Icons.Filled.School
        n.contains("gadget") || n.contains("audio") -> Icons.Filled.Headphones
        n.contains("kamera") -> Icons.Filled.CameraAlt
        n.contains("darurat") -> Icons.Filled.Shield
        else -> Icons.Filled.Flag
    }
}

fun chartColor(index: Int): Color {
    val safe = index and Int.MAX_VALUE
    return ChartColors[safe % ChartColors.size]
}

fun walletIcon(type: String): ImageVector = when (type) {
    "bank" -> Icons.Filled.AccountBalance
    "ewallet" -> Icons.Filled.Smartphone
    "savings" -> Icons.Filled.Savings
    else -> Icons.Filled.AccountBalanceWallet
}

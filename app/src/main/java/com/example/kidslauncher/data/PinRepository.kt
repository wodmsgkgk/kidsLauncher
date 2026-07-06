package com.example.kidslauncher.data

import android.content.Context
import com.example.kidslauncher.security.PinManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PinRepository(context: Context) {
    private val pinManager = PinManager(context.applicationContext)

    fun isPinSet(): Boolean {
        return pinManager.isPinSet()
    }

    suspend fun setPin(pin: String) = withContext(Dispatchers.IO) {
        pinManager.setPin(pin)
    }

    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        pinManager.verifyPin(pin)
    }

    suspend fun changePin(currentPin: String, newPin: String): Boolean = withContext(Dispatchers.IO) {
        pinManager.changePin(currentPin, newPin)
    }
}

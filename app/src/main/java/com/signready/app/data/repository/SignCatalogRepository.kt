package com.signready.app.data.repository

import android.content.Context
import com.signready.app.data.model.SignItem
import org.json.JSONObject

/**
 * Loads the fixed 12-sign practice vocabulary from assets/signs.json.
 * Note: All signs and coaching tips must be validated by a certified ISL instructor
 * before production use.
 */
class SignCatalogRepository(private val context: Context) {

    val signs: List<SignItem> by lazy { loadSignsFromAssets() }

    fun getSignById(id: String): SignItem? = signs.firstOrNull { it.id == id }

    fun getNextSign(currentId: String): SignItem {
        if (signs.isEmpty()) error("Sign catalog is empty")
        val index = signs.indexOfFirst { it.id == currentId }
        return if (index == -1) signs.first() else signs[(index + 1) % signs.size]
    }

    private fun loadSignsFromAssets(): List<SignItem> {
        val raw = context.assets.open("signs.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val array = root.getJSONArray("signs")
        return List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            SignItem(
                id = obj.getString("id"),
                displayName = obj.getString("displayName"),
                description = obj.getString("description"),
                correctiveTip = obj.getString("correctiveTip"),
                isDynamic = obj.getBoolean("isDynamic"),
                requiresTwoHands = obj.optBoolean("requiresTwoHands", false)
            )
        }
    }
}

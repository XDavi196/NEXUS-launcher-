package com.nexus.launcher

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

/** Guarda as chaves do usuário cifradas com o Android Keystore. */
class Secrets(context: Context) {
    private val prefs = context.getSharedPreferences("secrets", Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("nexus", null) as SecretKey?)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder("nexus",
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return generator.generateKey()
    }

    fun put(name: String, value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val data = cipher.iv + cipher.doFinal(value.trim().toByteArray())
        prefs.edit().putString(name, Base64.encodeToString(data, Base64.NO_WRAP)).apply()
    }

    fun get(name: String): String = runCatching {
        val data = Base64.decode(prefs.getString(name, null)!!, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data, 0, 12))
        String(cipher.doFinal(data, 12, data.size - 12))
    }.getOrDefault("")
}

private fun download(url: String, token: String? = null): ByteArray {
    val connection = URL(url).openConnection() as HttpsURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 15_000
    if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
    try {
        check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
        return connection.inputStream.use { it.readBytes() }
    } finally {
        connection.disconnect()
    }
}

fun coverFile(context: Context, game: String) = File(context.filesDir, "cover_${game.hashCode()}")

/** SteamGridDB: procura o jogo pelo nome e salva uma capa quadrada. */
fun fetchCover(context: Context, game: String, apiKey: String): String {
    val base = "https://www.steamgriddb.com/api/v2"
    val name = game.substringBeforeLast('.').replace(Regex("\\(.*?\\)|\\[.*?]"), "").trim()
    val found = JSONObject(String(download("$base/search/autocomplete/${Uri.encode(name)}", apiKey))).getJSONArray("data")
    if (found.length() == 0) return "Jogo não encontrado no SteamGridDB"
    val id = found.getJSONObject(0).getInt("id")
    val grids = JSONObject(String(download("$base/grids/game/$id?dimensions=512x512,1024x1024", apiKey))).getJSONArray("data")
    if (grids.length() == 0) return "Sem capa quadrada para esse jogo"
    coverFile(context, game).writeBytes(download(grids.getJSONObject(0).getString("thumb")))
    return "Capa salva"
}

/** RetroAchievements: pontos do usuário pela Web API. */
fun fetchPoints(user: String, apiKey: String): String {
    val url = "https://retroachievements.org/API/API_GetUserPoints.php?u=${Uri.encode(user)}&y=${Uri.encode(apiKey)}"
    val json = JSONObject(String(download(url)))
    return "$user: ${json.getInt("Points")} pontos hardcore, ${json.getInt("SoftcorePoints")} softcore"
}

private val romTypes = setOf("nes", "sfc", "smc", "gb", "gbc", "gba", "nds", "3ds", "n64", "z64",
    "iso", "chd", "cso", "pbp", "md", "gen", "sms", "gg", "rvz", "wbfs", "nsp", "xci", "zip", "7z")

/** Lista as ROMs da pasta escolhida (sem subpastas). */
fun listRoms(context: Context, folder: String): List<String> = runCatching {
    val tree = Uri.parse(folder)
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val names = mutableListOf<String>()
    context.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
        ?.use { while (it.moveToNext()) names.add(it.getString(0)) }
    names.filter { it.substringAfterLast('.', "").lowercase() in romTypes }.sorted()
}.getOrDefault(emptyList())

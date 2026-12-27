package com.nexus.launcher

/** Contrato interno da loja. Os modelos da API entram quando a documentação chegar. */
sealed interface ShopState {
    data object NotConfigured : ShopState
}

interface ShopRepository {
    fun state(): ShopState
}

/** Sem API documentada: não faz rede e não inventa catálogo. */
class UnconfiguredShopRepository : ShopRepository {
    override fun state(): ShopState = ShopState.NotConfigured
}

fun ShopState.message(): String = when (this) {
    ShopState.NotConfigured -> "A NEX Shop ainda não está configurada."
}

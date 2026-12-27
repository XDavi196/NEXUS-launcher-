# NEXUS launcher

Base Android (Kotlin + Compose) com três modos: XMB, OS Vita e Normal.

- Build: o workflow `.github/workflows/android.yml` gera o APK de debug (aba Actions, artefato `nexus-debug`).
- NEX Shop: `Shop.kt` é a camada única usada pelos três modos. Ainda sem API, sem rede e sem dados fictícios.
- Falta: biblioteca de jogos, API da loja, testes, versão para Windows.

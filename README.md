# NEXUS Launcher

Um frontend de emulação para Android, com visual inspirado nos consoles portáteis. A ideia é reunir seus jogos em um só lugar.

> **Status: começo do projeto.** A interface existe, mas o app ainda não lista nem abre jogos.

## Os três modos

| Modo | Inspiração | Como é hoje |
|---|---|---|
| **XMB** | PSP | Seções no topo e onda animada |
| **OS Vita** | PS Vita | Dock redondo e blocos circulares |
| **Normal** | ZNeko e iiSU | Grade de blocos e dock embaixo |

Troque em **Ajustes → Modo de interface**. O app lembra a sua escolha.

## Como funciona

- Três seções: **Jogos**, **NEX Shop** e **Ajustes**.
- Toque nos ícones ou use **L1/R1** no controle. O item em foco cresce e ganha borda.
- A barra de status mostra hora, data e bateria.
- A NEX Shop (`Shop.kt`) ainda não tem API: só avisa que não está configurada.

## Como gerar o APK

Abra **Actions → APK**, entre na execução mais recente e baixe **nexus-debug** em **Artifacts**. Requer Android 8.0 ou superior.

## Próximos passos

- [ ] Biblioteca de jogos e abertura nos emuladores
- [ ] Cartuchos 3D no XMB
- [ ] API da NEX Shop
- [ ] Testes automatizados
- [ ] Versão para Windows

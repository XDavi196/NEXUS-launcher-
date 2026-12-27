# NEXUS Launcher

Um frontend de emulação para Android, com visual inspirado nos consoles portáteis. A ideia é reunir seus jogos em um só lugar e navegar por eles no estilo que você preferir.

> **Status: começo do projeto.** A navegação e os três modos estão no código, mas o app ainda não lista nem abre jogos.

## Para que serve

Quando estiver completo, o NEXUS será a tela inicial dos seus jogos emulados: biblioteca, navegação por toque ou controle e a loja NEX Shop.

## Os três modos

| Modo | Inspiração | Como é hoje |
|---|---|---|
| **XMB** | PSP | Categorias na horizontal, conteúdo abaixo |
| **OS Vita** | PS Vita | Seções em bolhas |
| **Normal** | ZNeko e iiSU | Menu lateral e painel |

Troque em **Ajustes → Modo de interface**. O app lembra a sua escolha.

## Como funciona

- O app tem três seções: **Jogos**, **NEX Shop** e **Ajustes**.
- Os três modos mostram o mesmo conteúdo; só muda a apresentação.
- Os botões são do Compose, clicáveis por toque e com borda de destaque no foco (teclado ou gamepad).
- A NEX Shop tem uma camada única (`Shop.kt`). Como a API ainda não foi documentada, ela só avisa que não está configurada: não acessa a rede nem mostra itens falsos.

## Estrutura

```
app/src/main/java/com/nexus/launcher/
  MainActivity.kt   interface e os três modos
  Shop.kt           camada da NEX Shop
.github/workflows/
  android.yml       gera o APK
```

## Como gerar e instalar o APK

1. Abra a aba **Actions** do repositório.
2. Entre na execução mais recente do workflow **APK**.
3. Se ela terminou com sucesso, baixe **nexus-debug** em **Artifacts**.
4. Extraia o zip e instale o APK (o Android vai pedir permissão para instalar).

Requer Android 8.0 ou superior. É um APK de debug, só para testes.

## Próximos passos

- [ ] Biblioteca de jogos e abertura nos emuladores
- [ ] Visual próprio de cada modo, com cartuchos 3D no XMB
- [ ] Integração com a API da NEX Shop
- [ ] Testes automatizados
- [ ] Versão para Windows

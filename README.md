# Cafeteria

Aplicativo Android de pedidos para uma cafeteria, feito como projeto da AV2 da disciplina **Códigos de Alta Performance**.

## Integrantes

Trabalho em grupo:

| Nome | Matrícula |
| --- | --- |
| Carlos Henrique Costa dos Reis Filho | 56054274 |
| Francisco Miguel Peixoto Albuquerque | 56054509 |
| Gustavo Chaves Sampaio | 56054304 |
| Maria Luane Silva de Oliveira | 56054637 |

O atendente monta o pedido a partir do cardápio, informa o cliente (retirada no balcão ou entrega com busca de endereço pelo CEP) e o pedido fica salvo no histórico do aparelho.

| Cardápio | Carrinho | Pedidos | Novo produto | Créditos |
| --- | --- | --- | --- | --- |
| ![Cardápio](docs/telas/cardapio.png) | ![Carrinho](docs/telas/carrinho.png) | ![Pedidos](docs/telas/pedidos.png) | ![Novo produto](docs/telas/novo_produto.png) | ![Créditos](docs/telas/creditos.png) |

## Funcionalidades

- **Cardápio**: lista de produtos salva no SQLite, com filtro por categoria e busca por nome (ignora acento e maiúscula).
- **Carrinho**: adicionar, aumentar, diminuir e remover itens, com total atualizado na hora.
- **Pedido**: retirada no balcão ou entrega. Na entrega, ao digitar o CEP o endereço é preenchido pela API [ViaCEP](https://viacep.com.br).
- **Histórico de pedidos**: lista dos pedidos com itens, total, data e resumo de vendas. É possível excluir um pedido.
- **Cadastro de produto**: tela para incluir produto novo no cardápio (e excluir pelo menu do card).
- **Validações**: nome vazio, CEP incompleto, endereço sem rua/número, preço inválido ou zerado, carrinho vazio. Nenhuma delas fecha o app; o campo fica destacado com a mensagem do erro.
- **Créditos**: tela com os nomes e as matrículas dos integrantes do grupo, aberta pelo ícone de informação na barra superior.
- Funciona sem internet: se a ViaCEP não responder, o app avisa e deixa preencher o endereço manualmente.

## Como executar

Requisitos:

- Android Studio Narwhal 3 (2025.1.3) ou mais novo
- JDK 17 ou superior (o JDK que já vem no Android Studio serve)
- Celular ou emulador com Android 8.0 (API 26) ou superior

Passos:

1. Clonar o repositório:
   ```bash
   git clone https://github.com/Gustavoch085/trabalho-david-cafeteiria.git
   ```
2. No Android Studio: **File > Open** e escolher a pasta do projeto.
3. Esperar o Gradle Sync terminar (na primeira vez ele baixa as dependências).
4. Conectar o celular por USB com a **Depuração USB** ativada (ou abrir um emulador) e clicar em **Run ▶**.

Pela linha de comando também funciona:

```bash
./gradlew installDebug        # compila e instala no aparelho conectado
./gradlew testDebugUnitTest   # roda os testes unitários
```

## Arquitetura

O projeto segue MVVM com repositórios. A tela só desenha o estado e repassa os cliques; a regra de negócio fica no ViewModel e o acesso a dados fica isolado na camada `data`.

```
Tela (Compose)  ->  ViewModel  ->  Repository  ->  DAO (SQLite) / API (ViaCEP)
```

```
app/src/main/java/br/com/cafeteria/
├── MainActivity.kt              só hospeda a interface
├── CafeteriaApplication.kt      cria os repositórios (injeção de dependência manual)
├── domain/
│   ├── model/                   Produto, ItemCarrinho, Pedido, Endereco
│   └── Validador.kt             regras de validação dos formulários
├── data/
│   ├── local/                   SQLite: CafeteriaDbHelper (DDL), ProdutoDao e PedidoDao (DML)
│   ├── remote/                  ViaCepApi (HTTP + JSON)
│   └── repository/              Produto, Pedido, Endereco e Carrinho
├── ui/
│   ├── CafeteriaApp.kt          navegação (barra inferior + NavHost)
│   ├── cardapio/                tela + ViewModel
│   ├── carrinho/                tela + ViewModel
│   ├── pedidos/                 tela + ViewModel
│   ├── produto/                 tela + ViewModel
│   ├── creditos/                tela com os integrantes do grupo
│   ├── componentes/             componentes reutilizados
│   └── theme/                   cores do app
└── util/                        formatação de moeda e texto
```

## Banco de dados (SQLite)

Usei o `SQLiteOpenHelper` direto, sem Room, para o SQL ficar visível no código.

- **DDL** em `data/local/CafeteriaDbHelper.kt`: tabelas `produto`, `pedido` e `item_pedido`, com chave estrangeira (`ON DELETE CASCADE`), `CHECK` de preço e quantidade e índices.
- **DML** em `data/local/ProdutoDao.kt` e `data/local/PedidoDao.kt`: `INSERT`, `SELECT` (com filtro, `JOIN`, `COUNT` e `SUM`) e `DELETE`.

```
produto (id, nome, nome_busca, descricao, categoria, preco_centavos)
pedido (id, cliente, endereco, total_centavos, criado_em)
item_pedido (id, pedido_id -> pedido, produto_id -> produto, nome_produto, quantidade, preco_unitario_centavos)
```

Na primeira abertura o banco já é criado com 14 produtos de exemplo.

## Rede e segundo plano

- `data/remote/ViaCepApi.kt` faz o `GET https://viacep.com.br/ws/{cep}/json/` com `HttpURLConnection` e lê o JSON com `org.json`.
- Toda chamada de rede e de banco roda em coroutine no `Dispatchers.IO` (`withContext`), então a interface nunca fica travada. Enquanto o CEP é consultado aparece um indicador de carregamento no campo.
- Erros de rede (sem internet, timeout, CEP inexistente) viram uma mensagem na tela, sem fechar o app.

## Trechos de alta performance

| O que | Onde | Por quê |
| --- | --- | --- |
| Pedido gravado em uma transação com `SQLiteStatement` compilado | `PedidoDao.inserir` | Um commit só em disco para o pedido e todos os itens, e o SQL do item é compilado uma vez e reaproveitado. Também garante que não fica pedido pela metade. |
| Listagem de pedidos com um único `JOIN` | `PedidoDao.listar` | Evita o problema N+1 (uma consulta de itens para cada pedido). |
| `COUNT` e `SUM` no SQL | `PedidoDao.resumo` | O resumo de vendas é calculado pelo banco, sem carregar os pedidos na memória. |
| Filtro e ordenação no SQL, com índices | `ProdutoDao.listar`, `CafeteriaDbHelper` | O SQLite devolve só o que a tela precisa, usando índice em `categoria`, `criado_em` e `pedido_id`. |
| Write-Ahead Logging | `CafeteriaDbHelper` (`init`) | Leitura e escrita ao mesmo tempo sem uma travar a outra. |
| `debounce` + `mapLatest` na busca | `CardapioViewModel` | Só consulta o banco quando o usuário para de digitar e cancela a consulta antiga se chegar um filtro novo. |
| Cancelamento da consulta de CEP anterior | `CarrinhoViewModel.alterarCep` | Se o CEP muda, a requisição antiga é cancelada e a resposta atrasada não sobrescreve a tela. |
| Cache de CEP em memória (`LruCache`) | `EnderecoRepository` | CEP já consultado não gera outra requisição. |
| `LazyColumn` com `key` | `CardapioScreen`, `CarrinhoScreen`, `PedidosScreen` | Só os itens visíveis são desenhados e o Compose reaproveita os cards quando a lista muda. |
| `collectAsStateWithLifecycle` e `WhileSubscribed` | telas e ViewModels | A coleta dos dados para quando o app vai para segundo plano. |
| Banco aberto sob demanda (`by lazy`) e fora da thread principal | `CafeteriaApplication.kt` | A abertura do app não espera o SQLite. |
| Dinheiro em centavos (`Long`) | `Produto`, `Moeda` | Conta com inteiro é mais rápida e não tem erro de arredondamento do `Double`. |
| R8 com `minifyEnabled` e `shrinkResources` | `app/build.gradle.kts` | O APK de release fica com cerca de 1,3 MB. |

## Dependências

| Dependência | Uso |
| --- | --- |
| Kotlin 2.2 | linguagem |
| Jetpack Compose + Material 3 | interface |
| Navigation Compose | navegação entre as telas |
| Lifecycle (ViewModel e `collectAsStateWithLifecycle`) | estado das telas |
| Kotlin Coroutines | tarefas em segundo plano |
| SQLite (`android.database.sqlite`) | persistência local, já faz parte do Android |
| `HttpURLConnection` + `org.json` | consumo da API REST, já fazem parte do Android |

Somente para os testes: JUnit 4, Robolectric, MockWebServer e kotlinx-coroutines-test.

Versões de build: Android Gradle Plugin 8.13, Gradle 9.1 (wrapper incluso), `compileSdk` 36 e `minSdk` 26. As versões exatas estão em `gradle/libs.versions.toml`.

## Testes

São 38 testes unitários em `app/src/test`, que rodam sem emulador:

- `BancoDeDadosTest`: criação do banco, inserção, listagem, filtro, busca, exclusão em cascata e rollback da transação (SQLite real em memória).
- `ViaCepApiTest`: leitura do JSON, CEP inexistente, erro do servidor, falha de rede e cache (servidor HTTP falso local).
- `CarrinhoViewModelTest`: validações do formulário e gravação do pedido.
- `ValidadorTest` e `MoedaTest`: regras de validação e formatação de valores.

```bash
./gradlew testDebugUnitTest
```

## Uso de inteligência artificial

Este projeto foi desenvolvido com o auxílio de uma ferramenta de inteligência artificial, usada como assistente de programação na escrita do código, dos testes e desta documentação.

A ferramenta não definiu o projeto sozinha. A escolha do tema, os requisitos (tirados da rubrica da disciplina) e as decisões sobre o que entregar vieram do grupo, que responde pelo resultado e apresenta e explica o código na avaliação, em especial os trechos de alta performance listados acima.

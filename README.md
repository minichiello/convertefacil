<div align="center">

<img src="app/src/main/res/drawable-nodpi/brand_logo.png" alt="Logo oficial do ConverteFácil" width="112" />

# ConverteFácil

**Conversor de moedas fiat simples, rápido, elegante e offline para Android.**

Desenvolvido nativamente em **Kotlin** com **Jetpack Compose** e **Material Design 3**, totalmente em **Português do Brasil (`pt-BR`)**.

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Idioma-PT--BR-0A6B52?style=flat-square" alt="PT-BR" />
</p>

<p>
  <a href="https://play.google.com/store/apps/details?id=br.com.convertefacil">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/pt-br_badge_web_generic.png" alt="Disponível no Google Play" height="68" />
  </a>
</p>

<sub>Publicado na Google Play Store em <a href="https://play.google.com/store/apps/details?id=br.com.convertefacil"><code>br.com.convertefacil</code></a> — este repositório reúne o código da versão 2.0 do aplicativo.</sub>

</div>

---

## Sobre o Aplicativo

O **ConverteFácil** foi criado para responder *"Quanto vale X em Y?"* em menos de um segundo — sem anúncios, sem poluição visual e com funcionamento garantido mesmo sem conexão com a internet.

### Principais Recursos

- **Conversão Instantânea e Bidirecional:** Digite na **Origem** ou no **Destino** e acompanhe o resultado em tempo real com precisão financeira usando `BigDecimal`.
- **Foco Exclusivo em Moedas Fiat:** Catálogo curado com **154 moedas fiduciárias (ISO 4217)** localizadas em `pt-BR`, sem criptomoedas ou distrações.
- **Modo Offline Inteligente:** Armazena localmente as últimas cotações obtidas e calcula pares cruzados automaticamente via `BRL` ou `USD`, indicando a data e a hora da última atualização.
- **Inversão Rápida (Swap):** Botão animado entre os cartões de moeda com feedback háptico sutil.
- **Seletor Prático:** Busca instantânea (sem distinção de acentos) por código, nome da moeda ou país, com seções de **Favoritas** e **Recentes**.
- **Teclado Integrado na Zona do Polegar:** Teclado numérico limpo com botões de **Limpar**, **Colar** da área de transferência e cópia do resultado com 1 toque.
- **Visual Moderno (Material You):** Suporte completo a **Tema Claro**, **Tema Escuro**, **Dynamic Color** (Android 12+), *Edge-to-Edge* e números tabulares (`tnum`).

---

## Capturas de Tela

<table>
  <tr>
    <td align="center" width="25%">
      <img src="store-assets/screenshots/raw/01_conversao_claro.png" alt="Conversão em Tema Claro" width="200" /><br />
      <sub><strong>Tema Claro</strong><br />Conversão instantânea USD → BRL</sub>
    </td>
    <td align="center" width="25%">
      <img src="store-assets/screenshots/raw/02_seletor_moedas.png" alt="Seletor de Moedas" width="200" /><br />
      <sub><strong>Seletor de Moedas</strong><br />Busca, favoritas e recentes</sub>
    </td>
    <td align="center" width="25%">
      <img src="store-assets/screenshots/raw/03_conversao_escuro.png" alt="Conversão em Tema Escuro" width="200" /><br />
      <sub><strong>Tema Escuro</strong><br />Contraste confortável em Material 3</sub>
    </td>
    <td align="center" width="25%">
      <img src="store-assets/screenshots/raw/04_modo_offline.png" alt="Modo Offline com Cache" width="200" /><br />
      <sub><strong>Modo Offline</strong><br />Última cotação salva em cache</sub>
    </td>
  </tr>
</table>

---

## Stack Tecnológica e Arquitetura

- **Linguagem:** Kotlin (`2.4`)
- **Interface:** Jetpack Compose + Material Design 3
- **Arquitetura:** MVVM + Fluxo de Dados Unidirecional (UDF) em camadas (`ui`, `domain`, `data`, `core`)
- **Injeção de Dependência:** Hilt com KSP
- **Rede & Serialização:** Ktor Client (OkHttp) + `kotlinx.serialization` consumindo a [AwesomeAPI de Economia](https://docs.awesomeapi.com.br/api-de-moedas)
- **Persistência Local:** Jetpack DataStore Preferences (cache offline de cotações, favoritas, recentes e tema)
- **Precisão Monetária:** `java.math.BigDecimal` com formatação brasileira (`Locale("pt", "BR")`)
- **Testes:** JUnit 4, Kotlinx Coroutines Test, Turbine, Ktor `MockEngine` e Compose UI Tests

---

## Como Compilar e Testar


```bash
# Compilar APK de Debug
./gradlew assembleDebug

# Executar testes unitários
./gradlew testDebugUnitTest

# Instalar no dispositivo ou emulador conectado
./gradlew installDebug
```

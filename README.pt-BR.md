<p align="center"><img src="docs/images/banner.pt-BR.png" alt="CINEFIRETV: TV ao vivo, filmes e séries na Android TV e na Fire TV" width="100%"></p>

<p align="center"><a href="README.md">English</a> · <b>Português</b></p>

# CINEFIRETV

Um player para Android TV e Fire TV feito para o controle remoto. Ele junta em uma só interface, pensada para o sofá, os canais ao vivo, filmes, séries e servidores de mídia que você configurar.

O aplicativo vem sem contas, listas ou chaves de serviço. Você adiciona as suas fontes, e elas ficam no seu aparelho.

<img src="docs/images/home.pt.webp" alt="Animação: o controle vai do destaque do Início aos serviços e às fileiras de filmes e séries em alta" width="100%">

> As telas desta página são capturas reais do aplicativo em um emulador de TV com Android 9. Todos os filmes, séries, canais, serviços e times que aparecem são fictícios, com arte desenhada por um script para esta página.

## Recursos

### Filmes

Um destaque grande e, abaixo, fileiras por gênero, ano, popularidade, serviço e coleção. Cada título guarda o ponto em que você parou.

<img src="docs/images/movies.pt.webp" alt="Tela Filmes com o destaque O Motor Silencioso, botões de filtro e uma fileira de lançamentos" width="100%">

### Séries

Temporadas, episódios e o próximo a assistir, com marcação do que você já viu.

| Fileiras | Página da série | Episódios |
| --- | --- | --- |
| <img src="docs/images/series.pt.webp" alt="Tela Séries com as fileiras Em exibição e Populares" width="100%"> | <img src="docs/images/title.pt.webp" alt="Página da série Jardim de Inverno com nota, sinopse e temporadas" width="100%"> | <img src="docs/images/episodes.pt.webp" alt="Lista de episódios da temporada 1 com o primeiro em destaque" width="100%"> |

### TV ao vivo

Canais em fileiras largas por categoria, com os últimos assistidos no topo. As informações da programação aparecem quando você adiciona um guia.

<img src="docs/images/live.pt.webp" alt="TV ao vivo com as fileiras Esportes e Notícias e um logotipo para cada canal" width="100%">

### Player

Legendas, faixas de áudio, qualidade, ajuste da imagem, velocidade, continuar de onde parou e vários canais na mesma tela. Quando um título tem várias fontes, o aplicativo pergunta a elas o que oferecem antes de abrir uma, e passa adiante quando a fonte não responde.

<img src="docs/images/player.pt.webp" alt="Animação: os controles do player aparecem sobre um canal ao vivo e o controle remoto troca para o próximo" width="100%">

### Uma busca para tudo

Canais, filmes e séries nos mesmos resultados. Ao voltar, você encontra a mesma busca, o mesmo resultado e a mesma posição.

<img src="docs/images/search.pt.webp" alt="Animação: digitar cometa na tela de busca traz um filme e uma série" width="100%">

### Esportes

A agenda e os placares ao vivo, ligados aos canais que você tem.

<img src="docs/images/sports.pt.webp" alt="Tela Esportes ao vivo com um jogo em destaque, o placar e a lista de partidas em andamento" width="100%">

### Suas fontes

M3U, Xtream, Stalker, Jellyfin, Plex, SMB, WebDAV e complementos compatíveis, todos funcionando juntos. Cada fonte pode ser ligada para TV, filmes ou séries. Configurações, fontes e histórico têm backup e restauração.

<img src="docs/images/settings.pt.webp" alt="Configurações com a lista de provedores e opções de TV, filmes e séries em cada fonte" width="100%">

## Instalar e atualizar

Baixe o APK em [Releases](https://github.com/murilaiooo/CINEFIRETV/releases) e instale na TV. Depois disso, o próprio aplicativo procura versões novas nesta página, e em Configurações, Sobre, há uma verificação manual. A atualização é instalada por cima da versão atual, então fontes, favoritos, histórico e configurações continuam no lugar.

Não desinstale a versão antiga antes: desinstalar apaga esses dados.

As artes e descrições de filmes e séries vêm do TMDB. O APK publicado não traz chave do TMDB, então o aplicativo pede a sua, gratuita, quando precisar.

## Compilar

É preciso ter o JDK 17 ou mais novo e o Android SDK.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

Os testes do motor de plugins precisam da biblioteca nativa QuickJS. Eles são pulados em um computador sem ela e rodam em um emulador Android (`-e testMode jsplugins`).

`tools/build-verified-release-win.cmd` roda os testes de unidade e gera a versão assinada. O material de assinatura é lido de arquivos locais que o Git ignora. As chaves de serviço só entram em um APK com `-PembedServiceKeys=true`, e um APK gerado assim nunca deve ser publicado.

O nome do pacote continua `com.lumora`. Mudá-lo separaria as instalações existentes dos seus dados e atualizações.

## Identidade visual

O visual **Midnight Sapphire** usa um fundo azul-marinho quase preto, ações em safira suave, foco bem claro para o controle remoto e um vermelho próprio para o que está ao vivo. Um símbolo exclusivo, um C aberto com o sinal de reproduzir, aparece no ícone, no banner da TV e na navegação.

| Função | Cor |
| --- | --- |
| Fundo | `#080D18` |
| Superfície | `#161E2E` |
| Ação principal | `#98AFFF` |
| Foco | `#D4E0FF` |
| Texto principal | `#F5F7FD` |
| Ao vivo | `#F06472` |

Veja em [DESIGN.md](DESIGN.md) as cores, a tipografia, os componentes e as regras de foco.

## Documentação

Os documentos estão em inglês.

| Documento | Assunto |
| --- | --- |
| [DESIGN.md](DESIGN.md) | Cores, tipografia, componentes e regras de foco |
| [Mapa de recursos](docs/FEATURE_AND_CODE_MAP.md) | O que cada módulo faz |
| [Decisões do produto](docs/PROJECT_DECISIONS.md) | Comportamento aceito e compatibilidade |
| [Operação e recuperação](docs/OPERATIONS_AND_RECOVERY.md) | Backup, assinatura e atualizações seguras |
| [Observações de reprodução](docs/PLAYBACK_AND_DEVICE_FINDINGS.md) | O que foi observado no Fire OS e no Media3 |
| [Segurança e origem](docs/SECURITY_AND_PROVENANCE.md) | Origem do código e regras de privacidade |
| [Histórico de versões](CHANGELOG.md) | O que mudou em cada versão |

## Créditos e licença

O CINEFIRETV é uma versão modificada do [Lumora](https://github.com/LumoraPlayer/Lumora), da LumoraPlayer, e grande parte do código vem desse projeto. Os avisos de direitos autorais originais foram mantidos. Ele é distribuído sob a mesma licença [PolyForm Noncommercial 1.0.0](LICENSE): somente uso não comercial. Veja [NOTICE.md](NOTICE.md).

Este projeto não concede direitos sobre mídias, serviços ou marcas de terceiros.

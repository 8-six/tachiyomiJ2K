---
id: 2026-12-22-ui-ux-handoff
type: plan
status: active
scope: repo
updated: 2026-12-24
---

# Handoff: rodada de UI/UX após o teste do owner

## Objective

Atender o que o owner apontou ao testar o Tachi Nightly, e depois terminar a paridade com o J2K
([checklist](2026-12-19-j2k-parity-checklist.md)).

## Context

O owner testou o nightly e pediu o seguinte.

- Falta muita transição e motion; ícones da barra inferior sem animação; toque na barra com fundo
  branco.
- Reorganizar as configurações pelo que é lógico estar junto, sem copiar a ordem do Tachiyomi.
- Seletor de tema em modo automático por padrão: escolher um tema que troca claro e escuro sozinho,
  no estilo da bottom sheet da home.
- Títulos das páginas principais desalinhados; tudo grande e em negrito demais, o padrão deve ser
  próximo do TachiyomiJ2K.
- Extensões reais não funcionam. Testar com o repositório do Keiyoushi.
- Extensões e repositórios em bottom sheet, não no menu "...".
- Esconder os atalhos da busca.
- Em Recentes, um calendário bonito de lançamentos previstos, calculado automaticamente.
- Tela de mangá e novel "horrível e incompleta"; edição em bottom sheet; o ícone de filtro na linha
  da contagem de capítulos; faltam sempre os botões voltar e busca no topo.

## Decisões

O owner aceitou as sugestões abaixo e a ordem de trabalho.

- UI/UX: tudo muda, menos as bottom sheets e parte da home, que servem de modelo (leitura do agente
  da resposta "1. Ui/Ux, tudo exceto bottomsheet e parte da home").
- Referência: J2K da `master` (`git show origin/master:<caminho>`), mesmo layout com M3 Expressive.
- Tamanhos do J2K por padrão; o controle de tamanho continua.
- Tema: um carrossel, cada cartão mostrando claro e escuro, modo Auto por padrão.
- Transições do J2K (eixo compartilhado, fade through, voltar preditivo).
- Configurações: Aparência (tema, tamanho, animação, barra, idioma, data), Biblioteca, Leitura
  (mangá e novel), Fontes, Downloads, Rastreamento, Backup, Armazenamento, Segurança, Avançado,
  Sobre. A seção Geral deixa de existir.
- Calendário: filtro "Próximos" em Recentes, mês no topo e lista por dia, data estimada pelo
  intervalo entre os últimos capítulos das obras em andamento, marcada como "previsto".
- Edição com capas por volume (MangaBaka) e preenchimento automático: aprovado.
- Cada lote verificado pode ir para a `next`, que publica o nightly.
- No máximo 3 agentes em paralelo. Cada frente roda em uma VM própria, em uma branch temporária
  `work/<frente>` criada da `next`; a sessão que coordena revisa, faz o merge e apaga a branch
  (pedido do owner em 2026-12-22).
- Densidade: tudo compacto, nas proporções do J2K, sem exagero (D-262).

## Next step

Fechar a lista congelada pelo owner em 2026-12-24 (abaixo) e publicar o nightly final. O que for
achado depois vira uma linha em [tech-debt](../tech-debt.md), salvo queda do app, perda de dados ou
função que não abre.

## Estado

Em 2026-12-24 o app roda em um emulador com a tela, a fonte e a densidade do aparelho do owner
(`e2e/qa` e os workflows `qa-*`, na branch `work/qa`). A interface usa os componentes de `core/ui`,
e a regra `tachi:raw-component` reprova o uso direto dos componentes do Material. As diferenças
mantidas estão em [j2k-divergences](../../references/j2k-divergences.md).

Lista congelada: clarão branco ao abrir o leitor; campos de busca em um componente; densidade em
Detalhes, Biblioteca, Recentes e Migração; extensão instalada que falhou ao carregar; capas ao
voltar para a biblioteca; download que espera sem dizer por quê; passada final nas telas.

## Steps

1. Feito: extensões de ponta a ponta na JVM, com o índice real do Keiyoushi.
2. Feito: detalhes, menus e edição de mangá e novel, com capas por volume.
3. Feito: configurações reorganizadas, seletor de tema automático e calendário de previstos.
4. Feito: checklist de paridade e revisão final.
5. Aberto: a conferência no aparelho, abaixo.
6. Aberto: o owner apaga as branches `work/*` já integradas (o proxy recusa a exclusão), menos a
   `work/qa`, que ainda guarda o QA no emulador.

### Falta conferir no aparelho

Visto no emulador, em 2026-12-24: instalar extensões do Keiyoushi e, no MangaDex, pesquisar, abrir
os capítulos e ler; atualizar o app pelo próprio app; a capa que viaja entre as telas; a rolagem de
Detalhes no nível do J2K. O MANGA Plus ficou de fora a pedido do owner.

Só um aparelho responde:

- Jank com GPU de verdade (tech-debt, item 23).
- Notificações no Android 13 ou mais novo: o pedido de permissão e os botões de capítulo novo,
  downloads, versão nova e modo anônimo.
- Gestos: toque longo e segundo toque nas abas, deslizar entre categorias, a folha do leitor com o
  celular deitado.
- Teclado em modo anônimo: não aprender depende do teclado instalado.
- Dobráveis: a divisão em dois painéis não segue a dobra (tech-debt, item 25).

Achados detalhados: [auditoria](../../references/2026-12-22-ui-audit.md). Os prints do owner não
estão no repositório.

## Ambiente

- `ANDROID_HOME=/opt/android-sdk`; 4 CPUs, 15 GB, sem swap: uma compilação por vez entre agentes.
- `core/extension`: `PrivateExtensionStoreTest` falha só porque o container roda como root.
- `dprint` não baixa plugins: instale `@dprint/json`, `@dprint/markdown`, `@dprint/toml` e
  `dprint-plugin-yaml` do npm e passe os `.wasm` em `--plugins`.
- O índice do Keiyoushi é `index.pb`; `repo.json` não existe mais.
- Extensões, em 2026-12-22: o índice real tem 1733 entradas. De 110 APKs de amostra, a checagem de
  ABI contra o nightly com R8 só achou falta em GalleryEpic, resolvida pela ADR 0017. Os 110 JARs
  carregam pelo `ExtensionLoader` na JVM e chegam a pedir a lista de populares; a rede do ambiente
  barra os sites. No emulador do GitHub Actions elas instalam e navegam.

## Verification

`dprint check`, `ktlintCheck`, `quality`, `unitTest`, `checkComposeStability`, assemble e tamanho do
APK, `check_docs.py`, conforme o `AGENTS.md`.

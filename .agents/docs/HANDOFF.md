# Handoff

01/01/2027. O que está aqui pode ter mudado: confira no código antes de se apoiar nisso.

## Onde está

Branch `next`, sem ancestral comum com a `master`. A reconstrução do J2K está inteira nela. As versões antigas deste
arquivo e dos planos saíram em `d318ce3bc`; `git show d318ce3bc^:HANDOFF.md` mostra a última, com cada decisão do dono.

| Frente                                        | Estado                                                             |
| --------------------------------------------- | ------------------------------------------------------------------ |
| Ambiente na nuvem (`tools/cloud/setup.sh`)    | feito                                                              |
| Verificação no commit e no push para a `next` | feito                                                              |
| Trocar o CI pela verificação local            | pronto em `ci/manual-only`, espera o sim do dono                   |
| Redesenho pedido pelo dono, em seis lotes      | todos menos o 4 em `feat/motion-and-menus`, à espera da revisão no celular |

Os seis lotes do redesenho, um de cada vez:

1. Movimento e seleção: botão de baixar, modo de seleção, Library igual à lista de capítulos, botão flutuante. Feito.
2. Página da obra: botão + do tracking, editar detalhes, capa que segue o tracker, menus. Feito.
3. Capa automática: a mais nova entre as nítidas (`CoverQuality`, `CoverChooser`). Feito.
4. Extensões com o Browse dentro e a página de obras da fonte. Falta: imagens de proposta e o sim do dono antes de ligar.
5. Configurações de tracking com as linhas e os cartões das outras páginas de configurações. Feito.
6. Menus do app inteiro com a mesma ordem e sem itens repetidos; a regra está na skill `compose`, em `design.md`. Feito.

O banco passou da versão 5 para a 6 no lote 2: quem instala não volta a um nightly antigo sem apagar os dados.

## Falta provar num celular

- TalkBack, alvos de toque de 48 dp e contraste nas telas principais.
- O roteiro inteiro com um backup de verdade, no G53 e no A54.
- Os perfis de desempenho, que precisam ser gerados de novo (`benchmark/generate-profile.sh`).

## Ajudantes em paralelo

- Cada um trabalha na sua máquina e na sua branch. Quem cuida do fluxo revisa, junta e leva à `next` em lotes de uns 3
  commits, sem esperar o CI do anterior. CI vermelho vem antes de um lote novo.
- **`:core:ui` e `:core:designsystem` têm um dono por vez.** Uma mudança ali redesenha todas as telas e as imagens de
  teste.
- **Um celular tem um ajudante por vez.** O A54 é de quem cuida da interface. O G53 alterna entre dados e leitor.
- Script que apaga o app (a lista está na skill `device-qa`) nunca roda enquanto outro ajudante usa o aparelho.
- O repositório é público: nada de título, capa ou captura de obra real, conta, endereço ou número de série de celular.

## Nuvem: o que saber

- O Maven Central responde 429 e o JitPack é bloqueado. `mirrors.init.gradle.kts` usa o espelho do Google e um Injekt
  compilado do código do mesmo commit que o projeto pede.
- Não há KVM, então não há emulador.

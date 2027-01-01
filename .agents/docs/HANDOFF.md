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
| Correções de interface, dados e leitor        | em curso, uma branch para cada ajudante, em lotes de uns 3 commits |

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

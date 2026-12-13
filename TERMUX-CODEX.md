# Codex no Termux (S20 FE)

Pré-requisito: Termux do F-Droid ou dos releases oficiais do GitHub
(a versão da Play Store é antiga). Login do Codex é feito por você,
com sua conta ChatGPT ou API key — nunca cole token/senha em chat.

## Instalação

```bash
pkg update && pkg upgrade -y
pkg install -y nodejs git
npm install -g @openai/codex
codex --version
codex
```

Na primeira execução o Codex abre o fluxo de login no navegador;
mantenha o Termux aberto durante a autorização e volte a ele no fim.

## Se o binário falhar no Termux puro

O Codex usa binário nativo Linux; em alguns aparelhos ele não roda
direto no ambiente do Termux (glibc vs. bionic). Rota alternativa
conhecida: rodar dentro de um Debian via proot-distro:

```bash
pkg install -y proot-distro
proot-distro install debian
proot-distro login debian
# dentro do Debian:
apt update && apt install -y nodejs npm git
npm install -g @openai/codex
codex --version
```

Isso é mais lento (proot) e consome mais bateria; só use se a
instalação direta falhar. Não foi testado neste aparelho ainda.

## Fluxo com este projeto

```bash
git clone https://github.com/<seu-usuario>/galaxy-control-launcher.git
cd galaxy-control-launcher
codex
```

Edições feitas no Termux vão para o GitHub com `git push`;
o GitHub Actions compila o APK (workflow `Build APK`) e publica
como artefato para download. Compilar o APK dentro do próprio
Termux é possível em teoria, mas lento e frágil — o Actions é a
rota recomendada.

Aviso: o APK do Actions é assinado com chave debug gerada na hora;
assinatura diferente da versão anterior pode exigir desinstalar
o app antes de instalar a nova versão.

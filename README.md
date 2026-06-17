# 🎨 Skin Painter Mod — Minecraft 1.20.1 (Forge)

Pinte sua própria skin em tempo real dentro do jogo com uma tabela de 64 cores!

---

## 🚀 Como transformar em mod (passo a passo sem MDK)

### Pré-requisito: instale o Git
- **Windows**: https://git-scm.com/download/win
- **Linux**: `sudo apt install git`

---

### Passo 1 — Crie o repositório no GitHub

1. Acesse https://github.com/new
2. Dê o nome `skinpainter-mod`
3. Marque **Public**
4. **NÃO** marque "Add a README" (o projeto já tem um)
5. Clique em **Create repository**

---

### Passo 2 — Suba o projeto

Extraia o `.zip` baixado, abra o terminal dentro da pasta `skinpainter/` e rode:

```bash
git init
git add .
git commit -m "Initial commit - Skin Painter Mod 1.0.0"
git branch -M main
git remote add origin https://github.com/SEU_USUARIO/skinpainter-mod.git
git push -u origin main
```

> Substitua `SEU_USUARIO` pelo seu nome de usuário do GitHub.

---

### Passo 3 — O GitHub compila automaticamente

Assim que o push terminar, o GitHub Actions vai iniciar a compilação:

1. Acesse seu repositório no GitHub
2. Clique na aba **Actions**
3. Aguarde o workflow **"Build & Release Skin Painter Mod"** ficar verde ✅
4. Clique no workflow → clique em **"skinpainter-mod-1.20.1"** em *Artifacts*
5. Baixe o `.zip` — dentro estará o arquivo `skinpainter-1.0.0.jar`

> ⏱ A primeira build demora ~10–15 minutos (Forge baixa ~500 MB de dependências). As seguintes são muito mais rápidas por causa do cache.

---

### Passo 4 — Instale o mod

1. Instale o **Forge 1.20.1-47.2.0**: https://files.minecraftforge.net
2. Copie o `skinpainter-1.0.0.jar` para a pasta `mods/`
3. Inicie o Minecraft com o perfil **Forge 1.20.1**

---

### Passo 5 (opcional) — Criar uma release pública

Para gerar uma release com o `.jar` disponível publicamente:

```bash
git tag v1.0.0
git push origin v1.0.0
```

O GitHub vai criar automaticamente uma **Release** com o `.jar` anexado,
acessível em `github.com/SEU_USUARIO/skinpainter-mod/releases`.

---

## 🎮 Como usar no jogo

Para obter o item sem crafting (modo teste):
```
/give @s skinpainter:magic_brush
```

1. Segure o **Pincel Mágico** e clique com o botão direito
2. Selecione uma cor na tabela à direita
3. Clique ou arraste sobre a pré-visualização da skin para pintar
4. Use **Borracha** para apagar pixels
5. Clique em **Salvar & Aplicar**

---

## 🗂 Estrutura do projeto

```
skinpainter/
├── .github/
│   └── workflows/
│       ├── build.yml       ← compila a cada push no main
│       └── release.yml     ← cria release a cada tag v*
├── src/main/
│   ├── java/com/skinpainter/
│   │   ├── SkinPainterMod.java
│   │   ├── client/gui/SkinPainterScreen.java    ← GUI + tabela de cores
│   │   ├── client/renderer/SkinOverlayManager.java
│   │   ├── common/capability/SkinData.java
│   │   ├── common/capability/SkinDataCapability.java
│   │   ├── common/capability/CapabilityRegistration.java
│   │   ├── common/item/MagicBrushItem.java
│   │   ├── common/item/ModItems.java
│   │   └── common/network/...
│   └── resources/
│       ├── META-INF/mods.toml
│       └── assets/skinpainter/...
├── build.gradle
├── gradle.properties
└── settings.gradle
```

---

## Licença

MIT

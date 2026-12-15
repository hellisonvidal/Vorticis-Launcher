<p align="center">
  <img src="docs/vorticis-launcher-icon-512.png" alt="Vorticis Launcher Icon" width="144" />
</p>

# Vorticis Launcher

Launcher nativo para **Android** desenvolvido em **Kotlin + Jetpack Compose**, projetado com foco inicial em **aparelhos Samsung Galaxy (One UI)** para extrair máxima velocidade, baixo consumo de RAM e fluidez em telas **120Hz Dynamic AMOLED**, combinando a identidade visual oficial da suíte **Vorticis** (em **Azul e Laranja**), a ergonomia da One UI e o poder de personalização do **Nova Launcher**.

---

## Principais Recursos

### 0. Assistente de Configuração Inicial & Botão no Painel Rápido Samsung (v1.1.0)
- **Configuração Inicial Pós-Instalação**: assistente visual em 4 etapas exibido na primeira abertura para configurar modo de tela, grade, nomes (1 ou 2 linhas), perfil de fluidez **60Hz VSYNC**, papel de parede animado e widgets antes de iniciar.
- **Botão "Config. Vorticis" nos Acessos Rápidos Samsung**: `TileService` oficial para a área expansível (Quick Panel) da Samsung One UI — adicione com 1 toque para abrir os ajustes da launcher de qualquer tela.

### 1. Fluidez Otimizada para 60Hz VSYNC (e Suporte 120Hz)
- **Motor VSYNC Preciso para 60Hz**: renderização travada diretamente no pulso `Choreographer` de `16.67ms` (zero deriva de timer), curvas rápidas de `175ms`, paginação com snap imediato (`20%`), modelos `@Immutable`, pré-cálculo geométrico do Squircle e pré-upload de ícones na GPU (`prepareToDraw()`).
- **Cache LRU de Ícones em Memória**: decodificação assíncrona fora da thread principal e atualização instantânea via `LauncherApps.Callback` ao instalar/remover apps.
- **Preenchimento Inteligente Samsung**: reconhece nativamente apps Samsung One UI (Telefone, Mensagens, Samsung Internet, Galeria, Câmera, Relógio, Calendário e Meus Arquivos) ao configurar o Dock e favoritos iniciais.
- **Formato Squircle Samsung One UI**: curva superelipse autêntica ($n = 4.2$), além de opções Circular, Quadrado Arredondado, Gota e Original.

### 2. Modos de Tela Inicial & Organização Automática
- **Mostrar Tudo na Tela Inicial**: exibe todos os aplicativos e pastas diretamente na Home, com escolha entre:
  - **Páginas Horizontais** (estilo *"Apenas tela inicial"* da Samsung One UI com indicadores de página)
  - **Grade com Rolagem Vertical Contínua**
- **Tela Inicial + Gaveta de Aplicativos**: Home limpa para favoritos/pastas/widgets e gaveta rápida ao deslizar para cima com índice lateral **A–Z** de salto instantâneo.
- **Ordenação Automática ou Personalizada**:
  - Ordem Alfabética **A → Z** e **Z → A** (com suporte completo à acentuação do Português)
  - **Ordem Personalizada** (movimentação livre de posição)
  - **Mais Usados** e **Instalados Recentemente**

### 3. Edição de Nomes & Tipografia Centralizada (1 ou 2 Linhas)
- Segure o toque sobre qualquer aplicativo para **renomeá-lo livremente** (com opção de restaurar o nome original a qualquer momento).
- Alternância global imediata entre:
  - **Linha Única Centralizada**
  - **Duas Linhas Centralizadas** (com alinhamento de grade uniforme e sombra suave para leitura perfeita sobre papéis de parede claros ou animados).

### 4. Papéis de Parede Animados & Ícones Animados / Dinâmicos
- **Live Wallpaper Integrado (`Vorticis Aurora 120Hz`)**: papel de parede animado escuro AMOLED incluso no próprio APK, com resposta interativa ao toque, paralaxe suave entre páginas e consumo zero quando em segundo plano.
- **Suporte Total a Live Wallpapers do Sistema**: transparência nativa (`windowShowWallpaper`), envio de eventos de toque (`COMMAND_TAP`) e deslocamento de paralaxe em tempo real.
- **Ícones Dinâmicos em Tempo Real**:
  - **Relógio Vivo**: ponteiros de hora, minuto e segundo em tempo real para o Relógio da Samsung e do Google.
  - **Calendário Vivo**: exibe o dia da semana em português e o dia atual do mês automaticamente.
- **Ícones Animados Customizáveis por App**:
  - Efeitos vetoriais a 120Hz (*Pulso Luminoso*, *Órbita Vorticis*, *Flutuação Suave*, *Rotação Contínua*, *Equalizador de Áudio*).
  - Suporte a arquivos animados externos **Lottie (`.json`)**, **GIF** ou **WebP animado** selecionáveis por aplicativo.

### 5. Pastas & Funções Inspiradas no Nova Launcher
- **Pastas Avançadas**: criação e edição rápida com paleta de cores, seleção múltipla de aplicativos e 4 estilos de prévia (*Grade 2×2*, *Grade 3×3*, *Pilha em Camadas* e *Leque/Fan*).
- **Grade e Dock Customizáveis**: ajuste livre de linhas × colunas, escala de tamanho dos ícones (75% a 135%), tamanho da fonte, quantidade de ícones no Dock (3 a 7) e estilo visual (*Cápsula Glass*, *Escuro AMOLED*, *Transparente*).
- **Gestos Configuráveis**:
  - *Deslizar para baixo* em qualquer ponto da tela para expandir o Painel de Notificações / Quick Panel da Samsung sem precisar alcançar o topo do celular.
  - *Deslizar para cima* e *Duplo toque* configuráveis (Gaveta, Busca Rápida, Bloquear Tela via Acessibilidade, Configurações Rápidas, etc.).
- **Busca Rápida Universal**: pesquisa instantânea ignorando acentos + atalho para busca na Web.
- **Ocultar Aplicativos**: esconda apps da grade/gaveta e gerencie-os em *Configurações → Aplicativos Ocultos*.
- **Suporte a Pacotes de Ícones (Icon Packs)** compatíveis com Nova/ADW (`appfilter.xml`) e **Widgets Nativos do Android** redimensionáveis.
- **Bloqueio da Tela Inicial** (evita edições acidentais) e **Backup & Restauração (`.json`)** completo das configurações, nomes customizados, pastas e posições.

---

## Como Compilar o APK

Pré-requisitos: **JDK 17+** (ou JDK 21) e **Android SDK (API 35)**.

```bash
# Executar testes unitários
./gradlew testDebugUnitTest

# Gerar o APK de instalação (Debug)
./gradlew assembleDebug
```

O APK compilado estará disponível em:
`app/build/outputs/apk/debug/app-debug.apk`

### Instalação no Samsung Galaxy (One UI 6 / 7 / 8 — Brasil)

1. **Se o Bloqueador Automático da Samsung estiver ativo** (*"Bloqueado pelo Bloqueador automático"*):
   - Abra **Configurações → Segurança e privacidade → Bloqueador automático** e desative-o temporariamente apenas durante a instalação (você pode reativá-lo logo após instalar — o Vorticis continuará funcionando normalmente).
2. **Permissão do navegador / Meus Arquivos**:
   - Caso solicitado, permita *"Instalar apps desconhecidos"* para o navegador ou app **Meus Arquivos** da Samsung.
3. **Aviso padrão do Google Play Protect**:
   - Na versão **v1.0.1+**, o APK não utiliza `BIND_ACCESSIBILITY_SERVICE`, evitando o bloqueio rígido da Proteção contra Fraudes no Brasil. Caso apareça o aviso comum de novo desenvolvedor do Play Protect, toque em **Mais detalhes → Instalar assim mesmo**.
4. Após abrir o **Vorticis Launcher**, toque em **"Definir como Padrão"** (ou vá em *Configurações da One UI → Aplicativos → Escolher aplicativos padrão → App de Início → Vorticis Launcher*).

### Instalação via ADB (Opcional)
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

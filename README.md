# Vistoria de Lotes (Android) · Projeto Pertencer

App de campo do **Projeto Pertencer – Regularização e Titulação da Terra** (TED INCRA/UFC, Departamento de Geografia), para apoiar a supervisão ocupacional e o cadastro das parcelas nos projetos de assentamento do Ceará.

App Android para vistoria de campo de lotes em assentamentos rurais. Funciona **sem internet**: tudo fica guardado no celular e é enviado ao **Google Drive** (planilha + pasta de fotos) quando houver conexão.

## O que o app faz

- **Localização GPS** do lote, capturada automaticamente ao abrir uma vistoria nova (o GPS funciona sem internet), com indicação da precisão.
- **Várias fotos por lote**, pela câmera ou galeria, cada uma com legenda ("casa 1", "cisterna"…). Coordenadas, precisão, data/hora e lote ficam carimbados numa faixa no rodapé da própria foto e gravados nos metadados (EXIF GPS). As fotos são reduzidas para ~1600 px para economizar espaço e dados.
- **Formulário**: assentamento, número e nome do lote, proprietário/ocupante, se é o beneficiário original, CPF (com máscara e verificação dos dígitos), RG, documentação (CCU, TD, CDRU, INCRA…) e números, situação da ocupação, usos (vários), benfeitorias (casas, cisternas, poços, currais, galpões, outras) e observações.
- **Rascunho ou concluída**: "Salvar rascunho" fica só no celular; "Concluir" coloca na fila de envio.
- **PDF de cada vistoria**: botão "PDF" na tela da vistoria gera um relatório com todos os dados e fotos, para abrir ou compartilhar (WhatsApp, e-mail, Drive).
- **Sobre o projeto**: botão (i) na lista mostra o contexto do Projeto Pertencer.
- **Tema claro ou escuro** (ou automático, seguindo o celular), em Configurações.
- **Tela de abertura animada** com a logo do Projeto Pertencer (revelada como raízes crescendo), o lema, as logos da UFC (Departamento de Geografia) e do INCRA, créditos e versão.
- **Sincronização automática** quando volta a internet (opção de enviar só pelo Wi‑Fi). Se a vistoria for editada depois de enviada, a linha da planilha é atualizada (não duplica).

## Instalar no celular

1. Abra a aba **Releases** deste repositório no celular e baixe o arquivo `.apk` mais recente.
2. Toque no arquivo para instalar. O Android vai pedir para permitir "instalar apps desconhecidos" para o navegador ou gerenciador de arquivos.
3. Novas versões instalam por cima, sem perder os dados.

A cada alteração no código, o GitHub Actions gera um novo APK automaticamente.

## Configurar o Google Drive (uma vez, pelo computador)

O envio usa um pequeno script na sua conta Google, então não é preciso criar projeto no Google Cloud.

1. No Google Drive, crie uma **planilha Google** nova (ex.: "Vistorias de Lotes").
2. Na planilha, abra **Extensões > Apps Script**.
3. Apague o conteúdo do editor e cole o arquivo [`apps-script/Code.gs`](apps-script/Code.gs).
4. Na linha `const SENHA = 'troque-esta-senha';` coloque uma senha sua.
5. Salve, selecione a função **configurarInicial** no topo e clique em **Executar**. Autorize o acesso à sua conta (aviso "app não verificado": clique em *Avançado > Acessar*). Isso cria as abas *Vistorias* e *Fotos* e a pasta *Fotos Vistoria de Lotes* no seu Drive.
6. Clique em **Implantar > Nova implantação**, tipo **App da Web**:
   - Executar como: **Eu**
   - Quem pode acessar: **Qualquer pessoa**
7. Copie o **URL do app da Web** (termina em `/exec`).
8. No app, toque na engrenagem, cole o URL, a senha e seu nome, e toque em **Testar conexão**.

Cada técnico usa o mesmo URL e senha; todos os dados vão para a mesma planilha e pasta.

> Ao alterar o script depois, use **Implantar > Gerenciar implantações > Editar > Nova versão** para manter o mesmo URL.

## Logos

As logos ficam em `app/src/main/res/drawable-nodpi/` (`logo_pertencer.png`, `logo_ufc.png` e `logo_incra.png`). Para trocar, substitua os arquivos mantendo os nomes.

## Dados pessoais (LGPD)

- O PDF da vistoria inclui CPF e RG: compartilhe só com quem precisa.
- CPF e RG ficam no armazenamento interno do app (inacessível a outros apps) e o backup automático do Android está desligado.
- Na nuvem, ficam apenas na planilha da conta Google do projeto. Compartilhe a planilha só com quem precisa. A pasta de fotos não contém CPF/RG.
- A senha do script impede que terceiros gravem na planilha, mesmo conhecendo o URL.

## Desenvolvimento

- Kotlin + Jetpack Compose (Material 3), Room (banco local), WorkManager (envio em segundo plano), Fused Location (GPS), OkHttp.
- `minSdk 24` (Android 7.0+), `targetSdk 35`.
- Compilar localmente: `./gradlew assembleRelease` (requer Android SDK).
- A chave de assinatura `app/vistoria.keystore` está no repositório para que os APKs gerados possam ser atualizados uns sobre os outros. Para distribuição pública (Play Store), troque por uma chave guardada em segredo.

# Diagnóstico Ocupacional (Android, antigo Vistoria de Lotes) · Projeto Pertencer

App de campo do **Projeto Pertencer – Regularização e Titulação da Terra** (TED INCRA/UFC, Departamento de Geografia), para apoiar a supervisão ocupacional e o cadastro das parcelas nos projetos de assentamento do Ceará.

App Android para vistoria de campo de lotes em assentamentos rurais. Funciona **sem internet**: tudo fica guardado no celular e é enviado ao **Google Drive** (planilha + pasta de fotos) quando houver conexão.

## O que o app faz

O formulário segue o **Questionário para cadastro de assentados e levantamento de parcelas** do INCRA, em etapas com barra de progresso:

1. **Gleba/assentamento e parcela** (UF, município, PA/gleba, código, parcela). Se houver base importada, escolher a parcela preenche beneficiário original, CPF, processo, área, título e matrícula.
2. **Localização** por GPS (funciona sem internet), com nova captura.
3. **Beneficiário original** (condição: vivo, falecido, desistente, não localizado) e dados pessoais com CPF e datas validados.
4. **Ocupante atual**, cadastrado separadamente (ou "é o mesmo beneficiário"), residência, comparecimento, informante e procurador.
5. **Parcela e histórico da ocupação**, com bloco de sucessão/transferência quando o ocupante é outra pessoa.
6. **Documentação apresentada** (tipo e situação do documento, livro/folha/matrícula/cartório, CAR, CCIR/SNCR, comprovantes, sucessão) e fotos dos documentos.
7. **Uso e exploração** (usos, culturas, animais com quantidades, destinação, mão de obra, edificações, vegetação nativa, recursos hídricos).
8. **Situação cadastral, financeira e cláusulas do título**, nos moldes dos quadros do Diagnóstico Fundiário (SNCR, registro, adimplência, gravames, alienação e anuência, e o quadro de cláusulas resolutivas da IN 124/2022). Fica marcada para conferência até a equipe confirmar.
9. **Registro fotográfico** por categoria (entrada, residência, cultivo, criações, edificações, ambiental, irregularidades), com câmera dentro do app, legenda obrigatória e coordenadas carimbadas.
10. **Declarações e conferência final**, e **revisão** com todas as respostas, pendências e botão para editar cada etapa.

Também: painel de pendências na lista (filtros), histórico de alterações (aba *Historico* da planilha), PDF da ficha com assinaturas, tema claro/escuro e sincronização automática com o Google Drive.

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

## Painel de campo (BI em tempo real)

O mesmo Apps Script serve um painel web que lê a planilha a cada 30 segundos: cadastros realizados, completos e com pendências, fotos enviadas, equipes ativas, gráficos por dia, por vistoriador e por situação, e um mapa (satélite ou OpenStreetMap) com as parcelas, a última posição de cada equipe e as fotos. Clicar numa foto abre a imagem com as coordenadas, a data, a distância até o ponto da parcela e os demais metadados. Cada cadastro tem o botão **PDF**, que baixa a ficha de vistoria: o app gera a ficha (a mesma do Exportar PDF) e a envia para a pasta da parcela a cada sincronização (a partir da versão 1.0.9).

1. No editor do Apps Script, clique em **+ > HTML**, dê o nome `Painel` e cole o conteúdo de `apps-script/Painel.html`.
2. Em `Code.gs`, troque `SENHA_PAINEL` por uma senha só para quem acompanha o campo.
3. Publique uma nova versão (**Implantar > Gerenciar implantações > Editar > Nova versão**).
4. Abra o URL do App da Web (o mesmo que está no app, terminando em `/exec`) no navegador e informe a senha do painel.

O painel não exibe CPF, RG, telefones nem outros dados pessoais sensíveis. As fotos só são servidas se estiverem registradas na aba Fotos. A posição das equipes é a do último envio (vistoria ou foto), e não um rastreamento contínuo.

![Painel de campo](docs/painel/painel_desktop.png)

## Continuar uma vistoria em outro aparelho

Na vistoria salva, toque em **⋮ > Exportar para outro vistoriador**: o app gera um arquivo `.zip` com as respostas, o GPS e as fotos, para enviar por WhatsApp, e-mail ou Drive. No outro celular, na lista de vistorias, toque em **⋮ > Importar vistoria de outro vistoriador** e escolha o arquivo. A vistoria abre como rascunho, com o mesmo identificador (a planilha continua com uma única linha). Se ela já existir no aparelho, é substituída pela versão importada.

## Base de parcelas

Em Configurações > Base de parcelas, importe um CSV como [`docs/modelo_base_parcelas.csv`](docs/modelo_base_parcelas.csv) (separador `;`). Colunas: uf, municipio, assentamento, cod_gleba, parcela, nome_lote, beneficiario_original, cpf, processo, area_ha, titulo, matricula.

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

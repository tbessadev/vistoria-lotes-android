/**
 * Diagnóstico Ocupacional (antigo Vistoria de Lotes): recebe os dados do app Android e grava no Google Drive.
 *
 * - Cada vistoria vira (ou atualiza) uma linha na aba "Vistorias" desta planilha, com uma coluna
 *   para cada pergunta do questionário de cadastro do INCRA (colunas novas são criadas sozinhas).
 * - As alterações feitas em cada vistoria vão para a aba "Historico".
 * - Cada foto vai para a pasta  Fotos Diagnóstico Ocupacional (ou a pasta já criada antes) / <Assentamento> / Lote <nº> - <nome>
 *   e ganha uma linha na aba "Fotos" com o link.
 *
 * - Abrir o URL do App da Web no navegador mostra o Painel de campo (Painel.html), em tempo real.
 *
 * Instalação: veja o README do repositório (seção "Configurar o Google Drive").
 */

// TROQUE esta senha e use a mesma no app (Configurações > Senha de envio).
const SENHA = 'troque-esta-senha';
// Senha para abrir o Painel de campo (pode ser diferente da senha de envio; passe só a quem acompanha o campo).
const SENHA_PAINEL = 'troque-a-senha-do-painel';
const PASTA_RAIZ = 'Fotos Diagnóstico Ocupacional';

// Colunas fixas iniciais; as demais (respostas do questionário) são criadas automaticamente,
// na ordem em que o app envia, sempre que surgir um campo novo.
const COLUNAS_VISTORIA = ['uuid', 'status', 'n_pendencias', 'pendencias_lista', 'uf', 'municipio', 'assentamento', 'parcela',
  'latitude', 'longitude', 'precisao_m', 'n_fotos', 'pasta_fotos', 'inicio', 'termino', 'atualizado_em', 'recebido_em'];
const COLUNAS_FOTO = ['uuid_foto', 'uuid_vistoria', 'assentamento', 'lote', 'categoria', 'ordem', 'legenda',
  'latitude', 'longitude', 'tirada_em', 'arquivo', 'link', 'recebido_em'];
const COLUNAS_HISTORICO = ['uuid_vistoria', 'campo', 'anterior', 'novo', 'usuario', 'quando', 'recebido_em'];

function doPost(e) {
  const lock = LockService.getScriptLock();
  lock.waitLock(30000);
  try {
    const req = JSON.parse(e.postData.contents);
    if (req.token !== SENHA) return resposta({ ok: false, erro: 'Senha de envio incorreta' });
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    switch (req.acao) {
      case 'ping':
        return resposta({ ok: true, planilha: ss.getName() });
      case 'vistoria':
        salvarVistoria(ss, req.dados);
        return resposta({ ok: true });
      case 'foto':
        return resposta({ ok: true, url: salvarFoto(ss, req.dados) });
      case 'pdf':
        return resposta({ ok: true, url: salvarPdf(req.dados) });
      case 'historico':
        salvarHistorico(ss, req.itens || []);
        return resposta({ ok: true });
      default:
        return resposta({ ok: false, erro: 'Ação desconhecida' });
    }
  } catch (err) {
    return resposta({ ok: false, erro: String(err) });
  } finally {
    lock.releaseLock();
  }
}

/** Abrir o URL do App da Web no navegador mostra o Painel de campo (arquivo Painel.html). */
function doGet() {
  return HtmlService.createHtmlOutputFromFile('Painel')
    .setTitle('Painel de campo · Diagnóstico Ocupacional')
    .addMetaTag('viewport', 'width=device-width, initial-scale=1')
    .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
}

// ---------------------------------------------------------------------------------------------
// Painel de campo (BI em tempo real). Só devolve campos operacionais: CPF, RG, telefone e
// demais dados pessoais sensíveis nunca saem da planilha pelo painel (LGPD).
// ---------------------------------------------------------------------------------------------
const CAMPOS_PAINEL_VISTORIA = ['uuid', 'status', 'n_pendencias', 'uf', 'municipio', 'assentamento', 'parcela', 'nome_lote',
  'latitude', 'longitude', 'precisao_m', 'n_fotos', 'pasta_fotos', 'inicio', 'termino', 'atualizado_em', 'recebido_em',
  'pesquisador', 'vistoriador_id', 'ben_nome', 'ocu_nome', 'ocu_mesmo', 'debitos', 'moradia', 'prod_agricola', 'concluida', 'pdf'];
const CAMPOS_PAINEL_FOTO = ['uuid_foto', 'uuid_vistoria', 'assentamento', 'lote', 'categoria', 'ordem', 'legenda',
  'latitude', 'longitude', 'tirada_em', 'arquivo', 'link', 'recebido_em'];

function checarSenhaPainel(senha) {
  if (senha !== SENHA_PAINEL) throw new Error('Senha do painel incorreta');
}

/** Chamado pelo painel a cada 30 s. */
function painelDados(senha) {
  checarSenhaPainel(senha);
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  return {
    planilha: ss.getName(),
    agora: new Date().toISOString(),
    vistorias: lerAbaPainel(ss, 'Vistorias', CAMPOS_PAINEL_VISTORIA),
    fotos: lerAbaPainel(ss, 'Fotos', CAMPOS_PAINEL_FOTO),
  };
}

function lerAbaPainel(ss, nome, campos) {
  const aba = ss.getSheetByName(nome);
  if (!aba || aba.getLastRow() < 2) return [];
  const valores = aba.getDataRange().getValues();
  const cab = valores[0].map(String);
  const idx = campos.map(c => cab.indexOf(c));
  return valores.slice(1).filter(l => l.some(x => x !== '')).map(l => {
    const o = {};
    campos.forEach((c, i) => {
      if (idx[i] < 0) return;
      const x = l[idx[i]];
      o[c] = x instanceof Date ? x.toISOString() : x;
    });
    return o;
  });
}

/** Devolve a ficha PDF de uma vistoria (só arquivos registrados na coluna "pdf" da aba Vistorias). */
function painelPdf(senha, id) {
  checarSenhaPainel(senha);
  const aba = SpreadsheetApp.getActiveSpreadsheet().getSheetByName('Vistorias');
  const valores = aba ? aba.getDataRange().getValues() : [[]];
  const col = valores[0].map(String).indexOf('pdf');
  if (!id || col < 0 || !valores.some(l => String(l[col]).indexOf(id) >= 0)) throw new Error('Ficha PDF não encontrada na planilha');
  const arquivo = DriveApp.getFileById(id);
  return { nome: arquivo.getName(), base64: Utilities.base64Encode(arquivo.getBlob().getBytes()) };
}

/** Devolve a foto (ou a miniatura) como data URL. Só serve arquivos registrados na aba Fotos. */
function painelFoto(senha, id, miniatura) {
  checarSenhaPainel(senha);
  const aba = SpreadsheetApp.getActiveSpreadsheet().getSheetByName('Fotos');
  const links = aba ? aba.getDataRange().getValues().map(l => l.join(' ')).join('\n') : '';
  if (!id || links.indexOf(id) < 0) throw new Error('Foto não encontrada na planilha');
  const arquivo = DriveApp.getFileById(id);
  let blob = miniatura ? arquivo.getThumbnail() : null;
  if (!blob) blob = arquivo.getBlob();
  return 'data:' + (blob.getContentType() || 'image/jpeg') + ';base64,' + Utilities.base64Encode(blob.getBytes());
}

function salvarVistoria(ss, d) {
  const aba = obterAba(ss, 'Vistorias', COLUNAS_VISTORIA);
  d.pasta_fotos = pastaLote(d.assentamento, d.parcela || d.lote, d.nome_lote).getUrl();
  d.recebido_em = new Date();
  const cab = garantirColunas(aba, Object.keys(d));
  // CPF, RG, códigos e datas como texto (preserva zeros à esquerda e a formatação).
  const linha = cab.map(c => {
    const v = d[c];
    if (v === undefined || v === null) return '';
    if (typeof v === 'string' && /(cpf|rg|codigo|numero|matricula|processo|telefone|nascimento|_data|car_|ccir|sncr)/.test(c) && v !== '') return "'" + v;
    return v;
  });
  const n = procurarLinha(aba, cab.indexOf('uuid') + 1, d.uuid);
  if (n > 0) aba.getRange(n, 1, 1, linha.length).setValues([linha]);
  else aba.appendRow(linha);
}

/** Acrescenta ao cabeçalho as colunas que ainda não existem e retorna o cabeçalho completo. */
function garantirColunas(aba, chaves) {
  const ultima = Math.max(aba.getLastColumn(), 1);
  const cab = aba.getRange(1, 1, 1, ultima).getValues()[0].map(String).filter(String);
  const novas = chaves.filter(k => cab.indexOf(k) < 0);
  if (novas.length) {
    if (aba.getMaxColumns() < cab.length + novas.length) aba.insertColumnsAfter(aba.getMaxColumns(), cab.length + novas.length - aba.getMaxColumns());
    aba.getRange(1, cab.length + 1, 1, novas.length).setValues([novas]).setFontWeight('bold');
  }
  return cab.concat(novas);
}

function salvarHistorico(ss, itens) {
  if (!itens.length) return;
  const aba = obterAba(ss, 'Historico', COLUNAS_HISTORICO);
  const agora = new Date();
  const linhas = itens.map(h => [h.uuid_vistoria, h.campo, "'" + (h.anterior || ''), "'" + (h.novo || ''), h.usuario, h.quando, agora]);
  aba.getRange(aba.getLastRow() + 1, 1, linhas.length, COLUNAS_HISTORICO.length).setValues(linhas);
}

function salvarFoto(ss, d) {
  const aba = obterAba(ss, 'Fotos', COLUNAS_FOTO);
  const cab = garantirColunas(aba, COLUNAS_FOTO);
  const existente = procurarLinha(aba, cab.indexOf('uuid_foto') + 1, d.uuid_foto);
  if (existente > 0) return aba.getRange(existente, cab.indexOf('link') + 1).getValue();

  const pasta = pastaLote(d.assentamento, d.lote, d.nome_lote);
  const nome = 'Parcela ' + d.lote + ' - ' + (d.categoria ? d.categoria + ' - ' : '') + 'foto ' + d.ordem + (d.legenda ? ' - ' + d.legenda : '') + '.jpg';
  const blob = Utilities.newBlob(Utilities.base64Decode(d.base64), d.mime || 'image/jpeg', nome.replace(/[\\/:*?"<>|]/g, '_'));
  const arquivo = pasta.createFile(blob);
  arquivo.setDescription([d.legenda, d.latitude && d.longitude ? d.latitude + ', ' + d.longitude : '', d.tirada_em].filter(String).join(' | '));
  const valores = { uuid_foto: d.uuid_foto, uuid_vistoria: d.uuid_vistoria, assentamento: d.assentamento, lote: d.lote,
    categoria: d.categoria || '', ordem: d.ordem, legenda: d.legenda, latitude: d.latitude === null ? '' : d.latitude,
    longitude: d.longitude === null ? '' : d.longitude, tirada_em: d.tirada_em, arquivo: arquivo.getName(),
    link: arquivo.getUrl(), recebido_em: new Date() };
  aba.appendRow(cab.map(c => valores[c] === undefined ? '' : valores[c]));
  return arquivo.getUrl();
}

/** Grava a ficha PDF na pasta da parcela, substituindo a versão anterior da mesma vistoria. */
function salvarPdf(d) {
  const pasta = pastaLote(d.assentamento, d.lote, d.nome_lote);
  const nome = (d.nome || ('Ficha parcela ' + d.lote + '.pdf')).replace(/[\\/:*?"<>|]/g, '_');
  const antigos = pasta.getFilesByName(nome);
  while (antigos.hasNext()) antigos.next().setTrashed(true);
  const arquivo = pasta.createFile(Utilities.newBlob(Utilities.base64Decode(d.base64), 'application/pdf', nome));
  arquivo.setDescription('Ficha de vistoria · ' + d.uuid_vistoria);
  return arquivo.getUrl();
}

function obterAba(ss, nome, colunas) {
  let aba = ss.getSheetByName(nome);
  if (!aba) {
    aba = ss.insertSheet(nome);
    aba.appendRow(colunas);
    aba.setFrozenRows(1);
    aba.getRange(1, 1, 1, colunas.length).setFontWeight('bold');
  }
  return aba;
}

function procurarLinha(aba, coluna, valor) {
  const ultima = aba.getLastRow();
  if (ultima < 2) return -1;
  const valores = aba.getRange(2, coluna, ultima - 1, 1).getValues();
  for (let i = 0; i < valores.length; i++) if (valores[i][0] === valor) return i + 2;
  return -1;
}

function subpasta(pai, nome) {
  const it = pai.getFoldersByName(nome);
  return it.hasNext() ? it.next() : pai.createFolder(nome);
}

function pastaRaiz() {
  const props = PropertiesService.getScriptProperties();
  const id = props.getProperty('PASTA_RAIZ_ID');
  if (id) {
    try { return DriveApp.getFolderById(id); } catch (e) { /* recria abaixo */ }
  }
  const pasta = DriveApp.createFolder(PASTA_RAIZ);
  props.setProperty('PASTA_RAIZ_ID', pasta.getId());
  return pasta;
}

function pastaLote(assentamento, lote, nome) {
  const ass = subpasta(pastaRaiz(), assentamento || 'Sem assentamento');
  return subpasta(ass, ('Parcela ' + lote + (nome ? ' - ' + nome : '')).replace(/[\\/]/g, '-'));
}

function resposta(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}

/** Rode esta função uma vez pelo editor para autorizar o acesso ao Drive e criar as abas. */
function configurarInicial() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  obterAba(ss, 'Vistorias', COLUNAS_VISTORIA);
  obterAba(ss, 'Fotos', COLUNAS_FOTO);
  obterAba(ss, 'Historico', COLUNAS_HISTORICO);
  Logger.log('Pasta de fotos: ' + pastaRaiz().getUrl());
}

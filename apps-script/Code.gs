/**
 * Vistoria de Lotes: recebe os dados do app Android e grava no Google Drive.
 *
 * - Cada vistoria vira (ou atualiza) uma linha na aba "Vistorias" desta planilha.
 * - Cada foto vai para a pasta  Fotos Vistoria de Lotes / <Assentamento> / Lote <nº> - <nome>
 *   e ganha uma linha na aba "Fotos" com o link.
 *
 * Instalação: veja o README do repositório (seção "Configurar o Google Drive").
 */

// TROQUE esta senha e use a mesma no app (Configurações > Senha de envio).
const SENHA = 'troque-esta-senha';
const PASTA_RAIZ = 'Fotos Vistoria de Lotes';

const COLUNAS_VISTORIA = [
  'uuid', 'assentamento', 'lote', 'nome_lote', 'latitude', 'longitude', 'precisao_m',
  'proprietario', 'beneficiario_original', 'cpf', 'rg', 'documentos', 'numeros_documentos',
  'situacao', 'usos', 'casas', 'cisternas', 'pocos_cacimbas', 'currais_apriscos',
  'galpoes_depositos', 'outras_construcoes', 'n_fotos', 'pasta_fotos', 'observacoes', 'tecnico',
  'criado_em', 'atualizado_em', 'recebido_em',
];
const COLUNAS_FOTO = [
  'uuid_foto', 'uuid_vistoria', 'assentamento', 'lote', 'ordem', 'legenda',
  'latitude', 'longitude', 'tirada_em', 'arquivo', 'link', 'recebido_em',
];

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
      default:
        return resposta({ ok: false, erro: 'Ação desconhecida' });
    }
  } catch (err) {
    return resposta({ ok: false, erro: String(err) });
  } finally {
    lock.releaseLock();
  }
}

function doGet() {
  return resposta({ ok: true, info: 'Vistoria de Lotes: use o app para enviar dados.' });
}

function salvarVistoria(ss, d) {
  const aba = obterAba(ss, 'Vistorias', COLUNAS_VISTORIA);
  d.pasta_fotos = pastaLote(d.assentamento, d.lote, d.nome_lote).getUrl();
  d.recebido_em = new Date();
  // CPF/RG como texto para não perder zeros à esquerda.
  if (d.cpf) d.cpf = "'" + d.cpf;
  if (d.rg) d.rg = "'" + d.rg;
  const linha = COLUNAS_VISTORIA.map(c => (d[c] === undefined || d[c] === null) ? '' : d[c]);
  const n = procurarLinha(aba, 1, d.uuid);
  if (n > 0) aba.getRange(n, 1, 1, linha.length).setValues([linha]);
  else aba.appendRow(linha);
}

function salvarFoto(ss, d) {
  const aba = obterAba(ss, 'Fotos', COLUNAS_FOTO);
  const existente = procurarLinha(aba, 1, d.uuid_foto);
  if (existente > 0) return aba.getRange(existente, COLUNAS_FOTO.indexOf('link') + 1).getValue();

  const pasta = pastaLote(d.assentamento, d.lote, d.nome_lote);
  const nome = 'Lote ' + d.lote + ' - foto ' + d.ordem + (d.legenda ? ' - ' + d.legenda : '') + '.jpg';
  const blob = Utilities.newBlob(Utilities.base64Decode(d.base64), d.mime || 'image/jpeg', nome.replace(/[\\/:*?"<>|]/g, '_'));
  const arquivo = pasta.createFile(blob);
  arquivo.setDescription([d.legenda, d.latitude && d.longitude ? d.latitude + ', ' + d.longitude : '', d.tirada_em].filter(String).join(' | '));
  aba.appendRow([d.uuid_foto, d.uuid_vistoria, d.assentamento, d.lote, d.ordem, d.legenda,
    d.latitude === null ? '' : d.latitude, d.longitude === null ? '' : d.longitude,
    d.tirada_em, arquivo.getName(), arquivo.getUrl(), new Date()]);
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
  return subpasta(ass, ('Lote ' + lote + (nome ? ' - ' + nome : '')).replace(/[\\/]/g, '-'));
}

function resposta(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}

/** Rode esta função uma vez pelo editor para autorizar o acesso ao Drive e criar as abas. */
function configurarInicial() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  obterAba(ss, 'Vistorias', COLUNAS_VISTORIA);
  obterAba(ss, 'Fotos', COLUNAS_FOTO);
  Logger.log('Pasta de fotos: ' + pastaRaiz().getUrl());
}

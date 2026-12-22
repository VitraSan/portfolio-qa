const $ = (s, dentro = document) => dentro.querySelector(s);
const CHAVE = 'caca-ao-bug';
const SITUACAO = { OK: 'OK', ATENCAO: 'ATENÇÃO', PARAR: 'PARAR' };
const CAMPOS = [
  ['turno', 'Turno', (v) => `${v}º`],
  ['diaDeProducao', 'Dia de produção', (v) => data(v)],
  ['minutos', 'Duração', (v) => `${v} min`],
  ['refugoPorCento', 'Refugo', (v) => `${v.toLocaleString('pt-BR', { minimumFractionDigits: 1 })}%`],
  ['situacao', 'Situação', (v) => SITUACAO[v]],
  ['pecasEsperadas', 'Peças esperadas', (v) => String(v)],
];

// versão -> { tentativas: [{ entrada, resultado }], achado }
const jogo = JSON.parse(localStorage.getItem(CHAVE) ?? '{}');
let atual = 1;
let total = 0;

const data = (iso) => iso.split('-').reverse().join('/');
const versao = (n) => (jogo[n] ??= { tentativas: [], achado: null });
const guardar = () => localStorage.setItem(CHAVE, JSON.stringify(jogo));

function criar(tag, texto, classe) {
  const el = document.createElement(tag);
  if (texto !== undefined) el.textContent = texto;
  if (classe) el.className = classe;
  return el;
}

function emTexto(r) {
  return r.recusa ? `Recusado: ${r.recusa}` : CAMPOS.map(([campo, nome, formato]) => `${nome}: ${formato(r[campo])}`).join(' · ');
}

function tabela(obtido, esperado) {
  const t = criar('table');
  const cabecalho = criar('tr');
  cabecalho.append(criar('th', 'Campo'), criar('th', 'Resposta'), ...(esperado ? [criar('th', 'Esperado')] : []));
  t.append(cabecalho);
  const linha = (nome, a, b) => {
    const tr = criar('tr', undefined, esperado && a !== b ? 'diferente' : '');
    tr.append(criar('td', nome), criar('td', a), ...(esperado ? [criar('td', b)] : []));
    t.append(tr);
  };
  if (obtido.recusa || esperado?.recusa) {
    linha('Resultado', emTexto(obtido), esperado && emTexto(esperado));
  } else {
    CAMPOS.forEach(([campo, nome, formato]) => linha(nome, formato(obtido[campo]), esperado && formato(esperado[campo])));
  }
  return t;
}

function relato(n, { entrada: e, resultado }, achado) {
  return [
    `**[Apontamento] ${achado.descricao}**`, '',
    `Versão ${n} · frequência: sempre`, '',
    '## Passos para reproduzir',
    `1. Informar data ${data(e.data)}, início ${e.inicio}, fim ${e.fim}, ${e.boas} peças boas, ${e.refugo} de refugo e meta de ${e.meta} por hora.`,
    '2. Enviar.', '',
    '## Resultado esperado', emTexto(achado.esperado), '',
    '## Resultado obtido', emTexto(resultado), '',
  ].join('\n');
}

function desenhar() {
  const v = versao(atual);
  $('#numero').textContent = atual;
  $('#versoes').replaceChildren(...Array.from({ length: total }, (_, i) => {
    const n = i + 1;
    const b = criar('button', versao(n).achado ? `${n} ✓` : String(n));
    b.type = 'button';
    b.setAttribute('aria-label', `Versão ${n}${versao(n).achado ? ', defeito encontrado' : ''}`);
    if (n === atual) b.setAttribute('aria-current', 'true');
    b.addEventListener('click', () => {
      atual = n;
      $('#dica').textContent = '';
      desenhar();
      $(`#versoes button:nth-child(${n})`).focus();
    });
    return b;
  }));
  const achados = Array.from({ length: total }, (_, i) => versao(i + 1)).filter((x) => x.achado).length;
  $('#placar').textContent = achados === total ? `Todos os ${total} defeitos encontrados!` : `${achados} de ${total} defeitos`;

  const saida = $('#saida');
  saida.replaceChildren();
  const ultima = v.tentativas.at(-1);
  if (v.achado) {
    const reveladora = v.tentativas[v.achado.tentativa];
    const copiar = criar('button', 'Copiar relato do defeito');
    copiar.type = 'button';
    copiar.addEventListener('click', async () => {
      await navigator.clipboard.writeText(relato(atual, reveladora, v.achado));
      copiar.textContent = 'Copiado';
    });
    const n = v.achado.tentativa + 1;
    saida.append(criar('p', `Achou! ${v.achado.descricao}`, 'achou'),
      criar('p', `Técnica: ${v.achado.tecnica} · ${n} ${n === 1 ? 'tentativa' : 'tentativas'}`),
      tabela(reveladora.resultado, v.achado.esperado), copiar);
  } else if (ultima) {
    saida.append(criar('p', 'Esta resposta está de acordo com a especificação. Tente outra entrada.'), tabela(ultima.resultado));
  }
  $('#tentativas').replaceChildren(...v.tentativas.toReversed().map(({ entrada: e, resultado }) => {
    const tr = criar('tr');
    tr.append(...[data(e.data), e.inicio, e.fim, e.boas, e.refugo, e.meta, emTexto(resultado)].map((x) => criar('td', x)));
    return tr;
  }));
}

function erro(texto) {
  $('#saida').replaceChildren(criar('p', texto, 'erro'));
}

$('#entrada').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const n = atual;
  const entrada = Object.fromEntries(new FormData(ev.target));
  for (const campo of ['boas', 'refugo', 'meta']) entrada[campo] = Number(entrada[campo]);
  try {
    const resposta = await fetch(`api/versoes/${n}/tentativas`, {
      method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(entrada),
    });
    const corpo = await resposta.json();
    if (!resposta.ok) {
      erro(corpo.detail);
      return;
    }
    const v = versao(n);
    v.tentativas.push({ entrada, resultado: corpo.resultado });
    if (corpo.achado && !v.achado) v.achado = { ...corpo.achado, tentativa: v.tentativas.length - 1 };
    guardar();
    desenhar();
  } catch {
    erro('Sem conexão com o servidor.');
  }
});

$('#pedir-dica').addEventListener('click', async () => {
  $('#dica').textContent = (await (await fetch(`api/versoes/${atual}/dica`)).json()).dica;
});

total = await (await fetch('api/versoes')).json();
desenhar();

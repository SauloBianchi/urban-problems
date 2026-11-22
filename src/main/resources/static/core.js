/* Cidade Ativa - nucleo do front (sem dependencias externas).
   Cada pagina chama CA.init({ auth, shell, active }) e depois usa os helpers abaixo. */
(function () {
  'use strict';

  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
  const esc = v => String(v == null ? '' : v).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* ---------------- icones (SVG embutido, sem fonte de icones) ---------------- */
  const ICONS = {
    pin: '<path d="M21 10c0 7-9 13-9 13S3 17 3 10a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>',
    bell: '<path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/>',
    user: '<path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
    users: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8"/>',
    logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    search: '<circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/>',
    check: '<path d="M20 6 9 17l-5-5"/>',
    checkcircle: '<path d="M22 11.1V12a10 10 0 1 1-5.9-9.1"/><path d="m9 11 3 3L22 4"/>',
    clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
    alert: '<path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><path d="M12 9v4M12 17h.01"/>',
    x: '<path d="M18 6 6 18M6 6l12 12"/>',
    chevright: '<path d="m9 18 6-6-6-6"/>',
    chevdown: '<path d="m6 9 6 6 6-6"/>',
    arrow: '<path d="M5 12h14M12 5l7 7-7 7"/>',
    file: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M8 13h8M8 17h6"/>',
    eye: '<path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
    eyeoff: '<path d="M17.9 17.9A10.1 10.1 0 0 1 12 19c-6.4 0-10-7-10-7a18.5 18.5 0 0 1 5.1-5.9M9.9 4.2A9.1 9.1 0 0 1 12 4c6.4 0 10 7 10 7a18.5 18.5 0 0 1-2.2 3.2"/><path d="M14.1 14.1a3 3 0 1 1-4.2-4.2M1 1l22 22"/>',
    mail: '<rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 7-10 6L2 7"/>',
    lock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
    camera: '<path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/>',
    tag: '<path d="M20.6 13.4 13.4 20.6a2 2 0 0 1-2.8 0L2 12V2h10l8.6 8.6a2 2 0 0 1 0 2.8z"/><path d="M7 7h.01"/>',
    grid: '<rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/>',
    clipboard: '<path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/><rect x="8" y="2" width="8" height="4" rx="1"/>',
    chart: '<path d="M18 20V10M12 20V4M6 20v-6"/>',
    help: '<circle cx="12" cy="12" r="10"/><path d="M9.1 9a3 3 0 0 1 5.8 1c0 2-3 3-3 3M12 17h.01"/>',
    shield: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>',
    message: '<path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>',
    thumbs: '<path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.3a2 2 0 0 0 2-1.7l1.4-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"/>',
    list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
    menu: '<path d="M3 6h18M3 12h18M3 18h18"/>',
    map: '<path d="m1 6 7-3 8 3 7-3v15l-7 3-8-3-7 3z"/><path d="M8 3v15M16 6v15"/>',
    trash: '<path d="M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2m3 0v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/>',
    edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z"/>',
    external: '<path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6M15 3h6v6M10 14 21 3"/>',
    target: '<circle cx="12" cy="12" r="3"/><circle cx="12" cy="12" r="8"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3"/>',
    building: '<path d="M3 21h18M5 21V7l7-4 7 4v14M9 21v-6h6v6"/>',
    wrench: '<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.8-3.8a6 6 0 0 1-7.9 7.9l-6.9 6.9a2.1 2.1 0 0 1-3-3l6.9-6.9a6 6 0 0 1 7.9-7.9z"/>',
    box: '<path d="M21 8 12 3 3 8v8l9 5 9-5z"/><path d="m3 8 9 5 9-5M12 13v8"/>',
    road: '<path d="M4 21 8 3M20 21 16 3M12 4v3M12 11v3M12 18v3"/>',
    bulb: '<path d="M9 18h6M10 22h4"/><path d="M12 2a7 7 0 0 0-4 12.7c.6.5 1 1.3 1 2.3h6c0-1 .4-1.8 1-2.3A7 7 0 0 0 12 2z"/>',
    traffic: '<rect x="8" y="2" width="8" height="20" rx="3"/><circle cx="12" cy="7" r="1.2"/><circle cx="12" cy="12" r="1.2"/><circle cx="12" cy="17" r="1.2"/>',
    tree: '<path d="M12 22v-5"/><path d="M12 17a5 5 0 0 0 4-8 4 4 0 0 0-8 0 5 5 0 0 0 4 8z"/>',
    drop: '<path d="M12 2.7s6 6.1 6 10.3a6 6 0 0 1-12 0c0-4.2 6-10.3 6-10.3z"/>'
  };
  // nomes do Material Symbols guardados na categoria -> icone local
  const CAT_ICON = { construction: 'wrench', lightbulb: 'bulb', traffic: 'traffic', delete: 'trash', park: 'tree', water_drop: 'drop' };

  function icon(name, size) {
    const s = size || 20;
    return '<svg class="ic" width="' + s + '" height="' + s + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + (ICONS[name] || ICONS.tag) + '</svg>';
  }
  const catIcon = (materialName, size) => icon(CAT_ICON[materialName] || (ICONS[materialName] ? materialName : 'tag'), size);

  const LOGO = '<svg width="32" height="32" viewBox="0 0 32 32" aria-hidden="true"><path d="M16 2.2 28 9.1v13.8L16 29.8 4 22.9V9.1z" fill="#0b1320" stroke="#06b6d4" stroke-width="1.6" stroke-linejoin="round"/><circle cx="16" cy="16" r="6.2" fill="none" stroke="#06b6d4" stroke-width="1.3" stroke-dasharray="2.2 2.2"/><circle cx="16" cy="16" r="2.4" fill="#4cd7f6"/><path d="M16 7.6v3M16 21.4v3M7.6 16h3M21.4 16h3" stroke="#06b6d4" stroke-width="1.4" stroke-linecap="round"/><circle cx="25" cy="6.6" r="2.4" fill="#f87171"/></svg>';

  /* ---------------- estado e API ---------------- */
  const state = { me: null, categorias: [], catPorCodigo: {} };

  class ApiError extends Error {
    constructor(message, status, detalhes) { super(message); this.status = status; this.detalhes = detalhes || []; }
  }

  function irParaLogin() {
    const atual = location.pathname.replace(/^\//, '') + location.search;
    location.href = 'login.html?next=' + encodeURIComponent(atual);
  }

  // opts: method, body (JSON), form (FormData), redirect (false = nao ir para o login em 401)
  async function api(path, opts) {
    const o = opts || {};
    const init = { method: o.method || 'GET', credentials: 'same-origin', headers: {} };
    if (o.form) {
      init.body = o.form;
    } else if (o.body !== undefined) {
      init.headers['Content-Type'] = 'application/json';
      init.body = JSON.stringify(o.body);
    }
    let r;
    try {
      r = await fetch(path, init);
    } catch (e) {
      throw new ApiError('Não foi possível falar com o servidor. Confira se o sistema está rodando.', 0);
    }
    if (r.status === 401 && o.redirect !== false) { irParaLogin(); return new Promise(function () {}); }
    if (r.status === 204) return null;
    const json = (r.headers.get('content-type') || '').indexOf('json') >= 0 ? await r.json().catch(function () { return null; }) : null;
    if (!r.ok) {
      const padrao = r.status === 403 ? 'Você não tem permissão para fazer isso.' : 'Erro ' + r.status + ' ao falar com o servidor.';
      throw new ApiError((json && json.mensagem) || padrao, r.status, json && json.detalhes);
    }
    return json;
  }

  // texto unico para mostrar ao usuario (mensagem + detalhes dos campos)
  const erroTexto = e => (e && e.message ? e.message : 'Algo deu errado.') + (e && e.detalhes && e.detalhes.length ? ' ' + e.detalhes.join(' ') : '');

  /* ---------------- avisos e confirmacao ---------------- */
  function toast(msg, tipo) {
    let box = $('.toasts');
    if (!box) { box = document.createElement('div'); box.className = 'toasts'; box.setAttribute('role', 'status'); document.body.appendChild(box); }
    const t = document.createElement('div');
    t.className = 'toast ' + (tipo || 'ok');
    t.textContent = msg;
    box.appendChild(t);
    setTimeout(function () { t.remove(); }, tipo === 'erro' ? 6500 : 3500);
  }

  function confirmar(o) {
    return new Promise(function (resolve) {
      const back = document.createElement('div');
      back.className = 'modal-back';
      back.innerHTML = '<div class="modal" role="dialog" aria-modal="true"><h3>' + esc(o.titulo) + '</h3><p>' + esc(o.texto || '') + '</p>' +
        '<div class="actions"><button class="btn" data-r="0">' + esc(o.cancelar || 'Cancelar') + '</button>' +
        '<button class="btn ' + (o.perigo ? 'danger' : 'primary') + '" data-r="1">' + esc(o.ok || 'Confirmar') + '</button></div></div>';
      function fechar(v) { document.removeEventListener('keydown', tecla); back.remove(); resolve(v); }
      function tecla(ev) { if (ev.key === 'Escape') fechar(false); }
      back.addEventListener('click', function (ev) {
        if (ev.target === back) return fechar(false);
        const b = ev.target.closest('button[data-r]');
        if (b) fechar(b.dataset.r === '1');
      });
      document.addEventListener('keydown', tecla);
      document.body.appendChild(back);
      $('button[data-r="1"]', back).focus();
    });
  }


  // Janela com campos (texto, senha, select, textarea). Devolve { campo: valor } ou null se cancelar.
  // campos: [{ id, label, tipo, valor, ph, dica, req, opcoes:[{v,t}] }]; validar(valores) pode devolver um texto de erro.
  function formModal(o) {
    return new Promise(function (resolve) {
      const back = document.createElement('div');
      back.className = 'modal-back';
      const campos = (o.campos || []).map(function (c) {
        const v = c.valor == null ? '' : c.valor;
        let ctl;
        if (c.tipo === 'select') {
          ctl = '<select class="select" id="fm-' + c.id + '">' + c.opcoes.map(function (op) {
            return '<option value="' + esc(op.v) + '"' + (String(op.v) === String(v) ? ' selected' : '') + '>' + esc(op.t) + '</option>';
          }).join('') + '</select>';
        } else if (c.tipo === 'multi') {
          // varias opcoes marcaveis, agrupadas por op.g (ex.: grupo da categoria); valor = lista de op.v selecionados
          const sel = Array.isArray(c.valor) ? c.valor : [];
          let ultimo = null;
          ctl = '<div class="multi" id="fm-' + c.id + '">' + c.opcoes.map(function (op) {
            const cab = op.g && op.g !== ultimo ? '<div class="multi-g">' + esc(op.g) + '</div>' : '';
            ultimo = op.g || ultimo;
            return cab + '<label class="multi-i"><input type="checkbox" value="' + esc(op.v) + '"' + (sel.indexOf(op.v) >= 0 ? ' checked' : '') + '><span>' + esc(op.t) + '</span></label>';
          }).join('') + '</div>';
        } else if (c.tipo === 'textarea') {
          ctl = '<textarea class="textarea" id="fm-' + c.id + '" placeholder="' + esc(c.ph || '') + '">' + esc(v) + '</textarea>';
        } else {
          ctl = '<input class="input" id="fm-' + c.id + '" type="' + (c.tipo || 'text') + '" value="' + esc(v) + '" placeholder="' + esc(c.ph || '') + '" autocomplete="off">';
        }
        const caixa = c.tipo === 'multi' ? 'div' : 'label'; // rotulos das opcoes nao podem ficar dentro de outro rotulo
        return '<' + caixa + ' class="field"><span class="label">' + esc(c.label) + '</span>' + ctl + (c.dica ? '<div class="hint">' + esc(c.dica) + '</div>' : '') + '</' + caixa + '>';
      }).join('');
      back.innerHTML = '<form class="modal" role="dialog" aria-modal="true" novalidate><h3>' + esc(o.titulo) + '</h3>' +
        (o.texto ? '<p>' + esc(o.texto) + '</p>' : '<div class="spacer"></div>') + campos +
        '<div id="fm-erro" class="alert danger mt-12" role="alert" hidden></div>' +
        '<div class="actions mt-20"><button type="button" class="btn" data-r="0">Cancelar</button>' +
        '<button type="submit" class="btn ' + (o.perigo ? 'danger' : 'primary') + '">' + esc(o.ok || 'Salvar') + '</button></div></form>';
      function fechar(v) { document.removeEventListener('keydown', tecla); back.remove(); resolve(v); }
      function tecla(ev) { if (ev.key === 'Escape') fechar(null); }
      back.addEventListener('click', function (ev) {
        if (ev.target === back || ev.target.closest('[data-r="0"]')) fechar(null);
      });
      back.querySelector('form').addEventListener('submit', function (ev) {
        ev.preventDefault();
        const vals = {};
        (o.campos || []).forEach(function (c) {
          vals[c.id] = c.tipo === 'multi'
            ? Array.prototype.map.call(back.querySelectorAll('#fm-' + c.id + ' input:checked'), function (i) { return i.value; })
            : back.querySelector('#fm-' + c.id).value.trim();
        });
        let erro = '';
        (o.campos || []).forEach(function (c) { if (!erro && c.req && !vals[c.id]) erro = 'Preencha: ' + c.label.toLowerCase() + '.'; });
        if (!erro && o.validar) erro = o.validar(vals) || '';
        const caixa = back.querySelector('#fm-erro');
        if (erro) { caixa.textContent = erro; caixa.hidden = false; return; }
        fechar(vals);
      });
      document.addEventListener('keydown', tecla);
      document.body.appendChild(back);
      const primeiro = back.querySelector('input,select,textarea');
      (primeiro || back.querySelector('button[type="submit"]')).focus();
    });
  }

  /* ---------------- formatadores ---------------- */
  const proto = id => '#URB-' + String(id).padStart(4, '0');
  const dia = iso => (iso ? new Date(String(iso).slice(0, 10) + 'T00:00:00').toLocaleDateString('pt-BR') : '');
  const diaHora = iso => (iso ? new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' }) : '');
  const primeiroNome = n => String(n || '').trim().split(/\s+/)[0] || '';
  const iniciais = n => String(n || '?').trim().split(/\s+/).slice(0, 2).map(p => p[0]).join('').toUpperCase();

  const STATUS = {
    ABERTA: { t: 'Aberta', c: 'info', etapa: 1 },
    EM_ANDAMENTO: { t: 'Em andamento', c: 'warn', etapa: 2 },
    ATRASADA: { t: 'Atrasada', c: 'danger', etapa: 2 },
    ENCERRADA: { t: 'Encerrada', c: 'ok', etapa: 3 }
  };
  const PRIO = { ALTA: 'Alta', MEDIA: 'Média', BAIXA: 'Baixa' };
  const statusHtml = st => '<span class="status ' + (STATUS[st] ? STATUS[st].c : 'info') + '">' + esc(STATUS[st] ? STATUS[st].t : st) + '</span>';
  const prioHtml = p => '<span class="prio' + (PRIO[p] ? ' ' + String(p).toLowerCase() : '') + '">Prioridade ' + esc((PRIO[p] || p || '').toLowerCase()) + '</span>';

  // texto e situacao do prazo de uma solicitacao
  function prazoInfo(s) {
    if (s.status === 'ENCERRADA') return { txt: 'Concluída', atraso: false };
    // diferenca em dias de calendario (o prazo vale ate o fim do proprio dia)
    const hoje = new Date(); hoje.setHours(0, 0, 0, 0);
    const d = Math.round((new Date(String(s.prazo).slice(0, 10) + 'T00:00:00') - hoje) / 864e5);
    if (d < 0) return { txt: 'Venceu há ' + (-d) + (d === -1 ? ' dia' : ' dias'), atraso: true };
    if (d === 0) return { txt: 'Vence hoje', atraso: false };
    return { txt: 'Prazo: ' + d + (d === 1 ? ' dia' : ' dias'), atraso: false };
  }

  // linha de acompanhamento: Registrada > Em analise > Em atendimento > Concluida
  function trackerHtml(status) {
    const nomes = ['Registrada', 'Em análise', 'Em atendimento', 'Concluída'];
    const atual = status === 'ENCERRADA' ? 3 : status === 'ABERTA' ? 1 : 2;
    return '<div class="tracker' + (status === 'ATRASADA' ? ' late' : '') + '">' + nomes.map(function (n, i) {
      const cls = i < atual ? 'done' : i === atual ? 'now' : '';
      return '<div class="step ' + cls + '"><div class="dot">' + (i < atual ? icon('check', 14) : '') + '</div>' + n + '</div>';
    }).join('') + '</div>';
  }

  /* ---------------- mascaras de formulario ---------------- */
  function maskCpf(v) {
    const d = String(v).replace(/\D/g, '').slice(0, 11);
    return d.replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d{1,2})$/, '$1-$2');
  }
  function maskTel(v) {
    const d = String(v).replace(/\D/g, '').slice(0, 11);
    if (d.length <= 2) return d.length ? '(' + d : '';
    if (d.length <= 6) return '(' + d.slice(0, 2) + ') ' + d.slice(2);
    if (d.length <= 10) return '(' + d.slice(0, 2) + ') ' + d.slice(2, 6) + '-' + d.slice(6);
    return '(' + d.slice(0, 2) + ') ' + d.slice(2, 7) + '-' + d.slice(7);
  }
  function aplicarMascara(input, fn) {
    input.addEventListener('input', function () { input.value = fn(input.value); });
  }

  /* ---------------- categorias (vem do servidor) ---------------- */
  async function carregarCategorias() {
    try {
      const lista = await api('/categorias', { redirect: false });
      state.categorias = lista;
      state.catPorCodigo = {};
      lista.forEach(function (c) { state.catPorCodigo[c.codigo] = c; });
    } catch (e) { /* sem categorias: as telas mostram o codigo */ }
    return state.categorias;
  }
  const catNome = cod => (state.catPorCodigo[cod] ? state.catPorCodigo[cod].nome : cod);
  const catIconeDe = cod => catIcon(state.catPorCodigo[cod] ? state.catPorCodigo[cod].icone : 'tag', 18);
  // Grupo de exibicao de uma categoria (sem grupo = "Outros")
  const grupoDe = cod => (state.catPorCodigo[cod] && state.catPorCodigo[cod].grupo) || 'Outros';
  // [{ grupo, itens }]: grupos em ordem alfabetica ("Outros" por ultimo) e categorias em ordem alfabetica dentro de cada um
  function agruparCategorias(lista) {
    const mapa = {};
    lista.forEach(c => { const g = c.grupo || 'Outros'; (mapa[g] = mapa[g] || []).push(c); });
    return Object.keys(mapa)
      .sort((a, b) => (a === 'Outros') - (b === 'Outros') || a.localeCompare(b, 'pt-BR'))
      .map(g => ({ grupo: g, itens: mapa[g].slice().sort((x, y) => x.nome.localeCompare(y.nome, 'pt-BR')) }));
  }


  /* ---------------- mapa (Leaflet pelo cdnjs; sem internet a pagina segue sem o mapa) ---------------- */
  // Centro inicial do mapa quando nao ha localizacao: ajuste aqui para a cidade do projeto, ex.: [-23.55, -46.63]
  const MAPA = { centro: [-14.235, -51.925], zoom: 4 };
  const STATUS_COR = { ABERTA: '#38bdf8', EM_ANDAMENTO: '#f59e0b', ATRASADA: '#ef4444', ENCERRADA: '#10b981' };
  let leafletPromessa = null;

  function carregarLeaflet() {
    if (window.L && window.L.map) return Promise.resolve(window.L);
    if (leafletPromessa) return leafletPromessa;
    leafletPromessa = new Promise(function (resolve) {
      const css = document.createElement('link');
      css.rel = 'stylesheet';
      css.href = 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css';
      document.head.appendChild(css);
      const js = document.createElement('script');
      js.src = 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js';
      js.onload = function () { resolve(window.L || null); };
      js.onerror = function () { resolve(null); };
      document.head.appendChild(js);
      setTimeout(function () { resolve(window.L || null); }, 9000);
    });
    return leafletPromessa;
  }

  // devolve { L, mapa } ou null (e escreve um aviso no lugar do mapa)
  async function criarMapa(el, o) {
    const op = o || {};
    const L = await carregarLeaflet();
    if (!L) {
      el.innerHTML = '<div class="map-off">' + icon('map', 28) + '<p>O mapa precisa de internet e não carregou.<br>O restante da página funciona normalmente.</p></div>';
      return null;
    }
    const mapa = L.map(el).setView(op.centro || MAPA.centro, op.zoom || MAPA.zoom);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap' }).addTo(mapa);
    return { L: L, mapa: mapa };
  }
  const pinIcon = (L, cor) => L.divIcon({ className: '', html: '<span class="pin' + (cor === STATUS_COR.ATRASADA ? ' late' : '') + '" style="--c:' + cor + '"></span>', iconSize: [22, 22], iconAnchor: [11, 11] });

  /* ---------------- cabecalho (munícipe e público) e barra lateral (equipe) ---------------- */
  const BRAND_T = '<span class="brand-t">Cidade <b>Ativa</b></span>';
  const NAV_PUBLICO = [
    { id: 'inicio', href: 'index.html', t: 'Início' },
    { id: 'comunidade', href: 'comunidade.html', t: 'Comunidade' },
    { id: 'minhas', href: 'minhas-solicitacoes.html', t: 'Minhas ocorrências', logado: true },
    { id: 'meubairro', href: 'meu-bairro.html', t: 'Meu bairro', logado: true },
    { id: 'obras', href: 'obras.html', t: 'Obras', logado: true },
    { id: 'avisos', href: 'avisos.html', t: 'Avisos', logado: true },
    { id: 'servicos', href: 'servicos.html', t: 'Serviços', logado: true },
    { id: 'equipamentos', href: 'equipamentos.html', t: 'Equipamentos', logado: true },
    { id: 'ajuda', href: 'ajuda.html', t: 'Ajuda' }
  ];
  const NAV_EQUIPE = [
    { id: 'painel', href: 'painel.html', t: 'Visão geral', i: 'grid' },
    { id: 'ocorrencias', href: 'ocorrencias.html', t: 'Ocorrências', i: 'clipboard' },
    { id: 'pessoas', href: 'pessoas.html', t: 'Pessoas', i: 'users' },
    { g: 'Cadastros' },
    { id: 'categorias', href: 'categorias.html', t: 'Categorias', i: 'tag' },
    { id: 'bairros', href: 'bairros.html', t: 'Bairros', i: 'map' },
    { id: 'secretarias', href: 'secretarias.html', t: 'Secretarias', i: 'building' },
    { id: 'equipes', href: 'equipes.html', t: 'Equipes', i: 'users' },
    { g: 'Cidade' },
    { id: 'obras', href: 'obras.html', t: 'Obras', i: 'wrench' },
    { id: 'equipamentos', href: 'equipamentos.html', t: 'Equipamentos', i: 'pin' },
    { id: 'programacao', href: 'programacao.html', t: 'Programação', i: 'clock' },
    { id: 'avisos', href: 'avisos.html', t: 'Avisos', i: 'alert' },
    { id: 'servicos', href: 'servicos.html', t: 'Serviços', i: 'clipboard' },
    { id: 'infraestrutura', href: 'infraestrutura.html', t: 'Infraestrutura', i: 'road' },
    { id: 'fiscalizacoes', href: 'fiscalizacoes.html', t: 'Fiscalizações', i: 'eye' },
    { id: 'documentos', href: 'documentos.html', t: 'Documentos', i: 'file' },
    { id: 'materiais', href: 'materiais.html', t: 'Materiais', i: 'box' },
    { g: 'Análise' },
    { id: 'relatorios', href: 'relatorios.html', t: 'Relatórios', i: 'chart' },
    { id: 'dashboard', href: 'dashboard.html', t: 'Dashboard', i: 'chart' }
  ];

  function contaHtml() {
    const me = state.me;
    return '<div class="menu-wrap" data-menu><button class="account-btn" data-menu-btn aria-haspopup="true">' +
      '<span class="avatar">' + esc(iniciais(me.nome)) + '</span><span>' + esc(primeiroNome(me.nome)) + '</span>' + icon('chevdown', 16) + '</button>' +
      '<div class="menu" hidden><div class="who"><b>' + esc(me.nome) + '</b><span>' + esc(me.admin ? 'Equipe da prefeitura' : 'Munícipe') + '</span></div><div class="sep"></div>' +
      '<a href="perfil.html">' + icon('user', 18) + ' Meu perfil</a>' +
      (me.admin ? '<a href="painel.html">' + icon('building', 18) + ' Painel da prefeitura</a>' : '') +
      '<div class="sep"></div><button class="item" data-sair>' + icon('logout', 18) + ' Sair</button></div></div>';
  }

  function sinoHtml() {
    return '<div class="menu-wrap" data-menu><button class="icon-btn" data-menu-btn aria-label="Notificações">' + icon('bell', 20) + '<span class="badge-dot" id="sino-n" hidden></span></button>' +
      '<div class="menu notif-menu" hidden><div class="notif-head"><b>Notificações</b><button class="btn text sm" id="sino-todas">Marcar todas como lidas</button></div>' +
      '<div class="notif-list" id="sino-lista"><div class="notif-empty">Carregando…</div></div>' +
      '<div class="notif-foot"><a href="notificacoes.html">Ver todas</a></div></div></div>';
  }

  function ativarMenus() {
    document.addEventListener('click', function (ev) {
      const btn = ev.target.closest('[data-menu-btn]');
      $$('[data-menu]').forEach(function (w) {
        const menu = $('.menu', w);
        if (btn && w.contains(btn)) menu.hidden = !menu.hidden; else if (!w.contains(ev.target)) menu.hidden = true;
        const b = $('[data-menu-btn]', w); if (b) b.setAttribute('aria-expanded', String(!menu.hidden));
      });
      if (ev.target.closest('[data-sair]')) sair();
    });
    document.addEventListener('keydown', function (ev) {
      if (ev.key === 'Escape') $$('[data-menu] .menu').forEach(function (m) { m.hidden = true; });
    });
  }

  async function sair() {
    try { await api('/auth/logout', { method: 'POST', redirect: false }); } catch (e) { /* segue para a tela inicial */ }
    location.href = 'index.html';
  }

  async function atualizarSino() {
    const badge = $('#sino-n'), lista = $('#sino-lista');
    if (!badge) return;
    try {
      const d = await api('/notificacoes', { redirect: false });
      badge.hidden = !d.naoLidas;
      badge.textContent = d.naoLidas > 99 ? '99+' : d.naoLidas;
      lista.innerHTML = d.itens.length ? d.itens.slice(0, 6).map(function (n) {
        return '<a class="notif-item' + (n.lida ? '' : ' new') + '" href="detalhe.html?id=' + n.solicitacaoId + '" data-nid="' + n.id + '">' + esc(n.texto) + '<small>' + esc(diaHora(n.data)) + '</small></a>';
      }).join('') : '<div class="notif-empty">Você não tem notificações.</div>';
    } catch (e) { lista.innerHTML = '<div class="notif-empty">Não foi possível carregar.</div>'; }
  }

  function ativarSino() {
    atualizarSino();
    setInterval(atualizarSino, 60000);
    const todas = $('#sino-todas');
    if (todas) todas.addEventListener('click', async function () {
      try { await api('/notificacoes/lidas', { method: 'POST' }); atualizarSino(); } catch (e) { toast(erroTexto(e), 'erro'); }
    });
    const lista = $('#sino-lista');
    if (lista) lista.addEventListener('click', function (ev) {
      const a = ev.target.closest('[data-nid]');
      if (a) api('/notificacoes/' + a.dataset.nid + '/lida', { method: 'POST' }).catch(function () {});
    });
  }

  // telas pequenas: o botao abre/fecha o menu (painel no topo, ou a lateral da equipe com um fundo que fecha ao tocar)
  function ativarNavMovel(alvo, botao, comFundo) {
    if (!alvo || !botao) return;
    let fundo = null;
    function abrir(sim) {
      alvo.classList.toggle('open', sim);
      botao.setAttribute('aria-expanded', String(sim));
      botao.setAttribute('aria-label', sim ? 'Fechar menu' : 'Abrir menu');
      if (comFundo) {
        if (sim && !fundo) { fundo = document.createElement('div'); fundo.className = 'scrim'; fundo.addEventListener('click', function () { abrir(false); }); document.body.appendChild(fundo); }
        if (!sim && fundo) { fundo.remove(); fundo = null; }
      }
    }
    botao.addEventListener('click', function () { abrir(!alvo.classList.contains('open')); });
    alvo.addEventListener('click', function (ev) { if (ev.target.closest('a')) abrir(false); });
    document.addEventListener('keydown', function (ev) { if (ev.key === 'Escape' && alvo.classList.contains('open')) { abrir(false); botao.focus(); } });
  }

  function montarCabecalho(ativo) {
    const alvo = $('#shell-top');
    if (!alvo) return;
    const logado = !!state.me;
    const links = NAV_PUBLICO.filter(l => !l.logado || logado)
      .map(l => '<a href="' + l.href + '"' + (l.id === ativo ? ' class="on" aria-current="page"' : '') + '>' + l.t + '</a>').join('');
    const fim = logado ? sinoHtml() + contaHtml()
      : '<a class="btn" href="login.html">Entrar</a><a class="btn primary" href="cadastro.html">Criar conta</a>';
    alvo.outerHTML = '<header class="topbar"><div class="topbar-in"><a class="brand" href="index.html" aria-label="Cidade Ativa">' + LOGO + BRAND_T + '</a>' +
      '<nav class="topnav" id="topnav" aria-label="Principal">' + links + (logado ? '' : '<a class="nav-extra" href="login.html">Entrar</a>') + '</nav><div class="topbar-end">' + fim + '</div>' +
      '<button class="nav-toggle" type="button" aria-label="Abrir menu" aria-expanded="false" aria-controls="topnav">' + icon('menu', 20) + '</button></div></header>';
    if (logado) ativarSino();
    ativarMenus();
    ativarNavMovel($('.topbar'), $('.topbar .nav-toggle'));
  }

  function montarEquipe(ativo) {
    const lateral = $('#sidebar'), topo = $('#shell-top');
    if (lateral) {
      lateral.outerHTML = '<aside class="sidebar" id="sidebar-nav"><a class="brand" href="index.html" aria-label="Cidade Ativa">' + LOGO + BRAND_T + '</a>' +
        '<nav class="side-nav" aria-label="Equipe">' + NAV_EQUIPE.map(l => l.g ? '<div class="side-grupo">' + esc(l.g) + '</div>' : '<a href="' + l.href + '"' + (l.id === ativo ? ' class="on" aria-current="page"' : '') + '>' + icon(l.i, 18) + l.t + '</a>').join('') + '</nav>' +
        '<div class="side-foot"><a href="index.html">' + icon('external', 18) + ' Ver site público</a></div></aside>';
    }
    if (topo) topo.outerHTML = '<div class="staff-top"><button class="nav-toggle" type="button" aria-label="Abrir menu" aria-expanded="false" aria-controls="sidebar-nav">' + icon('menu', 20) + '</button>' + sinoHtml() + contaHtml() + '</div>';
    ativarSino();
    ativarMenus();
    ativarNavMovel($('#sidebar-nav'), $('.staff-top .nav-toggle'), true);
  }

  /* ---------------- inicializacao de pagina ---------------- */
  // auth: 'none' (publica) | 'user' (precisa estar logado) | 'admin' (so equipe)
  // shell: 'public' (barra superior) | 'staff' (barra lateral) | 'none' (sem cabecalho)
  async function init(o) {
    const op = Object.assign({ auth: 'none', shell: 'public', active: '' }, o || {});
    try { state.me = await api('/auth/me', { redirect: false }); } catch (e) { state.me = null; }
    if (op.auth !== 'none' && !state.me) { irParaLogin(); return new Promise(function () {}); }
    if (op.auth === 'admin' && !state.me.admin) { location.replace('acesso-negado.html'); return new Promise(function () {}); }
    if (op.shell === 'auto') {
      const lay = $('#layout');
      if (state.me && state.me.admin) { lay.classList.add('staff'); montarEquipe(op.activeStaff || op.active); }
      else { const sb = $('#sidebar'); if (sb) sb.remove(); montarCabecalho(op.active); }
    }
    if (op.shell === 'public') montarCabecalho(op.active);
    if (op.shell === 'staff') montarEquipe(op.active);
    return state;
  }

  window.CA = {
    $, $$, esc, icon, catIcon, LOGO, state, api, ApiError, erroTexto, toast, confirmar, init, sair,
    proto, dia, diaHora, primeiroNome, iniciais, STATUS, PRIO, statusHtml, prioHtml, prazoInfo, trackerHtml,
    maskCpf, maskTel, aplicarMascara, carregarCategorias, catNome, catIconeDe, grupoDe, agruparCategorias,
    MAPA, STATUS_COR, carregarLeaflet, criarMapa, pinIcon, formModal
  };
})();

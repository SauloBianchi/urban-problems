/* Cidade Ativa - front-end ligado a API Spring Boot (mesma origem, sem CORS) */
(() => {
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const proto = id => '#URB-' + String(id).padStart(4, '0');
  let ME = null; // pessoa logada (vem de GET /auth/me)
  const me = () => ME;
  const page = document.body.dataset.page;

  // Categorias vem do servidor (a equipe pode criar/editar). "c" agrupa os filtros do layout "Minhas solicitacoes".
  const GRUPO_CARD = { BURACO: 'asfalto', ILUMINACAO: 'asfalto', SEMAFORO: 'semaforo', DESCARTE_IRREGULAR: 'limpeza', QUEDA_ARVORE: 'defesa', ALAGAMENTO: 'defesa' };
  const CAT = new Proxy({}, { get: (o, k) => (k in o || typeof k !== 'string') ? o[k] : { t: k, i: 'category', c: 'outros', ativa: false } });
  async function carregarCategorias() {
    try {
      const lista = await api('/categorias', { semRedirect: true });
      Object.keys(CAT).forEach(k => delete CAT[k]);
      lista.forEach(c => { CAT[c.codigo] = { t: c.nome, i: c.icone, c: GRUPO_CARD[c.codigo] || 'outros', ativa: c.ativa, id: c.id, ocorrencias: c.ocorrencias }; });
    } catch (e) { /* sem categorias: as telas mostram o codigo */ }
  }
  const PRIO_BTN = { critical: 'ALTA', medium: 'MEDIA', standard: 'BAIXA' };
  const PRIO = {
    ALTA: { t: 'P0 CRÍTICA', f: 'CRITICA', c: 'bg-error text-on-error' },
    MEDIA: { t: 'P1 MÉDIA', f: 'MEDIA', c: 'bg-secondary-container text-on-secondary-container' },
    BAIXA: { t: 'P2 BAIXA', f: 'BAIXA', c: 'bg-surface-container-high text-on-surface-variant' }
  };
  const ST = {
    ABERTA: { t: 'ABERTA', f: 'TRIAGEM', card: 'andamento', c: 'bg-primary/20 text-primary' },
    EM_ANDAMENTO: { t: 'EM ANDAMENTO', f: 'EXECUCAO', card: 'andamento', c: 'bg-primary/20 text-primary' },
    ATRASADA: { t: 'ATRASADA', f: 'ATRASADO', card: 'critica', c: 'bg-error/20 text-error' },
    ENCERRADA: { t: 'ENCERRADA', f: 'ENCERRADO', card: 'concluida', c: 'bg-surface-container-high text-on-surface-variant' }
  };

  /* ---------- utilitarios ---------- */
  function toast(msg, erro) {
    const d = document.createElement('div');
    d.className = 'fixed top-4 right-4 z-[99999] max-w-sm px-4 py-3 rounded shadow-lg font-label-md text-sm ' +
      (erro ? 'bg-error text-on-error' : 'bg-primary text-on-primary');
    d.textContent = msg;
    document.body.appendChild(d);
    setTimeout(() => d.remove(), erro ? 6000 : 3000);
  }
  async function api(path, opts = {}) {
    const r = await fetch(path, {
      credentials: 'same-origin',
      method: opts.method || 'GET',
      headers: { 'Content-Type': 'application/json' },
      body: opts.body ? JSON.stringify(opts.body) : undefined
    });
    if (r.status === 401 && !opts.semRedirect && !/login|cadastro/.test(page)) { location.href = 'login.html'; return new Promise(() => {}); }
    if (r.status === 204) return null;
    const data = await r.json().catch(() => null);
    if (!r.ok) {
      const det = data && data.detalhes && data.detalhes.length ? ' (' + data.detalhes.join('; ') + ')' : '';
      const e = new Error(((data && data.mensagem) || 'Erro ' + r.status) + det);
      e.status = r.status;
      throw e;
    }
    return data;
  }
  function replaceText(map) {
    const w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    const nodes = [];
    while (w.nextNode()) nodes.push(w.currentNode);
    nodes.forEach(n => {
      let v = n.nodeValue;
      for (const [a, b] of Object.entries(map)) if (v.includes(a)) v = v.split(a).join(b);
      if (v !== n.nodeValue) n.nodeValue = v;
    });
  }
  const fmtData = iso => new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
  const fmtDia = iso => new Date(iso + 'T00:00:00').toLocaleDateString('pt-BR');
  function sla(s) {
    const ab = new Date(s.dataAbertura), pr = new Date(s.prazo + 'T23:59:59'), now = new Date();
    const d = Math.ceil((pr - now) / 864e5);
    if (s.status === 'ENCERRADA') return { pct: 100, txt: 'Concluída', atraso: false };
    const pct = Math.max(5, Math.min(100, Math.round(((now - ab) / (pr - ab)) * 100)));
    return { pct, txt: d >= 0 ? d + 'd restantes' : 'Vencida há ' + -d + 'd', atraso: d < 0 };
  }

  /* ---------- navegacao ---------- */
  const NAV = {
    'monitoramento-geral': 'painel.html', 'ocorrencia-ativa': 'registro.html', 'despacho-tatico': 'painel.html',
    'triagem-e-gestao': 'painel.html', 'minhas-solicitacoes': 'minhas-solicitacoes.html', 'meu-perfil': 'perfil.html',
    'portal-publico': 'index.html', monitor: 'painel.html', detalhe: 'painel.html', 'nova-ocorrencia': 'registro.html',
    admin: 'painel.html', landing: 'index.html'
  };
  function wireNav() {
    $$('[data-path]').forEach(a => {
      const dest = NAV[a.dataset.path];
      a.addEventListener('click', e => {
        e.preventDefault(); e.stopImmediatePropagation();
        if (dest) location.href = dest; else toast('Esta tela ainda não está disponível nesta versão.');
      }, true);
      if (dest && a.tagName === 'A') a.setAttribute('href', dest);
    });
    const RULES = [
      [/Abrir Nova Solicita|Novo Chamado|Registrar Primeiro Problema|Reportar Novo Problema|Protocolar Ocorr/, 'registro.html'],
      [/Ver no Mapa ao Vivo|Acessar Painel Operacional|Acessar Mapa ao Vivo|Explorar Chamados/, 'painel.html']
    ];
    $$('button,a').forEach(el => {
      const t = el.textContent.replace(/\s+/g, ' ').trim();
      for (const [re, dest] of RULES) if (re.test(t)) {
        el.addEventListener('click', e => { e.preventDefault(); e.stopImmediatePropagation(); location.href = me() ? dest : 'login.html'; }, true);
        break;
      }
    });
  }
  function limparRuido() {
    // indicadores de exemplo do layout (latencia, clima, "E2EE ativo"...) que nao correspondem a nada real
    $$('span').filter(e => /ONLINE 99\.98%/.test(e.textContent) && e.children.length === 0).forEach(e => e.parentElement.remove());
    const e2ee = $$('span').find(e => /E2EE V4 ACTIVE/.test(e.textContent) && e.children.length === 0);
    const bloco = e2ee?.closest('div.bg-surface-container-high');
    const p = me();
    const usuario = p ? `<div class="flex flex-col gap-space-xs">
        <div class="flex items-center gap-space-sm bg-surface-container-high p-space-sm rounded"><span class="material-symbols-outlined text-primary">account_circle</span>
          <div class="flex flex-col min-w-0"><span class="font-label-md text-label-md text-on-surface truncate">${esc(p.nome)}</span><span class="font-label-sm text-label-sm text-on-surface-variant truncate">${esc(p.email)}</span></div></div>
        <button id="app-sair" class="w-full py-space-xs px-space-sm bg-surface-container text-on-surface-variant hover:bg-error hover:text-on-error font-label-md text-label-md uppercase tracking-wider rounded transition-colors flex items-center justify-center gap-space-xs"><span class="material-symbols-outlined text-sm">logout</span>Sair</button></div>` : '';
    if (bloco) bloco.outerHTML = usuario;
    else if (p) { // painel/detalhe: sem o bloco acima, poe "Sair" no fim do menu
      const nav = $('aside nav'); if (nav) nav.insertAdjacentHTML('beforeend', `<button id="app-sair" class="flex items-center gap-3 px-4 py-2 rounded text-on-surface-variant hover:bg-surface-container-high hover:text-error transition-all"><span class="material-symbols-outlined">logout</span><span class="font-label-md text-label-md uppercase tracking-wider">Sair</span></button>`);
    }
    $('#app-sair')?.addEventListener('click', () => api('/auth/logout', { method: 'POST', semRedirect: true }).finally(() => location.href = 'login.html'));
  }

  /* ---------- estados vazios (a pagina abre e explica, em vez de voltar para a anterior) ---------- */
  function estadoVazio({ icone = 'inbox', titulo, texto = '', href, acao }) {
    return `<div class="col-span-full w-full rounded-xl bg-surface-container-low p-space-xl shadow-lg flex flex-col items-center text-center gap-space-sm">
      <div class="w-16 h-16 rounded-full bg-primary/10 text-primary flex items-center justify-center"><span class="material-symbols-outlined text-4xl">${icone}</span></div>
      <h2 class="font-headline-md text-headline-md text-on-surface">${esc(titulo)}</h2>
      ${texto ? `<p class="font-body-md text-body-md text-on-surface-variant max-w-md">${esc(texto)}</p>` : ''}
      ${href ? `<a href="${href}" class="mt-space-xs inline-flex items-center gap-space-xs px-space-md py-space-sm rounded bg-primary text-on-primary font-label-md text-label-md font-bold uppercase tracking-wider shadow-lg hover:bg-primary-fixed-dim transition-all"><span class="material-symbols-outlined text-sm">arrow_forward</span>${esc(acao)}</a>` : ''}</div>`;
  }
  const telaVazia = opts => { ($('main > div') || $('main')).innerHTML = estadoVazio(opts); };
  const acessoRestrito = () => telaVazia({ icone: 'lock', titulo: 'Área restrita à equipe da prefeitura', texto: 'Sua conta não tem permissão para ver esta página.', href: 'minhas-solicitacoes.html', acao: 'Ir para minhas solicitações' });

  /* ---------- mapa (Leaflet + OpenStreetMap) ---------- */
  const CENTRO_PADRAO = [-29.1659, -51.5189]; // Bento Gonçalves-RS. Troque pelo centro da sua cidade.
  const PRIO_TXT = { ALTA: 'Alta', MEDIA: 'Média', BAIXA: 'Baixa' };
  const COR_ST = { ABERTA: '#f5a524', EM_ANDAMENTO: '#4cd7f6', ATRASADA: '#ef4444', ENCERRADA: '#22c55e' };
  let leafletPronto;
  function carregarLeaflet() {
    if (leafletPronto) return leafletPronto;
    leafletPronto = new Promise((ok, falha) => {
      const css = document.createElement('link'); css.rel = 'stylesheet';
      css.href = 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css'; document.head.appendChild(css);
      const st = document.createElement('style'); // tema escuro nos blocos do mapa
      st.textContent = '.leaflet-tile-pane{filter:invert(1) hue-rotate(180deg) brightness(.95) contrast(.9)}.leaflet-container{font-family:inherit}';
      document.head.appendChild(st);
      const js = document.createElement('script'); js.src = 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js';
      js.onload = () => ok(window.L); js.onerror = () => { leafletPronto = null; falha(new Error('Não foi possível carregar o mapa (verifique a internet).')); };
      document.head.appendChild(js);
    });
    return leafletPronto;
  }
  function novoMapa(L, el, centro, zoom) {
    const mapa = L.map(el, { zoomControl: false }).setView(centro, zoom);
    L.control.zoom({ position: 'bottomright' }).addTo(mapa);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; OpenStreetMap' }).addTo(mapa);
    return mapa;
  }
  function pino(L, s, link = true) {
    return L.circleMarker([s.latitude, s.longitude], { radius: 9, color: '#0b1326', weight: 2, fillColor: COR_ST[s.status], fillOpacity: 0.95 })
      .bindPopup(`<b>${proto(s.id)}</b><br>${CAT[s.problemaCategoria].t}<br>${esc(s.problemaLocalizacao)}${link ? `<br><a href="detalhe.html?id=${s.id}">Ver detalhes</a>` : ''}`);
  }

  /* ---------- cabecalho e menu lateral ---------- */
  const TITULO = { minhas: 'Minhas Solicitações', registro: 'Nova Ocorrência', perfil: 'Meu Perfil', comunidade: 'Comunidade', pessoas: 'Gerenciar Pessoas', categorias: 'Gerenciar Categorias', sucesso: 'Ocorrência registrada', painel: 'Triagem de Ocorrências', detalhe: 'Detalhe da ocorrência' };
  const blocoUsuario = p => `<div class="flex items-center gap-space-sm bg-surface-container-low/70 py-space-xs px-space-sm rounded"><div class="flex flex-col text-right"><span class="font-label-sm text-label-sm font-bold text-on-surface tracking-wider">${esc(p.nome)}</span><span class="font-label-sm text-primary tracking-widest text-[9px] uppercase">${p.admin ? 'Equipe da prefeitura' : 'Munícipe'}</span></div><div class="w-8 h-8 rounded-full bg-primary/20 text-primary flex items-center justify-center font-bold">${esc(p.nome.charAt(0).toUpperCase())}</div></div>`;
  function cabecalho() {
    const p = me(), h = $('header'); if (!p || !h) return;
    if (h.className.includes('left-72')) { // telas com menu lateral: cabecalho limpo (sem telemetria de exemplo)
      h.innerHTML = `<span class="font-headline-sm text-headline-sm text-on-surface font-bold">${TITULO[page] || ''}</span>
        <div class="flex items-center gap-space-sm"><button id="sino-btn" title="Notificações" class="relative p-space-xs rounded hover:bg-surface-container-high text-on-surface-variant"><span class="material-symbols-outlined">notifications</span><span id="sino-badge" class="hidden absolute -top-0.5 -right-0.5 min-w-[16px] h-4 px-1 rounded-full bg-error text-on-error text-[10px] font-bold flex items-center justify-center"></span></button>${blocoUsuario(p)}</div>`;
      sino();
    } else {
      $$('header div.hidden.xl\\:flex').forEach(e => e.remove());
      replaceText({ 'CMTE. VASCONCELOS': p.nome, 'DESPACHANTE CHEFE': p.admin ? 'EQUIPE DA PREFEITURA' : 'MUNÍCIPE', 'Despachante Chefe': p.admin ? 'Equipe da prefeitura' : 'Munícipe' });
    }
  }
  function sino() {
    const btn = $('#sino-btn'); if (!btn) return;
    const painel = document.createElement('div');
    painel.className = 'hidden fixed top-14 right-4 w-80 max-h-96 overflow-y-auto z-[9999] bg-surface-container rounded-lg shadow-2xl';
    document.body.appendChild(painel);
    async function carregar() {
      try {
        const r = await api('/notificacoes', { semRedirect: true });
        const badge = $('#sino-badge'); badge.textContent = r.naoLidas > 9 ? '9+' : r.naoLidas; badge.classList.toggle('hidden', !r.naoLidas);
        painel.innerHTML = `<div class="flex items-center justify-between px-3 py-2 border-b border-surface-container-high"><span class="font-label-md text-label-md text-on-surface font-bold">Notificações</span><button id="sino-todas" class="text-primary font-label-sm text-label-sm">Marcar todas como lidas</button></div>`
          + (r.itens.length ? r.itens.map(n => `<a href="${n.solicitacaoId ? 'detalhe.html?id=' + n.solicitacaoId : '#'}" data-nid="${n.id}" class="block px-3 py-2 hover:bg-surface-container-high ${n.lida ? 'opacity-60' : ''}"><div class="font-body-sm text-body-sm text-on-surface">${esc(n.texto)}</div><div class="font-label-sm text-label-sm text-outline">${fmtData(n.data)}</div></a>`).join('')
            : '<div class="px-3 py-4 text-on-surface-variant font-body-sm text-body-sm">Nenhuma notificação.</div>');
      } catch (e) { /* sem sessao ou sem rede: tenta de novo no proximo ciclo */ }
    }
    btn.addEventListener('click', e => { e.stopPropagation(); painel.classList.toggle('hidden'); });
    document.addEventListener('click', e => { if (!painel.contains(e.target)) painel.classList.add('hidden'); });
    painel.addEventListener('click', async e => {
      if (e.target.closest('#sino-todas')) { e.preventDefault(); await api('/notificacoes/lidas', { method: 'POST', semRedirect: true }).catch(() => {}); carregar(); return; }
      const a = e.target.closest('[data-nid]'); if (!a) return;
      e.preventDefault();
      await api(`/notificacoes/${a.dataset.nid}/lida`, { method: 'POST', semRedirect: true }).catch(() => {});
      if (a.getAttribute('href') !== '#') location.href = a.getAttribute('href'); else carregar();
    });
    carregar(); setInterval(carregar, 30000);
  }
  function cabecalhoPortal() {
    const h = $('header'); if (!h) return;
    $$('header div.hidden.xl\\:flex').forEach(e => e.remove());
    $$('header a[data-path="monitor"]').forEach(e => e.remove()); // "War Room" nao existe
    if (!me()?.admin) $$('header a[data-path="admin"]').forEach(e => e.remove());
    const lado = h.lastElementChild.lastElementChild; // bloco do usuario (exemplo)
    const cls = 'px-space-md py-space-xs rounded font-label-md text-label-md font-bold uppercase tracking-wider';
    lado.outerHTML = me() ? blocoUsuario(me()) + `<button id="portal-sair" class="${cls} bg-surface-container-high text-on-surface-variant hover:bg-error hover:text-on-error">Sair</button>`
      : `<div class="flex items-center gap-space-xs"><a href="login.html" class="${cls} bg-surface-container-high text-on-surface">Entrar</a><a href="cadastro.html" class="${cls} bg-primary text-on-primary">Criar conta</a></div>`;
    $('#portal-sair')?.addEventListener('click', () => api('/auth/logout', { method: 'POST', semRedirect: true }).finally(() => location.reload()));
  }
  function menu() {
    const p = me(), nav = $('aside nav'); if (!p || !nav) return;
    if (!p.admin) $$('a[data-path="triagem-e-gestao"]', nav).forEach(a => a.remove());
    const modelo = $$('a:not([aria-current])', nav)[0];
    const novoLink = (depoisDe, path, href, icone, rotulo) => {
      if (!modelo || !depoisDe || $(`a[data-path="${path}"]`, nav)) return;
      const a = modelo.cloneNode(true);
      a.setAttribute('data-path', path); a.setAttribute('href', href);
      const sp = $$('span', a); sp[0].textContent = icone; sp[sp.length - 1].textContent = rotulo;
      depoisDe.insertAdjacentElement('afterend', a);
    };
    novoLink($('a[data-path="minhas-solicitacoes"]', nav), 'comunidade', 'comunidade.html', 'groups', 'Comunidade');
    if (p.admin) {
      novoLink($('a[data-path="triagem-e-gestao"]', nav), 'gerenciar-pessoas', 'pessoas.html', 'group', 'Gerenciar Pessoas');
      novoLink($('a[data-path="gerenciar-pessoas"]', nav), 'gerenciar-categorias', 'categorias.html', 'category', 'Gerenciar Categorias');
    }
    const destino = { painel: 'triagem-e-gestao', comunidade: 'comunidade', pessoas: 'gerenciar-pessoas', categorias: 'gerenciar-categorias', detalhe: p.admin ? 'triagem-e-gestao' : 'minhas-solicitacoes', sucesso: 'minhas-solicitacoes' }[page];
    const ativo = $('a[aria-current="page"]', nav), inativo = $$('a:not([aria-current])', nav)[0], alvo = destino && $(`a[data-path="${destino}"]`, nav);
    if (ativo && inativo && alvo && alvo !== ativo) {
      const cAtivo = ativo.className, cInativo = inativo.className;
      ativo.className = cInativo; ativo.removeAttribute('aria-current');
      alvo.className = cAtivo; alvo.setAttribute('aria-current', 'page');
    }
  }

  /* ---------- mascaras e validacao dos campos ---------- */
  const mascaraCpf = v => {
    const d = v.replace(/\D/g, '').slice(0, 11); let r = d.slice(0, 3);
    if (d.length > 3) r += '.' + d.slice(3, 6);
    if (d.length > 6) r += '.' + d.slice(6, 9);
    if (d.length > 9) r += '-' + d.slice(9, 11);
    return r;
  };
  const mascaraTel = v => {
    const d = v.replace(/\D/g, '').slice(0, 11); if (!d.length) return '';
    const corte = d.length > 10 ? 7 : 6; // 11 digitos (celular): 00000-0000 | 10 digitos (fixo): 0000-0000
    let r = '(' + d.slice(0, 2);
    if (d.length > 2) r += ') ' + d.slice(2, corte);
    if (d.length > corte) r += '-' + d.slice(corte);
    return r;
  };
  const filtroNome = v => v.replace(/[^\p{L}\s'’.-]/gu, '').replace(/^\s+/, '').replace(/\s{2,}/g, ' ').slice(0, 120);
  const filtroEmail = v => v.replace(/[^A-Za-z0-9.@_%+-]/g, '').toLowerCase().slice(0, 150);
  const erroNome = v => v.trim().split(/\s+/).filter(x => x.replace(/[^\p{L}]/gu, '').length >= 2).length >= 2 ? null : 'Informe nome e sobrenome';
  const erroEmail = v => /^[a-z0-9._%+-]+@[a-z0-9-]+(\.[a-z0-9-]+)*\.[a-z]{2,}$/.test(v) ? null : 'E-mail inválido';
  const erroCpf = v => v.replace(/\D/g, '').length === 11 ? null : 'O CPF deve ter 11 dígitos';
  const erroTel = v => {
    const d = v.replace(/\D/g, ''), ddd = +d.slice(0, 2);
    return ddd >= 11 && ((d.length === 11 && d[2] === '9') || (d.length === 10 && '2345'.includes(d[2]))) ? null : 'Telefone inválido (DDD + 8 ou 9 dígitos)';
  };
  // bloqueia letras e simbolos na digitacao (colar texto tambem e limpo pelo filtro do evento "input")
  const soDigitos = el => el.addEventListener('beforeinput', e => { if (e.inputType && e.inputType.startsWith('insert') && e.data && /\D/.test(e.data)) e.preventDefault(); });
  const consulta = async (campo, valor) => (await api(`/auth/disponibilidade?campo=${campo}&valor=${encodeURIComponent(valor)}`, { semRedirect: true })).disponivel;

  // selo verde/vermelho do campo: some enquanto digita e so aparece quando a pessoa para de escrever
  function status(el, tipo, msg) {
    const cor = { ok: 'text-tertiary bg-tertiary/10', erro: 'text-error bg-error/10', info: 'text-on-surface-variant bg-surface-container-high' }[tipo];
    el.className = cor ? 'inline-flex items-center gap-1 font-label-sm text-label-sm px-1.5 py-0.5 rounded ' + cor : 'hidden';
    el.innerHTML = cor ? `<span class="material-symbols-outlined text-[13px]">${{ ok: 'check_circle', erro: 'error', info: 'hourglass_top' }[tipo]}</span>${esc(msg)}` : '';
  }
  function campo(input, alvo, cfg) {
    let timer, seq = 0;
    const cache = new Map(); // valor -> resposta do servidor
    const marcar = (tipo, msg) => { status(alvo, tipo, msg); input.classList.toggle('ring-1', tipo === 'erro'); input.classList.toggle('ring-error', tipo === 'erro'); };
    const checar = async obrigatorio => {
      clearTimeout(timer); const id = ++seq, v = input.value;
      if (!v.trim()) { marcar(obrigatorio ? 'erro' : null, 'Obrigatório'); return false; }
      const e = cfg.erro && cfg.erro(v);
      if (e) { marcar('erro', e); return false; }
      if (!cfg.servidor) { const r = cfg.sucesso ? cfg.sucesso(v) : { tipo: 'ok', msg: cfg.ok || 'Válido' }; marcar(r.tipo, r.msg); return true; }
      if (!obrigatorio && cache.has(v)) { const r = cache.get(v); marcar(r.ok ? 'ok' : 'erro', r.msg); return r.ok; } // mesmo valor: nao consulta de novo (evita o selo piscar)
      marcar('info', 'Verificando…');
      try { const r = await cfg.servidor(v); cache.set(v, r); if (id !== seq) return false; marcar(r.ok ? 'ok' : 'erro', r.msg); return r.ok; }
      catch (err) { if (id === seq) marcar(null); return true; } // sem resposta: nao afirma nada (o servidor decide no envio)
    };
    input.addEventListener('input', () => {
      if (cfg.filtro) { const f = cfg.filtro(input.value); if (f !== input.value) input.value = f; }
      seq++; marcar(null); if (cfg.limpar) cfg.limpar();
      clearTimeout(timer); timer = setTimeout(() => checar(false), 1200);
    });
    input.addEventListener('blur', () => checar(false));
    if (cfg.digitos) soDigitos(input);
    return { id: cfg.id, input, checar, limpar: () => marcar(null) };
  }

  /* ---------- login / cadastro ---------- */
  const entrou = () => { location.href = 'minhas-solicitacoes.html'; };
  let LOGIN = null; // campos do login (validacao)
  window.appLogin = async () => {
    const email = $('#cred-id').value.trim(), senha = $('#password').value;
    if (LOGIN) {
      if (!(await LOGIN.email.checar(true))) return;
      if (!senha) { status(LOGIN.senhaStatus, 'erro', 'Informe a senha'); return; }
    }
    try {
      const r = await api('/auth/login', { method: 'POST', body: { email, senha }, semRedirect: true });
      if (r.requer2fa) return mostrarEtapa2fa(r);
      entrou();
    } catch (err) {
      if (LOGIN && /invalidos/.test(err.message)) status(LOGIN.senhaStatus, 'erro', 'Senha incorreta'); // o e-mail ja foi confirmado acima
      else toast(err.message, true);
    }
  };
  function validacaoLogin() {
    const email = $('#cred-id'), senha = $('#password');
    email.maxLength = 150; senha.maxLength = 72; email.setAttribute('inputmode', 'email'); email.setAttribute('autocapitalize', 'off');
    const slot = input => { const s = document.createElement('span'); s.className = 'hidden'; input.closest('div.flex.flex-col').firstElementChild.appendChild(s); return s; };
    const campoEmail = campo(email, slot(email), {
      id: 'email', filtro: filtroEmail, erro: erroEmail,
      servidor: v => consulta('email', v).then(livre => livre ? { ok: false, msg: 'E-mail não cadastrado' } : { ok: true, msg: 'Conta encontrada' })
    });
    const senhaStatus = slot(senha);
    senha.addEventListener('input', () => status(senhaStatus, null));
    LOGIN = { email: campoEmail, senhaStatus };
  }
  function avisoEnvio(r) {
    const el = $('#aviso-2fa');
    el.textContent = r.emailEnviado ? '' : 'Modo desenvolvimento: o e-mail (SMTP) não está configurado. O código está no console do servidor.';
    el.classList.toggle('hidden', r.emailEnviado);
  }
  function esperaReenvio(btn, seg = 30) {
    btn.disabled = true;
    const t = setInterval(() => {
      seg--; btn.textContent = seg > 0 ? `Reenviar código (${seg}s)` : 'Reenviar código';
      if (seg <= 0) { clearInterval(t); btn.disabled = false; }
    }, 1000);
    btn.textContent = `Reenviar código (${seg}s)`;
  }
  function mostrarEtapa2fa(r) {
    $('#cred-id').closest('form').classList.add('hidden');
    $('#social').classList.add('hidden');
    $('#form-2fa').classList.remove('hidden');
    $('#email-2fa').textContent = r.emailMascarado;
    $('h1').textContent = 'Verificação em duas etapas';
    avisoEnvio(r); esperaReenvio($('#reenviar-2fa'));
    $('#codigo-2fa').focus();
  }
  window.appVerificar2fa = async () => {
    const input = $('#codigo-2fa');
    try { await api('/auth/2fa/verify', { method: 'POST', body: { codigo: input.value.trim() }, semRedirect: true }); entrou(); }
    catch (err) { toast(err.message, true); input.value = ''; input.focus(); }
  };
  const ICONE = {
    google: '<svg viewBox="0 0 48 48" class="w-5 h-5"><path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"/><path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"/><path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"/><path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"/></svg>',
    github: '<svg viewBox="0 0 24 24" class="w-5 h-5" fill="currentColor"><path d="M12 .5C5.73.5.5 5.73.5 12c0 5.08 3.29 9.39 7.86 10.91.58.1.79-.25.79-.56v-2c-3.2.7-3.87-1.37-3.87-1.37-.52-1.33-1.28-1.69-1.28-1.69-1.04-.71.08-.7.08-.7 1.15.08 1.76 1.18 1.76 1.18 1.03 1.76 2.69 1.25 3.35.96.1-.74.4-1.25.73-1.54-2.55-.29-5.24-1.28-5.24-5.68 0-1.25.45-2.28 1.18-3.08-.12-.29-.51-1.46.11-3.05 0 0 .97-.31 3.17 1.18a11 11 0 0 1 5.76 0c2.2-1.49 3.17-1.18 3.17-1.18.62 1.59.23 2.76.11 3.05.74.8 1.18 1.83 1.18 3.08 0 4.41-2.69 5.38-5.25 5.67.41.36.78 1.06.78 2.14v3.17c0 .31.21.67.8.56A11.5 11.5 0 0 0 23.5 12C23.5 5.73 18.27.5 12 .5z"/></svg>'
  };
  // Os dois botoes aparecem sempre. Sem credenciais no servidor, o clique explica como configurar.
  async function botoesSociais(titulo) {
    const box = $('#social'); if (!box) return;
    let cfg = {};
    try { cfg = await api('/auth/config', { semRedirect: true }); } catch (e) { /* mostra os botoes mesmo assim */ }
    const cls = 'flex items-center justify-center gap-space-sm py-space-sm rounded-lg bg-surface-container-high text-on-surface font-label-md font-bold uppercase tracking-wider hover:bg-surface-container-highest transition-all';
    const prov = [['google', 'Google'], ['github', 'GitHub']];
    box.innerHTML = `<div class="flex items-center gap-space-sm text-outline font-label-sm uppercase tracking-widest mb-space-sm"><span class="h-px flex-1 bg-surface-container-high"></span>${titulo}<span class="h-px flex-1 bg-surface-container-high"></span></div>
      <div class="grid grid-cols-2 gap-space-sm">${prov.map(([k, n]) => cfg[k]
        ? `<a href="/oauth2/authorization/${k}" class="${cls}">${ICONE[k]}${n}</a>`
        : `<button type="button" data-oauth-off="${n}" class="${cls}">${ICONE[k]}${n}</button>`).join('')}</div>`;
    $$('[data-oauth-off]', box).forEach(b => b.addEventListener('click', () =>
      toast(`Login com ${b.dataset.oauthOff} ainda não foi configurado neste servidor. Crie as credenciais e preencha o oauth.properties (veja oauth.properties.example).`, true)));
  }
  function avisosLogin() {
    const q = new URLSearchParams(location.search), erro = q.get('erro');
    const msg = { oauth: 'Não foi possível entrar com o provedor escolhido (' + (q.get('motivo') || 'erro desconhecido') + '). Veja o console do servidor.', email: 'O provedor não informou um e-mail verificado (no GitHub, deixe o e-mail público no perfil).' }[erro];
    if (msg) toast(msg, true);
  }
  let OAUTH = null; // login social aguardando cadastro
  let CAMPOS = [];  // campos do cadastro (validacao)
  window.appCadastro = e => {
    e.preventDefault();
    const f = e.target, ativos = CAMPOS.filter(c => !(OAUTH && (c.id === 'email' || c.id === 'senha')));
    Promise.all(ativos.map(c => c.checar(true))).then(r => {
      if (r.includes(false)) { toast('Corrija os campos destacados em vermelho.', true); ativos[r.indexOf(false)].input.focus(); return; }
      enviarCadastro(f);
    });
    return false;
  };
  function enviarCadastro(f) {
    const v = s => (f.querySelector(s)?.value || '').trim();
    const dados = { nome: v('input[placeholder*="ome"]'), cpf: v('input[placeholder*="000.000"]'), telefone: v('input[type=tel]') };
    if (OAUTH) { // e-mail ja verificado pelo Google/GitHub: sem senha
      api('/auth/oauth/cadastro', { method: 'POST', body: dados, semRedirect: true })
        .then(() => { toast('Cadastro concluído!'); setTimeout(entrou, 700); })
        .catch(err => toast(err.message, true));
      return;
    }
    const body = { ...dados, email: v('input[type=email]'), senha: f.querySelector('input[type=password]')?.value || '' };
    api('/pessoas', { method: 'POST', body, semRedirect: true })
      .then(() => api('/auth/login', { method: 'POST', body: { email: body.email, senha: body.senha }, semRedirect: true }))
      .then(r => {
        toast('Conta criada! Enviamos um código de verificação para o seu e-mail.');
        // A verificacao em 2 etapas vem ligada por padrao: o primeiro acesso ja pede o codigo
        sessionStorage.setItem('pre2fa', JSON.stringify(r));
        setTimeout(() => location.href = 'login.html?etapa=2fa', 900);
      })
      .catch(err => toast(err.message, true));
  }
  async function prefillCadastro() {
    if (!new URLSearchParams(location.search).get('oauth')) return;
    let r; try { r = await api('/auth/oauth/pendente', { semRedirect: true }); } catch (e) { return; }
    if (!r.pendente) return;
    OAUTH = r;
    const f = $('form');
    const nome = f.querySelector('input[placeholder*="ome"]'), email = f.querySelector('input[type=email]');
    nome.value = filtroNome(r.nome || ''); email.value = r.email; email.readOnly = true;
    email.classList.add('opacity-70');
    f.querySelector('input[type=password]').closest('div.space-y-1\\.5').classList.add('hidden'); // sem senha: entra pelo provedor
    $('#social')?.classList.add('hidden');
    f.insertAdjacentHTML('afterbegin', '<p class="text-sm text-primary mb-3">E-mail verificado pelo provedor. Falta só informar CPF e telefone para concluir o cadastro.</p>');
  }
  // Cada campo: limite de caracteres, so o que e permitido, e selo (verde/vermelho) depois que a pessoa para de digitar.
  // Os selos fixos do layout ("Válido", "Disponível", "RFB Ok", "SMS/WA Ativo", "Forte 98%") eram de exemplo e foram removidos.
  function validacaoCadastro() {
    const f = $('form');
    const nome = f.querySelector('input[placeholder*="ome"]'), email = f.querySelector('input[type=email]'), cpf = f.querySelector('input[placeholder*="000.000"]'),
      tel = f.querySelector('input[type=tel]'), senha = f.querySelector('input[type=password]');
    const slot = input => {
      const linha = input.closest('div.space-y-1, div.space-y-1\\.5').firstElementChild, s = document.createElement('span');
      s.className = 'hidden'; linha.lastElementChild.replaceWith(s);
      const deco = input.nextElementSibling; if (deco && deco.tagName === 'DIV' && deco.className.includes('absolute')) deco.remove(); // icones verdes de exemplo
      return s;
    };
    Object.assign(nome, { maxLength: 120, autocomplete: 'name' });
    Object.assign(email, { maxLength: 150, autocomplete: 'email' }); email.setAttribute('inputmode', 'email'); email.setAttribute('autocapitalize', 'off');
    Object.assign(cpf, { maxLength: 14, autocomplete: 'off' }); cpf.setAttribute('inputmode', 'numeric');
    Object.assign(tel, { maxLength: 15, autocomplete: 'tel' }); tel.setAttribute('inputmode', 'tel');
    Object.assign(senha, { maxLength: 72, autocomplete: 'new-password' });

    // forca da senha (so atualiza quando a pessoa para de digitar)
    const grupo = senha.closest('div.space-y-1\\.5'), barras = $$('.grid.grid-cols-4 > div', grupo);
    const pintar = (n, cor) => barras.forEach((b, i) => { b.className = 'h-1.5 rounded-full ' + (i < n ? cor : 'bg-surface-container-high'); });
    pintar(0, '');
    const pts = v => (v.length >= 8) + (/[a-z]/.test(v) && /[A-Z]/.test(v)) + /\d/.test(v) + /[^A-Za-z0-9]/.test(v);
    CAMPOS = [
      campo(nome, slot(nome), { id: 'nome', filtro: filtroNome, erro: erroNome, ok: 'Válido' }),
      campo(email, slot(email), {
        id: 'email', filtro: filtroEmail, erro: erroEmail,
        servidor: v => consulta('email', v).then(livre => livre ? { ok: true, msg: 'Disponível' } : { ok: false, msg: 'Indisponível: e-mail já cadastrado' })
      }),
      campo(cpf, slot(cpf), {
        id: 'cpf', filtro: mascaraCpf, erro: erroCpf, digitos: true,
        servidor: v => consulta('cpf', v.replace(/\D/g, '')).then(livre => livre ? { ok: true, msg: 'Disponível' } : { ok: false, msg: 'Indisponível: CPF já cadastrado' })
      }),
      campo(tel, slot(tel), { id: 'telefone', filtro: mascaraTel, erro: erroTel, digitos: true, ok: 'Válido' }),
      campo(senha, slot(senha), {
        id: 'senha',
        erro: v => { if (v.length >= 8) return null; pintar(1, 'bg-error'); return 'Mínimo de 8 caracteres'; },
        sucesso: v => {
          const n = pts(v);
          if (n >= 4) { pintar(4, 'bg-tertiary'); return { tipo: 'ok', msg: 'Senha forte' }; }
          if (n === 3) { pintar(3, 'bg-tertiary'); return { tipo: 'ok', msg: 'Senha boa' }; }
          if (n === 2) { pintar(2, 'bg-secondary'); return { tipo: 'info', msg: 'Senha média' }; }
          pintar(1, 'bg-error'); return { tipo: 'erro', msg: 'Senha fraca' };
        },
        limpar: () => pintar(0, '')
      })
    ];
    const olho = $('button[type=button]', senha.parentElement);
    olho?.addEventListener('click', () => { const ver = senha.type === 'password'; senha.type = ver ? 'text' : 'password'; olho.firstElementChild.textContent = ver ? 'visibility_off' : 'visibility'; });
  }

  /* ---------- fotos ---------- */
  async function enviarFoto(solicitacaoId, arquivo) {
    const fd = new FormData(); fd.append('arquivo', arquivo); // multipart: sem Content-Type JSON
    const r = await fetch(`/solicitacoes/${solicitacaoId}/anexos`, { method: 'POST', body: fd, credentials: 'same-origin' });
    if (!r.ok) { const d = await r.json().catch(() => null); throw new Error((d && d.mensagem) || 'Falha ao enviar a foto'); }
    return r.json();
  }
  const FOTOS = []; // fotos escolhidas no registro (enviadas depois de criar a solicitacao)
  function fotosRegistro() {
    const lab = $$('label span').find(e => /Evidências Fotográficas/.test(e.textContent)); if (!lab) return;
    const cont = lab.closest('label').parentElement;
    lab.textContent = '5. Fotos do problema (opcional)'; lab.nextElementSibling?.remove();
    const zona = cont.children[1], falso = cont.children[2];
    if (falso && /EVIDENCIA|\.JPG/i.test(falso.textContent)) falso.remove();
    const op = cont.nextElementSibling; if (op && /WhatsApp|CET/.test(op.textContent)) op.remove(); // opcoes de exemplo que nao existem
    zona.lastElementChild.innerHTML = '<span class="font-label-sm text-label-sm font-bold text-on-surface uppercase">Adicionar fotos</span><span class="font-label-sm text-[10px] text-on-surface-variant">Até 3 imagens JPG, PNG ou WEBP de até 5 MB</span>';
    cont.insertAdjacentHTML('beforeend', '<input id="fotos-input" type="file" accept="image/jpeg,image/png,image/webp" multiple class="hidden"><div id="fotos-prev" class="flex flex-wrap gap-2"></div>');
    const input = $('#fotos-input'), prev = $('#fotos-prev');
    const desenhar = () => { prev.innerHTML = FOTOS.map((f, i) => `<div class="relative"><img src="${URL.createObjectURL(f)}" class="w-16 h-16 object-cover rounded"><button type="button" data-rm="${i}" class="absolute -top-1 -right-1 w-5 h-5 rounded-full bg-error text-on-error text-xs leading-none">×</button></div>`).join(''); };
    const adicionar = lista => {
      for (const f of lista) {
        if (!/^image\/(jpeg|png|webp)$/.test(f.type)) { toast('Use imagens JPG, PNG ou WEBP.', true); continue; }
        if (f.size > 5 * 1024 * 1024) { toast(`"${f.name}" passa de 5 MB.`, true); continue; }
        if (FOTOS.length >= 3) { toast('Máximo de 3 fotos.', true); break; }
        FOTOS.push(f);
      }
      desenhar();
    };
    zona.addEventListener('click', () => input.click());
    zona.addEventListener('dragover', e => e.preventDefault());
    zona.addEventListener('drop', e => { e.preventDefault(); adicionar([...e.dataTransfer.files]); });
    input.addEventListener('change', () => { adicionar([...input.files]); input.value = ''; });
    prev.addEventListener('click', e => { const b = e.target.closest('[data-rm]'); if (b) { FOTOS.splice(+b.dataset.rm, 1); desenhar(); } });
  }

  /* ---------- registro de ocorrencia ---------- */
  let COORD = null; // ponto escolhido no mapa
  async function mapaRegistro() {
    const box = $('#mapContainer'); if (!box) return;
    const camada = document.createElement('div'); // cobre o mapa de exemplo do layout
    camada.className = 'absolute inset-0 z-[400] bg-surface-container-lowest';
    camada.innerHTML = `<div id="lmap" class="absolute inset-0"></div>
      <div class="absolute inset-0 flex items-center justify-center pointer-events-none z-[500]"><span class="material-symbols-outlined text-primary text-5xl" style="font-variation-settings:'FILL' 1;transform:translateY(-45%);filter:drop-shadow(0 2px 3px rgba(0,0,0,.6))">location_on</span></div>
      <div class="absolute top-4 left-4 right-4 z-[500] flex gap-2 max-w-xl">
        <input id="mapa-busca" type="text" placeholder="Buscar endereço ou local…" class="flex-1 bg-surface-container text-on-surface font-body-sm px-3 py-2 rounded shadow-md focus:outline-none focus:ring-1 focus:ring-primary">
        <button id="mapa-buscar" type="button" class="px-3 rounded bg-primary text-on-primary font-label-md font-bold shadow-md">Buscar</button>
        <button id="mapa-gps" type="button" title="Usar minha localização" class="px-2 rounded bg-surface-container text-primary shadow-md"><span class="material-symbols-outlined">my_location</span></button></div>
      <div class="absolute bottom-4 left-4 z-[500] max-w-[75%] bg-surface-container/95 rounded px-3 py-2 shadow-md pointer-events-none"><div id="mapa-rua" class="font-label-md text-on-surface">Mova o mapa para posicionar a mira</div><div id="mapa-coords" class="font-label-sm text-on-surface-variant font-mono"></div></div>`;
    box.appendChild(camada);
    let L;
    try { L = await carregarLeaflet(); } catch (err) {
      camada.innerHTML = `<div class="h-full flex items-center justify-center p-6 text-center text-on-surface-variant">${esc(err.message)}<br>Você ainda pode registrar informando o endereço no formulário.</div>`; return;
    }
    const mapa = novoMapa(L, $('#lmap'), CENTRO_PADRAO, 15);
    const campo = $('#inputAddress');
    let timer, seq = 0;
    const atualizar = () => {
      const c = mapa.getCenter(); COORD = { lat: +c.lat.toFixed(6), lng: +c.lng.toFixed(6) };
      $('#mapa-coords').textContent = `${COORD.lat.toFixed(5)}, ${COORD.lng.toFixed(5)}`;
      clearTimeout(timer);
      timer = setTimeout(async () => { // endereco a partir do ponto (Nominatim/OpenStreetMap)
        const id = ++seq;
        try {
          const j = await (await fetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18&accept-language=pt-BR&lat=${COORD.lat}&lon=${COORD.lng}`)).json();
          if (id !== seq || !j.address) return;
          const a = j.address;
          const end = [[a.road, a.house_number].filter(Boolean).join(', '), [a.suburb || a.neighbourhood, a.city || a.town || a.village].filter(Boolean).join(', ')].filter(Boolean).join(' - ') || j.display_name;
          campo.value = end; $('#mapa-rua').textContent = end;
        } catch (e) { /* sem internet: o endereco e digitado a mao */ }
      }, 800);
    };
    mapa.on('moveend', atualizar); atualizar();
    const buscar = async () => {
      const q = $('#mapa-busca').value.trim(); if (!q) return;
      try {
        const r = await (await fetch(`https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&accept-language=pt-BR&q=${encodeURIComponent(q)}`)).json();
        if (!r.length) return toast('Endereço não encontrado.', true);
        mapa.setView([+r[0].lat, +r[0].lon], 17);
      } catch (e) { toast('Não foi possível buscar o endereço agora.', true); }
    };
    $('#mapa-buscar').onclick = buscar;
    $('#mapa-busca').addEventListener('keydown', e => { if (e.key === 'Enter') { e.preventDefault(); buscar(); } });
    $('#mapa-gps').onclick = () => navigator.geolocation
      ? navigator.geolocation.getCurrentPosition(p => mapa.setView([p.coords.latitude, p.coords.longitude], 17), () => toast('Não foi possível obter sua localização. Libere a permissão no navegador.', true))
      : toast('Seu navegador não suporta geolocalização.', true);
  }
  function chipsCategorias() {
    const box = $('#categoryChips'); if (!box) return () => null;
    const ativas = Object.entries(CAT).filter(([, c]) => c.ativa);
    const on = 'group flex items-center gap-2.5 p-space-sm rounded bg-primary-container/20 text-on-surface transition-all text-left shadow-[0_0_12px_rgba(6,182,212,0.25)]';
    const off = 'group flex items-center gap-2.5 p-space-sm rounded bg-surface-container text-on-surface hover:bg-surface-container-high transition-all text-left';
    let sel = ativas.length ? ativas[0][0] : null;
    const desenhar = () => {
      box.innerHTML = ativas.map(([k, c]) => `<button type="button" data-cat="${esc(k)}" class="${k === sel ? on : off}"><span class="w-7 h-7 rounded ${k === sel ? 'bg-primary-container/40' : 'bg-surface-container-highest'} flex items-center justify-center"><span class="material-symbols-outlined text-[18px]">${esc(c.i)}</span></span><span class="font-label-sm text-label-sm font-bold ${k === sel ? 'text-primary' : 'text-on-surface'} truncate leading-tight">${esc(c.t)}</span></button>`).join('')
        || '<p class="col-span-2 text-on-surface-variant font-body-sm">Nenhuma categoria disponível no momento.</p>';
      const l = $('#selectedCategoryLabel'); if (l) l.textContent = sel ? CAT[sel].t.toUpperCase() : '—';
    };
    box.addEventListener('click', e => { const b = e.target.closest('[data-cat]'); if (b) { sel = b.dataset.cat; desenhar(); } });
    desenhar();
    return () => sel;
  }
  function initRegistro() {
    const form = $('#incidentForm');
    $$('input[type=text],textarea', form).forEach(i => { i.value = ''; }); // o layout vinha com dados de exemplo
    $('#inputAddress').placeholder = 'Rua, número - bairro, cidade'; $('#inputAddress').maxLength = 255;
    const compl = $('input[placeholder^="Complemento"]', form); if (compl) compl.maxLength = 255;
    $('#incidentTextarea').maxLength = 1000;
    fotosRegistro();
    const enviar = $('#btnSubmitDispatch'); if (enviar.lastChild) enviar.lastChild.textContent = ' REGISTRAR OCORRÊNCIA';
    const cancelar = $('#btnCancelCrosshair');
    if (cancelar) { if (cancelar.lastChild) cancelar.lastChild.textContent = ' Cancelar'; cancelar.addEventListener('click', e => { e.stopImmediatePropagation(); location.href = 'minhas-solicitacoes.html'; }, true); }
    if ($('#charCount')) $('#charCount').textContent = '0/400';
    const getCat = chipsCategorias();
    const pb = $$('.prio-btn');
    let prio = PRIO_BTN[(pb.find(b => b.classList.contains('bg-primary-container/20')) || pb[pb.length - 1]).dataset.prio];
    pb.forEach(b => b.addEventListener('click', () => prio = PRIO_BTN[b.dataset.prio]));
    form.addEventListener('submit', async e => {
      e.preventDefault(); e.stopImmediatePropagation();
      if (!getCat()) { toast('Escolha uma categoria.', true); return; }
      const btn = $('#btnSubmitDispatch'); btn.disabled = true;
      const body = {
        categoria: getCat(), prioridade: prio,
        localizacao: $('#inputAddress').value.trim(),
        complemento: ($('input[placeholder^="Complemento"]', form)?.value || '').trim() || null,
        descricao: $('#incidentTextarea').value.trim(),
        latitude: COORD?.lat ?? null, longitude: COORD?.lng ?? null
      };
      try {
        // problema + solicitacao numa unica chamada (tudo ou nada: se uma regra falhar, nada fica gravado)
        const s = await api('/solicitacoes/completo', { method: 'POST', body });
        for (const f of FOTOS) { try { await enviarFoto(s.id, f); } catch (err) { toast('Foto não enviada: ' + err.message, true); } }
        location.href = 'sucesso.html?id=' + s.id;
      } catch (err) { toast(err.message, true); btn.disabled = false; }
    }, true);
    mapaRegistro();
  }

  /* ---------- sucesso ---------- */
  const itemInfo = (ico, rot, val) => `<div class="flex flex-col gap-1"><span class="font-label-sm text-label-sm text-outline uppercase tracking-wider">${rot}</span><div class="flex items-center gap-space-sm bg-surface-container-lowest px-space-md py-space-sm rounded"><span class="material-symbols-outlined text-outline text-base">${ico}</span><span class="font-body-md text-body-md text-on-surface">${val}</span></div></div>`;
  async function initSucesso() {
    const id = new URLSearchParams(location.search).get('id');
    if (!id) return telaVazia({ icone: 'receipt_long', titulo: 'Nenhuma ocorrência para mostrar', texto: 'Registre um problema para receber o protocolo e o prazo de atendimento.', href: 'registro.html', acao: 'Registrar ocorrência' });
    let s;
    try { s = await api('/solicitacoes/' + id); }
    catch (err) { return telaVazia({ icone: 'search_off', titulo: 'Ocorrência não encontrada', texto: err.status === 403 ? 'Você não tem acesso a esta ocorrência.' : 'Não encontramos esta ocorrência.', href: 'minhas-solicitacoes.html', acao: 'Minhas solicitações' }); }
    $('#sc-proto').textContent = proto(s.id);
    $('#sc-acompanhar').href = 'detalhe.html?id=' + s.id;
    $('#sc-dados').innerHTML = itemInfo('category', 'Categoria', CAT[s.problemaCategoria].t) + itemInfo('flag', 'Prioridade', PRIO_TXT[s.problemaPrioridade])
      + itemInfo('pin_drop', 'Local', esc(s.problemaLocalizacao)) + itemInfo('event', 'Prazo de atendimento', fmtDia(s.prazo));
  }

  /* ---------- minhas solicitacoes ---------- */
  function card(s) {
    const c = CAT[s.problemaCategoria], st = ST[s.status], sl = sla(s);
    const barra = sl.atraso ? 'bg-error' : 'bg-primary';
    return `<div class="incident-card bg-surface-container-low rounded-lg p-space-md shadow-sm transition-all flex flex-col gap-space-sm" data-status="${st.card}" data-cat="${c.c}">
      <div class="flex flex-col md:flex-row md:items-center justify-between gap-space-xs">
        <div class="flex items-center gap-space-sm">
          <span class="font-display-stat text-headline-sm text-primary font-bold tracking-tight">${proto(s.id)}</span>
          <span class="${st.c} font-label-sm text-label-sm uppercase px-space-sm py-0.5 rounded">${st.t}</span>
          <span class="font-label-sm text-label-sm bg-surface-container-high text-on-surface-variant px-space-xs py-0.5 rounded uppercase">${c.t}</span>
        </div>
        <div class="flex items-center gap-space-sm">
          <span class="font-label-sm text-label-sm text-on-surface-variant">Aberto em ${fmtData(s.dataAbertura)}</span>
          <button class="p-space-xs rounded hover:bg-surface-container text-on-surface-variant flex items-center justify-center" onclick="toggleDetails('details-${s.id}', this)"><span class="material-symbols-outlined text-sm transition-transform">expand_more</span></button>
        </div>
      </div>
      <div class="grid grid-cols-1 md:grid-cols-12 gap-space-sm items-center">
        <div class="md:col-span-6 flex flex-col">
          <span class="font-headline-sm text-headline-sm text-on-surface flex items-center gap-space-xs"><span class="material-symbols-outlined text-primary text-base">pin_drop</span> ${esc(s.problemaLocalizacao)}</span>
          <span class="font-body-sm text-body-sm text-on-surface-variant">${esc(s.problemaDescricao)}</span>
        </div>
        <div class="md:col-span-3 flex flex-col gap-1">
          <div class="flex items-center justify-between text-on-surface-variant font-label-sm text-label-sm"><span>Prazo até ${fmtDia(s.prazo)}</span><span class="${sl.atraso ? 'text-error' : 'text-primary'} font-bold">${sl.txt}</span></div>
          <div class="w-full bg-surface-container-highest h-1.5 rounded-full overflow-hidden"><div class="${barra} h-full rounded-full" style="width:${sl.pct}%"></div></div>
        </div>
        <div class="md:col-span-3 flex items-center gap-space-xs justify-start md:justify-end bg-surface-container-high/60 px-space-sm py-space-xs rounded">
          <span class="material-symbols-outlined text-primary text-sm">engineering</span>
          <span class="font-label-sm text-label-sm text-on-surface font-semibold">${esc(s.responsavel || 'Aguardando designação')}</span>
        </div>
      </div>
      <div id="details-${s.id}" class="hidden">
        <div class="flex flex-col gap-space-xs bg-surface-container p-space-sm rounded font-body-sm text-body-sm text-on-surface-variant">
          ${s.problemaComplemento ? `<span><b>Referência:</b> ${esc(s.problemaComplemento)}</span>` : ''}
          <span><b>Prioridade:</b> ${PRIO[s.problemaPrioridade].t}</span>
          ${s.resolucao ? `<span><b>Resolução:</b> ${esc(s.resolucao)}</span>` : ''}
          ${s.justificativaReabertura ? `<span><b>Justificativa de reabertura:</b> ${esc(s.justificativaReabertura)}</span>` : ''}
          <a href="detalhe.html?id=${s.id}" class="text-primary font-bold">Ver detalhes da ocorrência →</a>
        </div>
      </div>
    </div>`;
  }
  async function initMinhas() {
    const list = await api('/solicitacoes/pessoa/' + me().id);
    const box = $('.incident-card').parentElement;
    const n = k => list.filter(s => ST[s.status].card === k).length;
    const rot = { all: ['Todas', list.length], andamento: ['Em Andamento', n('andamento')], critica: ['Atrasadas', n('critica')], concluida: ['Concluídas', n('concluida')] };
    $$('button[data-status]').forEach(b => { const r = rot[b.dataset.status]; if (r) b.textContent = `${r[0]} (${r[1]})`; });
    box.innerHTML = list.length ? list.sort((a, b) => b.id - a.id).map(card).join('')
      : estadoVazio({ icone: 'inbox', titulo: 'Você ainda não registrou nenhuma ocorrência', texto: 'Quando você registrar um problema urbano, ele aparece aqui com o protocolo, o prazo e todas as atualizações.', href: 'registro.html', acao: 'Registrar ocorrência' });
  }

  /* ---------- painel administrativo ---------- */
  function linha(s) {
    const c = CAT[s.problemaCategoria], p = PRIO[s.problemaPrioridade], st = ST[s.status], sl = sla(s);
    return `<tr class="incident-row ${s.status === 'ATRASADA' ? 'bg-error-container/15' : ''}" data-cat="${s.problemaCategoria}" data-prio="${s.problemaPrioridade}" data-status="${s.status}" data-busca="${esc((proto(s.id) + ' ' + s.problemaLocalizacao + ' ' + (s.problemaComplemento || '') + ' ' + s.pessoaNome + ' ' + (s.responsavel || '')).toLowerCase())}">
      <td class="py-2.5 px-3 font-label-md text-label-md font-bold text-primary whitespace-nowrap">${proto(s.id)}</td>
      <td class="py-2.5 px-2 whitespace-nowrap"><span class="px-2 py-0.5 rounded ${p.c} font-label-sm text-label-sm font-bold w-max block">${PRIO_TXT[s.problemaPrioridade]}</span></td>
      <td class="py-2.5 px-3 whitespace-nowrap"><div class="flex items-center gap-1.5"><span class="material-symbols-outlined text-[16px] text-primary">${c.i}</span><span class="font-medium">${c.t}</span></div></td>
      <td class="py-2.5 px-3"><div class="flex flex-col"><span class="font-medium text-on-surface">${esc(s.problemaLocalizacao)}</span><span class="font-label-sm text-label-sm text-on-surface-variant">${esc(s.pessoaNome)}</span></div></td>
      <td class="py-2.5 px-3 whitespace-nowrap"><div class="flex flex-col"><span class="font-label-sm text-label-sm ${sl.atraso ? 'text-error' : 'text-on-surface'} font-bold">${st.t} · ${sl.txt}</span><span class="font-label-sm text-label-sm text-outline">Prazo: ${fmtDia(s.prazo)}</span></div></td>
      <td class="py-2.5 px-3 whitespace-nowrap"><input data-resp="${s.id}" data-st="${s.status}" value="${esc(s.responsavel || '')}" placeholder="Sem atribuição" class="bg-surface-container-lowest text-on-surface font-label-sm text-label-sm px-2 py-1 rounded w-40 focus:ring-1 focus:ring-primary focus:outline-none"></td>
      <td class="py-2.5 px-3 whitespace-nowrap text-right"><div class="flex items-center justify-end gap-1">
        <a href="detalhe.html?id=${s.id}" title="Ver detalhes" class="p-1 rounded hover:bg-surface-container text-on-surface-variant hover:text-primary"><span class="material-symbols-outlined text-[18px]">open_in_full</span></a>
        ${s.status === 'ABERTA' || s.status === 'ATRASADA' ? `<button data-start="${s.id}" title="Iniciar atendimento" class="p-1 rounded bg-primary/20 text-primary hover:bg-primary hover:text-on-primary"><span class="material-symbols-outlined text-[18px]">bolt</span></button>` : ''}
      </div></td></tr>`;
  }
  async function initPainel() {
    if (!me().admin) { acessoRestrito(); return; }
    const tb = $('#incident-table tbody');
    const opcoes = (id, lista) => lista.forEach(([v, t]) => $('#' + id).add(new Option(t, v)));
    opcoes('filter-cat', Object.entries(CAT).map(([k, v]) => [k, v.t]));
    opcoes('filter-prio', Object.entries(PRIO_TXT));
    opcoes('filter-status', Object.entries(ST).map(([k, v]) => [k, v.t]));
    let lista = [], mapa = null, grupo = null;
    const filtrar = () => {
      const q = $('#search-input').value.trim().toLowerCase(), cat = $('#filter-cat').value, pr = $('#filter-prio').value, st = $('#filter-status').value;
      $$('tr.incident-row', tb).forEach(tr => {
        const d = tr.dataset;
        tr.classList.toggle('hidden', !((!q || d.busca.includes(q)) && (!cat || d.cat === cat) && (!pr || d.prio === pr) && (!st || d.status === st)));
      });
    };
    const cards = () => {
      const n = k => lista.filter(s => s.status === k).length;
      const defs = [['', 'Total', lista.length, 'inbox', 'text-primary'], ['ABERTA', 'Abertas', n('ABERTA'), 'mark_email_unread', 'text-secondary'], ['EM_ANDAMENTO', 'Em andamento', n('EM_ANDAMENTO'), 'engineering', 'text-primary'], ['ATRASADA', 'Atrasadas', n('ATRASADA'), 'alarm', 'text-error'], ['ENCERRADA', 'Encerradas', n('ENCERRADA'), 'task_alt', 'text-tertiary']];
      $('#pn-cards').innerHTML = defs.map(([v, t, q, i, c]) => `<button data-filtro="${v}" class="text-left rounded-xl bg-surface-container p-space-md shadow-lg hover:bg-surface-container-high transition-all flex flex-col gap-1"><span class="material-symbols-outlined ${c}">${i}</span><span class="font-display-stat text-3xl font-bold text-on-surface">${q}</span><span class="font-label-sm text-label-sm text-on-surface-variant uppercase tracking-wider">${t}</span></button>`).join('');
    };
    const desenharMapa = async () => {
      let L; try { L = await carregarLeaflet(); } catch (err) { $('#pn-mapa').innerHTML = `<div class="h-full flex items-center justify-center text-on-surface-variant p-4 text-center">${esc(err.message)}</div>`; return; }
      if (!mapa) { mapa = novoMapa(L, $('#pn-mapa'), CENTRO_PADRAO, 13); grupo = L.layerGroup().addTo(mapa); }
      grupo.clearLayers();
      const com = lista.filter(s => s.latitude != null && s.longitude != null);
      com.forEach(s => pino(L, s).addTo(grupo));
      if (com.length) mapa.fitBounds(L.latLngBounds(com.map(s => [s.latitude, s.longitude])), { padding: [30, 30], maxZoom: 16 });
    };
    async function carregar() {
      try {
        lista = (await api('/solicitacoes')).sort((a, b) => b.id - a.id);
        tb.innerHTML = lista.length ? lista.map(linha).join('') : '<tr><td colspan="7" class="py-6 text-center text-on-surface-variant">Nenhuma solicitação registrada ainda.</td></tr>';
        cards(); filtrar(); desenharMapa();
      } catch (err) { toast(err.message, true); }
    }
    const patch = (id, body) => api(`/solicitacoes/${id}/status`, { method: 'PATCH', body }).then(carregar).catch(err => { toast(err.message, true); carregar(); });
    ['search-input', 'filter-cat', 'filter-prio', 'filter-status'].forEach(id => $('#' + id).addEventListener('input', filtrar));
    $('#pn-cards').addEventListener('click', e => { const b = e.target.closest('[data-filtro]'); if (b) { $('#filter-status').value = b.dataset.filtro; filtrar(); } });
    tb.addEventListener('change', e => { const i = e.target.closest('[data-resp]'); if (i) patch(i.dataset.resp, { status: i.dataset.st, responsavel: i.value.trim() }); });
    tb.addEventListener('click', e => { const b = e.target.closest('[data-start]'); if (b) patch(b.dataset.start, { status: 'EM_ANDAMENTO' }); });
    $('#pn-atualizar').addEventListener('click', carregar);
    carregar();
  }

  /* ---------- detalhe, linha do tempo e gestao ---------- */
  const ICONE_TL = { ABERTURA: 'flag', STATUS: 'sync_alt', COMENTARIO: 'chat_bubble', ANEXO: 'photo_camera' };
  async function initDetalhe() {
    const p = me(), id = new URLSearchParams(location.search).get('id');
    const volta = p.admin ? 'painel.html' : 'minhas-solicitacoes.html';
    if (!id) return telaVazia({ icone: 'search_off', titulo: 'Nenhuma ocorrência selecionada', texto: 'Escolha uma ocorrência na lista para ver os detalhes.', href: volta, acao: 'Ver ocorrências' });
    $('#dt-voltar').href = volta;
    let s;
    try { s = await api('/solicitacoes/' + id); }
    catch (err) {
      const semAcesso = err.status === 403;
      return telaVazia({ icone: semAcesso ? 'lock' : 'search_off', titulo: semAcesso ? 'Sem acesso a esta ocorrência' : 'Ocorrência não encontrada',
        texto: semAcesso ? 'Você só pode ver as ocorrências que registrou.' : 'Ela pode ter sido removida ou o endereço está incorreto.', href: volta, acao: 'Voltar' });
    }
    const c = CAT[s.problemaCategoria], st = ST[s.status], sl = sla(s);
    document.title = proto(s.id) + ' · Cidade Ativa';
    $('#dt-titulo').textContent = `${proto(s.id)} · ${c.t}`;
    $('#dt-chips').innerHTML = `<span class="${st.c} font-label-sm text-label-sm uppercase px-space-sm py-0.5 rounded">${st.t}</span>
      <span class="${PRIO[s.problemaPrioridade].c} font-label-sm text-label-sm uppercase px-space-sm py-0.5 rounded">Prioridade ${PRIO_TXT[s.problemaPrioridade]}</span>`;
    $('#dt-dados').innerHTML = `<div class="sm:col-span-2">${itemInfo('pin_drop', 'Local', esc(s.problemaLocalizacao))}</div>`
      + (s.problemaComplemento ? itemInfo('near_me', 'Ponto de referência', esc(s.problemaComplemento)) : '')
      + `<div class="sm:col-span-2">${itemInfo('description', 'Descrição', esc(s.problemaDescricao))}</div>`
      + (p.admin ? itemInfo('person', 'Munícipe', esc(s.pessoaNome)) : '')
      + itemInfo('event', 'Aberta em', fmtData(s.dataAbertura))
      + itemInfo('engineering', 'Responsável', esc(s.responsavel || 'Aguardando designação'))
      + (s.resolucao ? `<div class="sm:col-span-2">${itemInfo('task_alt', 'Resolução', esc(s.resolucao))}</div>` : '')
      + (s.justificativaReabertura ? `<div class="sm:col-span-2">${itemInfo('replay', 'Justificativa da reabertura', esc(s.justificativaReabertura))}</div>` : '');
    $('#dt-prazo').innerHTML = `<div class="flex items-center justify-between font-label-md text-label-md"><span class="text-on-surface-variant">Até ${fmtDia(s.prazo)}</span><span class="${sl.atraso ? 'text-error' : 'text-primary'} font-bold">${sl.txt}</span></div>
      <div class="w-full bg-surface-container-highest h-2 rounded-full overflow-hidden"><div class="${sl.atraso ? 'bg-error' : 'bg-primary'} h-full rounded-full" style="width:${sl.pct}%"></div></div>`;
    if (s.latitude != null && s.longitude != null) {
      $('#dt-mapa-card').classList.remove('hidden');
      carregarLeaflet().then(L => { const m = novoMapa(L, $('#dt-mapa'), [s.latitude, s.longitude], 17); pino(L, s).addTo(m); })
        .catch(err => { $('#dt-mapa').innerHTML = `<div class="h-full flex items-center justify-center text-on-surface-variant p-4 text-center">${esc(err.message)}</div>`; });
    }
    const tl = $('#dt-timeline');
    async function linhaDoTempo() {
      const lista = await api(`/solicitacoes/${id}/atualizacoes`);
      tl.innerHTML = lista.map(a => `<li class="flex gap-space-sm"><div class="w-8 h-8 shrink-0 rounded-full ${a.tipo === 'COMENTARIO' ? 'bg-primary/20 text-primary' : 'bg-surface-container-high text-on-surface-variant'} flex items-center justify-center"><span class="material-symbols-outlined text-[18px]">${ICONE_TL[a.tipo]}</span></div>
        <div class="flex flex-col min-w-0"><span class="font-label-sm text-label-sm text-outline">${esc(a.autor)} · ${fmtData(a.data)}</span><span class="font-body-sm text-body-sm text-on-surface break-words">${esc(a.texto)}</span></div></li>`).join('')
        || '<li class="text-on-surface-variant font-body-sm">Sem atualizações ainda.</li>';
    }
    await linhaDoTempo().catch(err => toast(err.message, true));
    const galeria = $('#dt-fotos');
    async function fotos() {
      const lista = await api(`/solicitacoes/${id}/anexos`);
      galeria.innerHTML = lista.length ? lista.map(f => `<a href="/anexos/${f.id}" target="_blank" rel="noopener" title="${esc(f.nome)}"><img src="/anexos/${f.id}" alt="${esc(f.nome)}" class="w-full h-28 object-cover rounded"></a>`).join('')
        : '<span class="font-body-sm text-body-sm text-on-surface-variant col-span-full">Nenhuma foto enviada.</span>';
    }
    await fotos().catch(() => {});
    $('#dt-foto-input').addEventListener('change', async e => {
      const f = e.target.files[0]; e.target.value = ''; if (!f) return;
      try { await enviarFoto(id, f); toast('Foto adicionada.'); await fotos(); await linhaDoTempo(); } catch (err) { toast(err.message, true); }
    });
    $('#dt-enviar').addEventListener('click', async () => {
      const campo = $('#dt-comentario'), texto = campo.value.trim(); if (!texto) return;
      try { await api(`/solicitacoes/${id}/atualizacoes`, { method: 'POST', body: { texto } }); campo.value = ''; await linhaDoTempo(); }
      catch (err) { toast(err.message, true); }
    });
    if (p.admin) { $('#dt-acoes').classList.remove('hidden'); $('#dt-status').addEventListener('click', () => abrirModal(s)); }
  }

  function abrirModal(s) {
    const m = document.createElement('div');
    m.className = 'fixed inset-0 z-[99999] bg-black/60 flex items-center justify-center p-4';
    const opt = v => `<option value="${v}" ${v === s.status ? 'selected' : ''}>${ST[v].t}</option>`;
    m.innerHTML = `<div class="bg-surface-container-low text-on-surface rounded-lg p-6 w-full max-w-md flex flex-col gap-3">
      <h3 class="font-headline-sm text-headline-sm text-primary">Atualizar ${proto(s.id)}</h3>
      <label class="text-sm">Novo status<select id="m-st" class="w-full bg-surface-container text-on-surface rounded p-2 mt-1">${['ABERTA', 'EM_ANDAMENTO', 'ENCERRADA'].map(opt).join('')}</select></label>
      <label class="text-sm">Responsável<input id="m-resp" value="${esc(s.responsavel || '')}" class="w-full bg-surface-container text-on-surface rounded p-2 mt-1"></label>
      <label class="text-sm" id="m-txt-l">Resolução<textarea id="m-txt" rows="3" class="w-full bg-surface-container text-on-surface rounded p-2 mt-1"></textarea></label>
      <p class="text-xs text-on-surface-variant">Uma solicitação encerrada só pode ser reaberta (ABERTA) com justificativa.</p>
      <div class="flex justify-end gap-2"><button id="m-x" class="px-4 py-2 rounded bg-surface-container-high">Cancelar</button><button id="m-ok" class="px-4 py-2 rounded bg-primary text-on-primary font-bold">Salvar</button></div></div>`;
    document.body.appendChild(m);
    const st = $('#m-st', m), lbl = $('#m-txt-l', m);
    const ajusta = () => lbl.firstChild.textContent = st.value === 'ABERTA' && s.status === 'ENCERRADA' ? 'Justificativa da reabertura' : 'Resolução';
    st.addEventListener('change', ajusta); ajusta();
    $('#m-x', m).onclick = () => m.remove();
    $('#m-ok', m).onclick = async () => {
      const txt = $('#m-txt', m).value.trim(), novo = st.value;
      const body = { status: novo, responsavel: $('#m-resp', m).value.trim() || null };
      if (novo === 'ENCERRADA') body.resolucao = txt || null;
      if (novo === 'ABERTA' && s.status === 'ENCERRADA') body.justificativaReabertura = txt || null;
      try { await api(`/solicitacoes/${s.id}/status`, { method: 'PATCH', body }); toast('Status atualizado.'); setTimeout(() => location.reload(), 600); }
      catch (err) { toast(err.message, true); }
    };
  }

  /* ---------- perfil ---------- */
  async function initPerfil() {
    const p = await api('/pessoas/' + me().id);
    const tel = p.telefone.length === 11 ? `(${p.telefone.slice(0, 2)}) ${p.telefone.slice(2, 7)}-${p.telefone.slice(7)}` : `(${p.telefone.slice(0, 2)}) ${p.telefone.slice(2, 6)}-${p.telefone.slice(6)}`;
    const set = (id, v) => { $('#' + id).textContent = v; };
    set('pf-nome', p.nome); set('pf-email', p.email); set('pf-tel', tel);
    set('pf-cpf', `***.${p.cpf.slice(3, 6)}.${p.cpf.slice(6, 9)}-**`); set('pf-desde', fmtDia(p.dataCadastro));
    const on = p.doisFatoresAtivo, badge = $('#pf-2fa-badge');
    badge.textContent = on ? 'Ativo' : 'Desativado';
    badge.className = 'px-space-xs py-0.5 rounded font-label-sm text-label-sm uppercase tracking-widest ' + (on ? 'bg-tertiary/20 text-tertiary' : 'bg-surface-container-high text-on-surface-variant');
    $('#btn-2fa-txt').textContent = on ? 'Desativar verificação em duas etapas' : 'Ativar verificação em duas etapas';
    $('#btn-2fa-toggle').addEventListener('click', () => on ? desativar2fa() : ativar2fa());
    // editar nome e telefone
    const cab = $('#pf-nome').closest('section').firstElementChild;
    cab.insertAdjacentHTML('beforeend', '<button id="pf-editar" class="ml-auto flex items-center gap-1 px-space-sm py-space-xs rounded bg-surface-container-high text-on-surface font-label-md text-label-md font-bold uppercase tracking-wider hover:bg-surface-container-highest"><span class="material-symbols-outlined text-sm">edit</span><span>Editar</span></button>');
    $('#pf-editar').addEventListener('click', () => editarPerfil(p, tel));
  }
  function editarPerfil(p, tel) {
    const troca = (id, valor) => { $('#' + id).outerHTML = `<input id="${id}" value="${esc(valor)}" class="w-full bg-transparent text-on-surface font-body-md focus:outline-none">`; };
    troca('pf-nome', p.nome); troca('pf-tel', tel);
    const ni = $('#pf-nome'), ti = $('#pf-tel');
    ni.maxLength = 120; ti.maxLength = 15; ti.setAttribute('inputmode', 'tel'); soDigitos(ti);
    ni.addEventListener('input', () => { const x = filtroNome(ni.value); if (x !== ni.value) ni.value = x; });
    ti.addEventListener('input', () => { ti.value = mascaraTel(ti.value); });
    ni.focus();
    const btn = $('#pf-editar'); btn.lastElementChild.textContent = 'Salvar';
    btn.replaceWith(btn.cloneNode(true)); // remove o clique de "editar"
    $('#pf-editar').addEventListener('click', async () => {
      const invalido = erroNome($('#pf-nome').value) || erroTel($('#pf-tel').value);
      if (invalido) return toast(invalido, true);
      try { await api('/pessoas/me', { method: 'PUT', body: { nome: $('#pf-nome').value.trim(), telefone: $('#pf-tel').value.trim() } }); toast('Dados atualizados.'); setTimeout(() => location.reload(), 600); }
      catch (err) { toast(err.message, true); }
    });
  }

  function modal(html) {
    const m = document.createElement('div');
    m.className = 'fixed inset-0 z-[99999] bg-black/60 flex items-center justify-center p-4';
    m.innerHTML = `<div class="bg-surface-container-low text-on-surface rounded-lg p-6 w-full max-w-md flex flex-col gap-3 max-h-[90vh] overflow-y-auto">${html}</div>`;
    document.body.appendChild(m);
    m.addEventListener('click', e => { if (e.target === m) m.remove(); });
    return m;
  }
  async function ativar2fa() {
    let r;
    try { r = await api('/auth/2fa/ativar/enviar', { method: 'POST', semRedirect: true }); } catch (err) { return toast(err.message, true); }
    const m = modal(`<h3 class="font-headline-sm text-headline-sm text-primary">Ativar verificação em duas etapas</h3>
      <p class="text-sm text-on-surface-variant">Enviamos um código de 6 dígitos para <b class="text-on-surface">${esc(r.emailMascarado)}</b>. Digite-o abaixo para confirmar.</p>
      <p id="m-aviso" class="text-xs text-secondary ${r.emailEnviado ? 'hidden' : ''}">Modo desenvolvimento: SMTP não configurado. O código está no console do servidor.</p>
      <input id="c2fa" inputmode="numeric" maxlength="6" placeholder="000000" class="bg-surface-container text-on-surface text-center tracking-[0.4em] text-xl rounded p-2">
      <div class="flex items-center justify-between gap-2"><button id="re2" class="text-sm text-primary">Reenviar código</button>
        <div class="flex gap-2"><button id="x2" class="px-4 py-2 rounded bg-surface-container-high">Cancelar</button><button id="ok2" class="px-4 py-2 rounded bg-primary text-on-primary font-bold">Confirmar</button></div></div>`);
    $('#c2fa', m).focus();
    $('#x2', m).onclick = () => m.remove();
    $('#re2', m).onclick = async () => {
      try { const n = await api('/auth/2fa/ativar/enviar', { method: 'POST', semRedirect: true }); $('#m-aviso', m).classList.toggle('hidden', n.emailEnviado); toast('Novo código enviado.'); }
      catch (err) { toast(err.message, true); }
    };
    $('#ok2', m).onclick = async () => {
      try { await api('/auth/2fa/ativar', { method: 'POST', body: { codigo: $('#c2fa', m).value.trim() }, semRedirect: true }); toast('Verificação em duas etapas ativada.'); setTimeout(() => location.reload(), 700); }
      catch (err) { toast(err.message, true); }
    };
  }
  function desativar2fa() {
    const m = modal(`<h3 class="font-headline-sm text-headline-sm text-primary">Desativar verificação em duas etapas</h3>
      <p class="text-sm text-on-surface-variant">Confirme sua senha para desativar.</p>
      <input id="s2" type="password" placeholder="Senha" autocomplete="current-password" class="bg-surface-container text-on-surface rounded p-2">
      <div class="flex justify-end gap-2"><button id="x3" class="px-4 py-2 rounded bg-surface-container-high">Fechar</button><button id="ok3" class="px-4 py-2 rounded bg-error text-on-error font-bold">Desativar</button></div>`);
    $('#s2', m).focus();
    $('#x3', m).onclick = () => m.remove();
    $('#ok3', m).onclick = async () => {
      try { await api('/auth/2fa/desativar', { method: 'POST', body: { senha: $('#s2', m).value }, semRedirect: true }); toast('Verificação em duas etapas desativada.'); setTimeout(() => location.reload(), 700); }
      catch (err) { toast(err.message, true); }
    };
  }

  /* ---------- portal / login / cadastro: links extras ---------- */
  // As telas do Stitch vem com dados de exemplo nos campos; limpa para o usuario digitar os dele
  const limparCampos = () => $$('input[type=text],input[type=email],input[type=tel],input[type=password]').forEach(i => { i.value = ''; });
  function initLogin2fa() {
    $('#voltar-2fa')?.addEventListener('click', () => { location.href = 'login.html'; });
    $('#reenviar-2fa')?.addEventListener('click', async e => {
      try { const r = await api('/auth/2fa/reenviar', { method: 'POST', semRedirect: true }); avisoEnvio(r); toast('Novo código enviado.'); esperaReenvio(e.currentTarget); }
      catch (err) { toast(err.message, true); }
    });
    const c = $('#codigo-2fa');
    c?.addEventListener('input', () => { c.value = c.value.replace(/\D/g, ''); if (c.value.length === 6) window.appVerificar2fa(); });
  }
  function extras() {
    if (page === 'login' || page === 'cadastro') limparCampos();
    if (page === 'login') {
      validacaoLogin(); botoesSociais('ou entre com'); avisosLogin(); initLogin2fa();
      const guardado = sessionStorage.getItem('pre2fa'); // veio do cadastro: o codigo ja foi enviado
      if (guardado && new URLSearchParams(location.search).get('etapa') === '2fa') { sessionStorage.removeItem('pre2fa'); mostrarEtapa2fa(JSON.parse(guardado)); }
    }
    if (page === 'cadastro') { botoesSociais('ou cadastre-se com'); validacaoCadastro(); prefillCadastro(); }
  }

  /* ---------- comunidade (ocorrencias abertas e apoio) ---------- */
  async function initComunidade() {
    let lista = [], mapa = null, grupo = null;
    Object.entries(CAT).forEach(([k, c]) => $('#cm-cat').add(new Option(c.t, k)));
    const cardCm = o => {
      const c = CAT[o.categoria], st = ST[o.status];
      const acao = o.minha ? `<span class="font-label-sm text-label-sm text-primary uppercase">Sua ocorrência · ${o.apoios} apoio(s)</span>`
        : `<button data-apoio="${o.id}" class="flex items-center gap-1 px-space-sm py-space-xs rounded font-label-md text-label-md font-bold uppercase tracking-wider transition-all ${o.apoiou ? 'bg-primary text-on-primary' : 'bg-surface-container-high text-on-surface hover:bg-surface-container-highest'}"><span class="material-symbols-outlined text-sm">thumb_up</span>${o.apoiou ? 'Apoiado' : 'Apoiar'} (${o.apoios})</button>`;
      return `<div class="rounded-xl bg-surface-container-low p-space-md shadow-lg flex flex-col gap-space-sm">
        <div class="flex items-center justify-between gap-2"><div class="flex items-center gap-1.5 text-primary"><span class="material-symbols-outlined">${c.i}</span><b class="font-label-md text-label-md">${c.t}</b></div><span class="${st.c} font-label-sm text-label-sm uppercase px-2 py-0.5 rounded">${st.t}</span></div>
        <div class="font-body-md text-body-md text-on-surface flex items-start gap-1"><span class="material-symbols-outlined text-sm mt-1">pin_drop</span>${esc(o.localizacao)}</div>
        <p class="font-body-sm text-body-sm text-on-surface-variant">${esc(o.descricao)}</p>
        <div class="flex items-center justify-between mt-auto"><span class="font-label-sm text-label-sm text-outline">${fmtData(o.dataAbertura)}</span>${acao}</div></div>`;
    };
    const filtradas = () => {
      const q = $('#cm-busca').value.trim().toLowerCase(), cat = $('#cm-cat').value;
      return lista.filter(o => (!cat || o.categoria === cat) && (!q || (o.localizacao + ' ' + o.descricao).toLowerCase().includes(q)));
    };
    const desenhar = () => {
      const l = filtradas();
      $('#cm-lista').innerHTML = l.length ? l.map(cardCm).join('') : estadoVazio({ icone: 'groups', titulo: lista.length ? 'Nenhuma ocorrência com esses filtros' : 'Ainda não há ocorrências em aberto', texto: lista.length ? 'Tente outra categoria ou outra busca.' : 'Quando alguém registrar um problema, ele aparece aqui para a comunidade apoiar.' });
      carregarLeaflet().then(L => {
        if (!mapa) { mapa = novoMapa(L, $('#cm-mapa'), CENTRO_PADRAO, 13); grupo = L.layerGroup().addTo(mapa); }
        grupo.clearLayers();
        const com = l.filter(o => o.latitude != null && o.longitude != null);
        com.forEach(o => pino(L, { id: o.id, status: o.status, latitude: o.latitude, longitude: o.longitude, problemaCategoria: o.categoria, problemaLocalizacao: o.localizacao }, false).addTo(grupo));
        if (com.length && !desenhar.ajustado) { mapa.fitBounds(L.latLngBounds(com.map(o => [o.latitude, o.longitude])), { padding: [30, 30], maxZoom: 16 }); desenhar.ajustado = true; }
      }).catch(() => {});
    };
    lista = await api('/comunidade');
    desenhar();
    ['cm-busca', 'cm-cat'].forEach(id => $('#' + id).addEventListener('input', desenhar));
    $('#cm-lista').addEventListener('click', async e => {
      const b = e.target.closest('[data-apoio]'); if (!b) return;
      try {
        const r = await api(`/solicitacoes/${b.dataset.apoio}/apoio`, { method: 'POST' });
        const o = lista.find(x => x.id === +b.dataset.apoio); o.apoiou = r.apoiou; o.apoios = r.apoios; desenhar();
      } catch (err) { toast(err.message, true); }
    });
  }

  /* ---------- gerenciar pessoas (admin) ---------- */
  async function initPessoas() {
    if (!me().admin) { acessoRestrito(); return; }
    const tb = $('#pessoas-table tbody');
    const hoje = (() => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`; })();
    let lista = [];
    const tel = t => t.length === 11 ? `(${t.slice(0, 2)}) ${t.slice(2, 7)}-${t.slice(7)}` : `(${t.slice(0, 2)}) ${t.slice(2, 6)}-${t.slice(6)}`;
    const btn = (attr, id, rotulo, cor) => `<button ${attr}="${id}" class="px-2 py-1 rounded ${cor} font-label-sm text-label-sm font-bold uppercase">${rotulo}</button>`;
    const desenhar = () => {
      const q = $('#ps-busca').value.trim().toLowerCase();
      tb.innerHTML = lista.filter(p => !q || (p.nome + ' ' + p.email).toLowerCase().includes(q)).map(p => {
        const bloq = p.bloqueadaAte && p.bloqueadaAte >= hoje, eu = p.id === me().id;
        return `<tr><td class="py-2.5 px-3 font-medium text-on-surface">${esc(p.nome)}${eu ? ' <span class="text-primary text-xs">(você)</span>' : ''}</td>
          <td class="py-2.5 px-3">${esc(p.email)}</td><td class="py-2.5 px-3 whitespace-nowrap">${esc(tel(p.telefone))}</td>
          <td class="py-2.5 px-3 whitespace-nowrap">${fmtDia(p.dataCadastro)}</td>
          <td class="py-2.5 px-3">${p.doisFatoresAtivo ? '<span class="text-tertiary">Ativo</span>' : '<span class="text-outline">Não</span>'}</td>
          <td class="py-2.5 px-3 whitespace-nowrap">${bloq ? `<span class="text-error font-bold">Bloqueada até ${fmtDia(p.bloqueadaAte)}</span>` : '<span class="text-on-surface-variant">Ativa</span>'}</td>
          <td class="py-2.5 px-3 text-right whitespace-nowrap">${eu ? '<span class="text-outline">—</span>' : `<div class="flex justify-end gap-1">${bloq ? btn('data-desb', p.id, 'Desbloquear', 'bg-surface-container-high text-on-surface') : btn('data-bloq', p.id, 'Bloquear', 'bg-secondary-container text-on-secondary-container')}${btn('data-del', p.id, 'Excluir', 'bg-error/20 text-error')}</div>`}</td></tr>`;
      }).join('') || '<tr><td colspan="7" class="py-6 text-center text-on-surface-variant">Nenhuma pessoa encontrada.</td></tr>';
    };
    const carregar = async () => { lista = await api('/pessoas'); desenhar(); };
    const bloquear = (id, dias) => api(`/pessoas/${id}/bloqueio`, { method: 'PATCH', body: { dias } }).then(carregar).catch(err => toast(err.message, true));
    $('#ps-busca').addEventListener('input', desenhar);
    tb.addEventListener('click', async e => {
      const b = e.target.closest('button'); if (!b) return;
      if (b.dataset.desb) return bloquear(b.dataset.desb, 0);
      if (b.dataset.del) {
        if (!confirm('Excluir esta conta? Só é possível se a pessoa não tiver ocorrências registradas.')) return;
        return api('/pessoas/' + b.dataset.del, { method: 'DELETE' }).then(() => { toast('Conta excluída.'); return carregar(); }).catch(err => toast(err.message, true));
      }
      if (b.dataset.bloq) {
        const m = modal(`<h3 class="font-headline-sm text-headline-sm text-primary">Bloquear novas solicitações</h3>
          <p class="text-sm text-on-surface-variant">A pessoa continua acessando o sistema, mas não consegue abrir novas ocorrências durante o período.</p>
          <select id="bq-dias" class="bg-surface-container text-on-surface rounded p-2"><option value="1">1 dia</option><option value="7" selected>7 dias</option><option value="30">30 dias</option><option value="90">90 dias</option></select>
          <div class="flex justify-end gap-2"><button id="bq-x" class="px-4 py-2 rounded bg-surface-container-high">Cancelar</button><button id="bq-ok" class="px-4 py-2 rounded bg-error text-on-error font-bold">Bloquear</button></div>`);
        $('#bq-x', m).onclick = () => m.remove();
        $('#bq-ok', m).onclick = () => { const dias = +$('#bq-dias', m).value; m.remove(); bloquear(b.dataset.bloq, dias); };
      }
    });
    await carregar();
  }

  /* ---------- gerenciar categorias (admin) ---------- */
  const ICONES = [['construction', 'Obra / Buraco'], ['lightbulb', 'Lâmpada'], ['traffic', 'Trânsito'], ['delete', 'Lixo'], ['park', 'Árvore'], ['water_drop', 'Água'], ['pets', 'Animais'], ['local_fire_department', 'Incêndio'], ['directions_bus', 'Transporte'], ['bolt', 'Energia'], ['signpost', 'Sinalização'], ['build', 'Reparo'], ['report', 'Denúncia'], ['cleaning_services', 'Limpeza'], ['apartment', 'Prédio'], ['volume_up', 'Ruído'], ['fence', 'Muro / Cerca'], ['warning', 'Alerta'], ['category', 'Outro']];
  async function initCategorias() {
    if (!me().admin) { acessoRestrito(); return; }
    const tb = $('#cat-table tbody');
    const opcoes = sel => ICONES.map(([v, t]) => `<option value="${v}" ${v === sel ? 'selected' : ''}>${t}</option>`).join('');
    $('#ct-icone').innerHTML = opcoes('category');
    let lista = [];
    const btn = (attr, id, rotulo, cor) => `<button ${attr}="${id}" class="px-2 py-1 rounded ${cor} font-label-sm text-label-sm font-bold uppercase">${rotulo}</button>`;
    const desenhar = () => {
      tb.innerHTML = lista.map(c => `<tr><td class="py-2.5 px-3"><div class="flex items-center gap-2"><span class="material-symbols-outlined text-primary">${esc(c.icone)}</span><span class="font-medium text-on-surface">${esc(c.nome)}</span></div></td>
        <td class="py-2.5 px-3 font-mono text-xs text-on-surface-variant">${esc(c.codigo)}</td><td class="py-2.5 px-3">${c.ocorrencias}</td>
        <td class="py-2.5 px-3">${c.ativa ? '<span class="text-tertiary">Ativa</span>' : '<span class="text-outline">Desativada</span>'}</td>
        <td class="py-2.5 px-3 text-right whitespace-nowrap"><div class="flex justify-end gap-1">${btn('data-edit', c.id, 'Editar', 'bg-surface-container-high text-on-surface')}${btn('data-toggle', c.id, c.ativa ? 'Desativar' : 'Ativar', 'bg-secondary-container text-on-secondary-container')}${btn('data-del', c.id, 'Excluir', 'bg-error/20 text-error')}</div></td></tr>`).join('')
        || '<tr><td colspan="5" class="py-6 text-center text-on-surface-variant">Nenhuma categoria.</td></tr>';
    };
    const carregar = async () => { lista = await api('/categorias'); desenhar(); };
    const salvar = (id, corpo) => api(id ? '/categorias/' + id : '/categorias', { method: id ? 'PUT' : 'POST', body: corpo }).then(carregar).catch(err => toast(err.message, true));
    $('#ct-criar').addEventListener('click', async () => {
      const nome = $('#ct-nome').value.trim(); if (!nome) return toast('Informe o nome da categoria.', true);
      await salvar(null, { nome, icone: $('#ct-icone').value, ativa: true }); $('#ct-nome').value = '';
    });
    tb.addEventListener('click', e => {
      const b = e.target.closest('button'); if (!b) return;
      const c = lista.find(x => x.id === +(b.dataset.edit || b.dataset.toggle || b.dataset.del));
      if (b.dataset.toggle) return salvar(c.id, { nome: c.nome, icone: c.icone, ativa: !c.ativa });
      if (b.dataset.del) {
        if (!confirm(`Excluir a categoria "${c.nome}"? Só é possível se nenhuma ocorrência a usa.`)) return;
        return api('/categorias/' + c.id, { method: 'DELETE' }).then(() => { toast('Categoria excluída.'); return carregar(); }).catch(err => toast(err.message, true));
      }
      const m = modal(`<h3 class="font-headline-sm text-headline-sm text-primary">Editar categoria</h3>
        <input id="ed-nome" maxlength="60" value="${esc(c.nome)}" class="bg-surface-container text-on-surface rounded p-2">
        <select id="ed-icone" class="bg-surface-container text-on-surface rounded p-2">${opcoes(c.icone)}</select>
        <div class="flex justify-end gap-2"><button id="ed-x" class="px-4 py-2 rounded bg-surface-container-high">Cancelar</button><button id="ed-ok" class="px-4 py-2 rounded bg-primary text-on-primary font-bold">Salvar</button></div>`);
      $('#ed-x', m).onclick = () => m.remove();
      $('#ed-ok', m).onclick = () => { const corpo = { nome: $('#ed-nome', m).value.trim(), icone: $('#ed-icone', m).value, ativa: c.ativa }; m.remove(); salvar(c.id, corpo); };
    });
    await carregar();
  }

  /* ---------- portal publico ---------- */
  async function initPortal() {
    if (!me()) { $('#pb-reportar').href = 'login.html'; $('#pb-acompanhar').href = 'login.html'; }
    try {
      const e = await api('/publico/estatisticas', { semRedirect: true });
      $('#pb-total').textContent = e.total; $('#pb-andamento').textContent = e.EM_ANDAMENTO + e.ABERTA;
      $('#pb-atrasadas').textContent = e.ATRASADA; $('#pb-resolvido').textContent = e.percentualResolvido + '%';
      $('#pb-categorias').innerHTML = Object.entries(CAT).filter(([k, c]) => c.ativa || e.porCategoria[k]).map(([k, c]) => `<div class="rounded-xl bg-surface-container p-space-md shadow-lg flex items-center gap-space-sm"><span class="material-symbols-outlined text-primary text-3xl">${c.i}</span><div class="flex flex-col"><span class="font-label-md text-label-md text-on-surface">${c.t}</span><span class="font-label-sm text-label-sm text-on-surface-variant">${e.porCategoria[k] || 0} registros</span></div></div>`).join('');
    } catch (err) { /* sem estatisticas: os campos ficam com tracos */ }
  }

  /* ---------- inicializacao ---------- */
  const PRECISA_LOGIN = ['registro', 'sucesso', 'minhas', 'perfil', 'painel', 'detalhe', 'comunidade', 'pessoas', 'categorias'];
  (async function main() {
    try { ME = await api('/auth/me', { semRedirect: true }); } catch (e) { ME = null; }
    await carregarCategorias(); // antes de desenhar qualquer tela
    if (PRECISA_LOGIN.includes(page) && !ME) { location.replace('login.html'); return; }
    if ((page === 'login') && ME) { entrou(); return; }
    const revelar = () => document.getElementById('app-carregando')?.remove(); // a pagina fica invisivel ate o layout e os dados estarem prontos
    wireNav(); extras();
    if (page === 'portal') cabecalhoPortal();
    else if (page !== 'login' && page !== 'cadastro') { limparRuido(); cabecalho(); menu(); }
    const INIT = { categorias: initCategorias, comunidade: initComunidade, pessoas: initPessoas, portal: initPortal, registro: initRegistro, sucesso: initSucesso, minhas: initMinhas, painel: initPainel, detalhe: initDetalhe, perfil: initPerfil };
    (INIT[page] ? Promise.resolve(INIT[page]()).catch(err => toast(err.message, true)) : Promise.resolve()).finally(revelar);
  })();
})();

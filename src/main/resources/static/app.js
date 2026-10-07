/* Cidade Ativa - front-end ligado a API Spring Boot (mesma origem, sem CORS) */
(() => {
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const proto = id => '#URB-' + String(id).padStart(4, '0');
  let ME = null; // pessoa logada (vem de GET /auth/me)
  const me = () => ME;
  const page = document.body.dataset.page;

  const CAT = {
    BURACO: { t: 'Asfalto / Buraco', i: 'construction', f: 'ASFALTO', c: 'asfalto' },
    ILUMINACAO: { t: 'Iluminação Pública', i: 'lightbulb', f: 'LUZ', c: 'asfalto' },
    SEMAFORO: { t: 'Semáforo / Sinalização', i: 'traffic', f: 'SEMAFORO', c: 'semaforo' },
    DESCARTE_IRREGULAR: { t: 'Descarte Irregular', i: 'delete', f: 'LIXO', c: 'limpeza' },
    QUEDA_ARVORE: { t: 'Queda de Árvore', i: 'park', f: 'ARVORE', c: 'defesa' },
    ALAGAMENTO: { t: 'Alagamento / Bueiro', i: 'water_drop', f: 'AGUA', c: 'defesa' }
  };
  const CHIP = { 'Asfalto / Buraco': 'BURACO', 'Iluminação Pública': 'ILUMINACAO', 'Semáforo / Sinalização': 'SEMAFORO', 'Descarte Irregular': 'DESCARTE_IRREGULAR', 'Queda de Árvore': 'QUEDA_ARVORE', 'Alagamento / Bueiro': 'ALAGAMENTO' };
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
      throw new Error(((data && data.mensagem) || 'Erro ' + r.status) + det);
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

  /* ---------- login / cadastro ---------- */
  const entrou = () => { location.href = 'minhas-solicitacoes.html'; };
  window.appLogin = async () => {
    const email = $('#cred-id').value.trim(), senha = $('#password').value;
    try {
      const r = await api('/auth/login', { method: 'POST', body: { email, senha }, semRedirect: true });
      if (r.requer2fa) return mostrarEtapa2fa(r);
      entrou();
    } catch (err) { toast(err.message, true); }
  };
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
  async function botoesSociais(titulo) {
    const box = $('#social'); if (!box) return;
    let cfg = {};
    try { cfg = await api('/auth/config', { semRedirect: true }); } catch (e) { return; }
    const lista = [['google', 'Google'], ['github', 'GitHub']].filter(([k]) => cfg[k]);
    if (!lista.length) return;
    box.innerHTML = `<div class="flex items-center gap-space-sm text-outline font-label-sm uppercase tracking-widest mb-space-sm"><span class="h-px flex-1 bg-surface-container-high"></span>${titulo}<span class="h-px flex-1 bg-surface-container-high"></span></div>
      <div class="grid grid-cols-${lista.length} gap-space-sm">${lista.map(([k, n]) => `<a href="/oauth2/authorization/${k}" class="py-space-sm rounded-lg bg-surface-container-high text-on-surface text-center font-label-md font-bold uppercase tracking-wider hover:bg-surface-container-highest transition-all">${n}</a>`).join('')}</div>`;
  }
  function avisosLogin() {
    const erro = new URLSearchParams(location.search).get('erro');
    const msg = { oauth: 'Não foi possível entrar com o provedor escolhido. Tente novamente.', email: 'O provedor não informou um e-mail verificado (no GitHub, deixe o e-mail público no perfil).' }[erro];
    if (msg) toast(msg, true);
  }
  window.appCadastro = e => {
    e.preventDefault();
    const f = e.target, v = s => (f.querySelector(s)?.value || '').trim();
    const body = { nome: v('input[placeholder*="ome"]'), email: v('input[type=email]'), cpf: v('input[placeholder*="000.000"]'), telefone: v('input[type=tel]'), senha: f.querySelector('input[type=password]')?.value || '' };
    api('/pessoas', { method: 'POST', body, semRedirect: true })
      .then(() => api('/auth/login', { method: 'POST', body: { email: body.email, senha: body.senha }, semRedirect: true }))
      .then(() => { toast('Conta criada com sucesso!'); setTimeout(entrou, 800); })
      .catch(err => toast(err.message, true));
    return false;
  };
  function prefillCadastro() {
    const q = new URLSearchParams(location.search);
    if (!q.get('oauth')) return;
    const f = $('form');
    const nome = f.querySelector('input[placeholder*="ome"]'), email = f.querySelector('input[type=email]');
    if (nome) nome.value = q.get('nome') || '';
    if (email) { email.value = q.get('email') || ''; email.readOnly = true; }
    f.insertAdjacentHTML('afterbegin', '<p class="text-sm text-primary mb-3">E-mail verificado pelo provedor. Complete CPF, telefone e crie uma senha para finalizar.</p>');
  }

  /* ---------- registro de ocorrencia ---------- */
  function initRegistro() {
    const form = $('#incidentForm');
    let cat = 'Asfalto / Buraco';
    const pb = $$('.prio-btn');
    let prio = PRIO_BTN[(pb.find(b => b.classList.contains('bg-primary-container/20')) || pb[pb.length - 1]).dataset.prio];
    $$('.cat-chip').forEach(c => c.addEventListener('click', () => cat = c.dataset.cat));
    pb.forEach(b => b.addEventListener('click', () => prio = PRIO_BTN[b.dataset.prio]));
    form.addEventListener('submit', async e => {
      e.preventDefault(); e.stopImmediatePropagation();
      const btn = $('#btnSubmitDispatch'); btn.disabled = true;
      const body = {
        categoria: CHIP[cat], prioridade: prio,
        localizacao: $('#inputAddress').value.trim(),
        complemento: ($('input[placeholder^="Complemento"]', form)?.value || '').trim() || null,
        descricao: $('#incidentTextarea').value.trim()
      };
      try {
        const prob = await api('/problemas', { method: 'POST', body });
        try {
          const s = await api('/solicitacoes', { method: 'POST', body: { problemaId: prob.id, pessoaId: me().id } });
          location.href = 'sucesso.html?id=' + s.id;
        } catch (err) {
          await api('/problemas/' + prob.id, { method: 'DELETE' }).catch(() => {}); // nao deixa problema orfao (ex: RN2)
          throw err;
        }
      } catch (err) { toast(err.message, true); btn.disabled = false; }
    }, true);
  }

  /* ---------- sucesso ---------- */
  async function initSucesso() {
    const id = new URLSearchParams(location.search).get('id');
    if (!id) return;
    const s = await api('/solicitacoes/' + id);
    replaceText({ '#URB-9425': proto(s.id) });
    toast('Prazo de atendimento: ' + fmtDia(s.prazo));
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
    if (!list.length) { location.replace('minhas-solicitacoes-vazio.html'); return; }
    const box = $('.incident-card').parentElement;
    box.innerHTML = list.sort((a, b) => b.id - a.id).map(card).join('');
    const n = k => list.filter(s => ST[s.status].card === k).length;
    const rot = { all: ['Todas', list.length], andamento: ['Em Andamento', n('andamento')], critica: ['Atrasadas', n('critica')], concluida: ['Concluídas', n('concluida')] };
    $$('button[data-status]').forEach(b => { const r = rot[b.dataset.status]; if (r) b.textContent = `${r[0]} (${r[1]})`; });
  }

  /* ---------- painel administrativo ---------- */
  function linha(s) {
    const c = CAT[s.problemaCategoria], p = PRIO[s.problemaPrioridade], st = ST[s.status], sl = sla(s);
    return `<tr class="incident-row ${s.status === 'ATRASADA' ? 'bg-error-container/15 hover:bg-error-container/25' : 'hover:bg-surface-container-high/40'} transition-colors group" data-cat="${c.f}" data-prio="${p.f}" data-protocol="URB-${s.id}" data-status="${st.f}">
      <td class="py-2.5 px-3 font-label-md text-label-md font-bold text-primary whitespace-nowrap">${proto(s.id)}</td>
      <td class="py-2.5 px-2 whitespace-nowrap"><span class="px-2 py-0.5 rounded ${p.c} font-label-sm text-label-sm font-bold w-max block">${p.t}</span></td>
      <td class="py-2.5 px-3 whitespace-nowrap"><div class="flex items-center gap-1.5"><span class="material-symbols-outlined text-[16px] text-primary">${c.i}</span><span class="font-medium">${c.t}</span></div></td>
      <td class="py-2.5 px-3"><div class="flex flex-col"><span class="font-medium text-on-surface">${esc(s.problemaLocalizacao)}</span><span class="font-label-sm text-label-sm text-on-surface-variant">${esc(s.problemaComplemento || s.pessoaNome)}</span></div></td>
      <td class="py-2.5 px-3 whitespace-nowrap"><div class="flex flex-col"><span class="font-label-sm text-label-sm ${sl.atraso ? 'text-error' : 'text-on-surface'} font-bold">${st.t} · ${sl.txt}</span><span class="font-label-sm text-label-sm text-outline">Prazo: ${fmtDia(s.prazo)}</span></div></td>
      <td class="py-2.5 px-3 whitespace-nowrap"><input data-resp="${s.id}" data-st="${s.status}" value="${esc(s.responsavel || '')}" placeholder="Sem atribuição" class="bg-surface-container-lowest text-on-surface font-label-sm text-label-sm px-2 py-1 rounded w-40 focus:ring-1 focus:ring-primary focus:outline-none"></td>
      <td class="py-2.5 px-3 whitespace-nowrap text-right"><div class="flex items-center justify-end gap-1">
        <a href="detalhe.html?id=${s.id}" title="Ver detalhes" class="p-1 rounded hover:bg-surface-container text-on-surface-variant hover:text-primary"><span class="material-symbols-outlined text-[16px]">open_in_full</span></a>
        ${s.status === 'ABERTA' ? `<button data-start="${s.id}" title="Iniciar atendimento" class="p-1 rounded bg-primary/20 text-primary hover:bg-primary hover:text-on-primary"><span class="material-symbols-outlined text-[16px]">bolt</span></button>` : ''}
      </div></td></tr>`;
  }
  async function initPainel() {
    const tb = $('#incident-table tbody');
    const add = (id, v, t) => { const s = $('#' + id); if (s && ![...s.options].some(o => o.value === v)) s.add(new Option(t, v)); };
    add('filter-cat', 'LIXO', 'Descarte / Lixo'); add('filter-status', 'ENCERRADO', 'Encerrado');
    async function load() {
      try {
        const list = await api('/solicitacoes');
        tb.innerHTML = list.length ? list.sort((a, b) => b.id - a.id).map(linha).join('')
          : '<tr><td colspan="7" class="py-6 text-center text-on-surface-variant">Nenhuma ocorrência registrada ainda.</td></tr>';
        if (window.filterTable) window.filterTable();
      } catch (err) { toast(err.message, true); }
    }
    const patch = (id, body) => api(`/solicitacoes/${id}/status`, { method: 'PATCH', body }).then(load).catch(err => { toast(err.message, true); load(); });
    tb.addEventListener('change', e => { const i = e.target.closest('[data-resp]'); if (i) patch(i.dataset.resp, { status: i.dataset.st, responsavel: i.value.trim() }); });
    tb.addEventListener('click', e => { const b = e.target.closest('[data-start]'); if (b) patch(b.dataset.start, { status: 'EM_ANDAMENTO' }); });
    $('#refresh-icon')?.closest('button')?.addEventListener('click', load);
    load();
  }

  /* ---------- detalhe e gestao ---------- */
  async function initDetalhe() {
    const id = new URLSearchParams(location.search).get('id');
    if (!id) { location.replace('painel.html'); return; }
    let s;
    try { s = await api('/solicitacoes/' + id); } catch (err) { toast(err.message, true); return; }
    const c = CAT[s.problemaCategoria];
    replaceText({ '#URB-9402': proto(s.id) });
    const h = $('h1') || $('h2');
    if (h) {
      h.textContent = `${c.t} — ${s.problemaLocalizacao}`;
      h.insertAdjacentHTML('afterend', `<div class="font-body-sm text-body-sm text-on-surface-variant flex flex-col gap-1 my-2">
        <span><b>Status:</b> ${ST[s.status].t} · <b>Prioridade:</b> ${PRIO[s.problemaPrioridade].t} · <b>Prazo:</b> ${fmtDia(s.prazo)}</span>
        <span><b>Munícipe:</b> ${esc(s.pessoaNome)} · <b>Responsável:</b> ${esc(s.responsavel || 'não designado')}</span>
        <span>${esc(s.problemaDescricao)}</span>
        ${s.resolucao ? `<span><b>Resolução:</b> ${esc(s.resolucao)}</span>` : ''}
        ${s.justificativaReabertura ? `<span><b>Justificativa de reabertura:</b> ${esc(s.justificativaReabertura)}</span>` : ''}</div>`);
    }
    const btn = $$('button').find(b => /Atualizar Status do Chamado/.test(b.textContent));
    if (!btn) return;
    btn.addEventListener('click', e => { e.preventDefault(); e.stopImmediatePropagation(); abrirModal(s); }, true);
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
    $('#voltar-2fa')?.addEventListener('click', () => location.reload());
    $('#reenviar-2fa')?.addEventListener('click', async e => {
      try { const r = await api('/auth/2fa/reenviar', { method: 'POST', semRedirect: true }); avisoEnvio(r); toast('Novo código enviado.'); esperaReenvio(e.currentTarget); }
      catch (err) { toast(err.message, true); }
    });
    const c = $('#codigo-2fa');
    c?.addEventListener('input', () => { c.value = c.value.replace(/\D/g, ''); if (c.value.length === 6) window.appVerificar2fa(); });
  }
  function extras() {
    if (page === 'login' || page === 'cadastro') limparCampos();
    if (page === 'login') { botoesSociais('ou entre com'); avisosLogin(); initLogin2fa(); }
    if (page === 'cadastro') { botoesSociais('ou cadastre-se com'); prefillCadastro(); }
  }

  /* ---------- inicializacao ---------- */
  const PRECISA_LOGIN = ['registro', 'sucesso', 'minhas', 'vazio', 'perfil', 'painel', 'detalhe'];
  (async function main() {
    try { ME = await api('/auth/me', { semRedirect: true }); } catch (e) { ME = null; }
    if (PRECISA_LOGIN.includes(page) && !ME) { location.replace('login.html'); return; }
    if ((page === 'login') && ME) { entrou(); return; }
    wireNav(); extras();
    if (page !== 'login' && page !== 'cadastro') limparRuido();
    const INIT = { registro: initRegistro, sucesso: initSucesso, minhas: initMinhas, painel: initPainel, detalhe: initDetalhe, perfil: initPerfil };
    if (INIT[page]) Promise.resolve(INIT[page]()).catch(err => toast(err.message, true));
  })();
})();

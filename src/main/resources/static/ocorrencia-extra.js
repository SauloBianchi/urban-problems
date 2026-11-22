/* Painel "Informações complementares" da ocorrência (usado por detalhe.html).
   Os campos que aparecem vêm da API e variam com a categoria; nenhum é obrigatório. O dono edita os dele; a equipe, todos
   (secretaria responsável e justificativa de recusa são só da equipe). A equipe também vê o histórico de alterações. */
(function () {
  'use strict';
  var CA = window.CA;
  if (!CA) return;

  function valorDe(campo, d) {
    var v = d[campo.chave];
    if (campo.chave === 'secretariaId') return d.secretariaNome || '';
    if (v === null || v === undefined || v === '') return '';
    if (campo.tipo === 'OPCAO') { var o = campo.opcoes.filter(function (x) { return x.valor === v; })[0]; return o ? o.rotulo : v; }
    if (campo.tipo === 'DATA') return CA.dia(v);
    if (campo.tipo === 'SIM_NAO') return v ? 'Sim' : 'Não';
    return String(v);
  }

  async function formulario(d, admin) {
    var campos = d.campos.filter(function (c) { return admin || !c.somenteEquipe; }).map(function (c) {
      var valor = d[c.chave] === null || d[c.chave] === undefined ? '' : d[c.chave];
      var base = { id: c.chave, label: c.rotulo, valor: valor };
      if (c.tipo === 'TEXTO_LONGO') { base.tipo = 'textarea'; }
      else if (c.tipo === 'DATA') { base.tipo = 'date'; }
      else if (c.tipo === 'OPCAO') { base.tipo = 'select'; base.opcoes = [{ v: '', t: 'Não informar' }].concat(c.opcoes.map(function (o) { return { v: o.valor, t: o.rotulo }; })); }
      else if (c.tipo === 'SIM_NAO') { base.tipo = 'select'; base.valor = valor === '' ? '' : String(valor); base.opcoes = [{ v: '', t: 'Não informar' }, { v: 'true', t: 'Sim' }, { v: 'false', t: 'Não' }]; }
      else if (c.tipo === 'NUMERO') { base.ph = 'Só números'; base.valor = String(valor); }
      else if (c.tipo === 'SECRETARIA') { base.tipo = 'select'; base.valor = d.secretariaId != null ? String(d.secretariaId) : ''; base.opcoes = []; }
      if (c.tipo === 'TEXTO') base.dica = c.chave === 'enderecoCompleto' ? 'Rua, número, complemento e ponto de referência.' : undefined;
      return base;
    });
    // lista de secretarias ativas (so a equipe edita este campo)
    var sec = campos.filter(function (c) { return c.id === 'secretariaId'; })[0];
    if (sec) {
      var lista = []; try { lista = await CA.api('/secretarias'); } catch (e) { lista = []; }
      sec.opcoes = [{ v: '', t: 'Não informar' }].concat(lista.filter(function (s) { return s.ativa !== false || String(s.id) === sec.valor; }).map(function (s) { return { v: String(s.id), t: s.nome }; }));
    }
    var v = await CA.formModal({
      titulo: 'Informações complementares',
      texto: 'Tudo aqui é opcional. Quanto mais a prefeitura souber, melhor consegue priorizar e atender.',
      campos: campos,
      validar: function (x) {
        var hoje = new Date().toISOString().slice(0, 10);
        if (x.dataInicioProblema && x.dataInicioProblema > hoje) return 'A data de início não pode estar no futuro.';
        var n = ['pessoasAfetadas', 'imoveisAtingidos'];
        for (var i = 0; i < n.length; i++) { if (x[n[i]] !== undefined && x[n[i]] !== '' && !/^\d{1,7}$/.test(String(x[n[i]]).trim())) return 'Use só números inteiros (zero ou mais) nos campos de quantidade.'; }
        return '';
      }
    });
    if (!v) return null;
    var corpo = {};
    d.campos.filter(function (c) { return admin || !c.somenteEquipe; }).forEach(function (c) {
      var x = v[c.chave];
      if (x === undefined || x === '') { corpo[c.chave] = null; return; }
      if (c.tipo === 'NUMERO' || c.tipo === 'SECRETARIA') corpo[c.chave] = Number(x);
      else if (c.tipo === 'SIM_NAO') corpo[c.chave] = x === 'true';
      else corpo[c.chave] = x;
    });
    return corpo;
  }

  async function montar(el, opcoes) {
    var esc = CA.esc, id = opcoes.id, admin = !!opcoes.admin;
    async function desenhar() {
      var d;
      try { d = await CA.api('/solicitacoes/' + id + '/detalhes'); }
      catch (e) { el.innerHTML = '<h3>Informações complementares</h3><div class="alert danger">' + esc(CA.erroTexto(e)) + '</div>'; return; }
      var linhas = d.campos.map(function (c) {
        var val = valorDe(c, d);
        return '<dt>' + esc(c.rotulo) + (c.somenteEquipe ? ' <span class="muted">(equipe)</span>' : '') + '</dt><dd>' + (val ? esc(val) : '<span class="muted">Não informado</span>') + '</dd>';
      }).join('');
      var quem = (opcoes.dono || admin) && d.editavel;
      el.innerHTML = '<div class="panel-head"><h3>Informações complementares</h3>' + (quem ? '<button class="btn sm" id="ex-editar">Editar</button>' : '') + '</div>' +
        '<dl class="kv">' + linhas + (d.resolucao ? '<dt>Justificativa de encerramento</dt><dd class="pre-wrap">' + esc(d.resolucao) + '</dd>' : '') + '</dl>' +
        (d.atualizadoEm ? '<p class="hint">Atualizado em ' + CA.diaHora(d.atualizadoEm) + (d.atualizadoPor ? ' por ' + esc(d.atualizadoPor) : '') + '</p>' : '') +
        (!quem && !d.editavel && opcoes.dono ? '<p class="hint">A ocorrência está encerrada: só a prefeitura altera estas informações.</p>' : '') +
        (admin ? '<div class="mt-16"><div class="row between"><h4>Histórico de alterações</h4><button class="btn sm" id="ex-hist">Mostrar</button></div><div id="ex-hist-corpo"></div></div>' : '');
      var bt = el.querySelector('#ex-editar');
      if (bt) bt.addEventListener('click', async function () {
        try { var corpo = await formulario(d, admin); if (!corpo) return; await CA.api('/solicitacoes/' + id + '/detalhes', { method: 'PUT', body: corpo }); await desenhar(); CA.toast('Informações salvas.', 'ok'); }
        catch (e) { CA.toast(CA.erroTexto(e), 'erro'); }
      });
      var h = el.querySelector('#ex-hist');
      if (h) h.addEventListener('click', async function () {
        var alvo = el.querySelector('#ex-hist-corpo');
        try {
          var lista = await CA.api('/solicitacoes/' + id + '/alteracoes');
          alvo.innerHTML = lista.length ? '<ul class="lista-docs">' + lista.map(function (a) {
            return '<li><span class="muted">' + CA.diaHora(a.data) + '</span> <b>' + esc(a.campo) + '</b><span>' + esc(a.valorAnterior || 'vazio') + ' → ' + esc(a.valorNovo || 'vazio') + '</span><span class="muted">' + esc(a.autor || '') + '</span></li>';
          }).join('') + '</ul>' : '<p class="muted">Nenhuma alteração registrada.</p>';
          h.hidden = true;
        } catch (e) { alvo.innerHTML = '<div class="alert danger">' + esc(CA.erroTexto(e)) + '</div>'; }
      });
    }
    await desenhar();
  }

  // ---- Avaliacao do atendimento (ocorrencia encerrada): o dono avalia uma vez; a equipe so le ----
  async function avaliacao(el, opcoes) {
    var esc = CA.esc, id = opcoes.id;
    var NOTAS = [['5', '5 – Ótimo'], ['4', '4 – Bom'], ['3', '3 – Regular'], ['2', '2 – Ruim'], ['1', '1 – Péssimo']];
    var estrelas = function (n) { return '★'.repeat(n) + '☆'.repeat(5 - n); };
    async function desenhar() {
      var a = null;
      try { a = await CA.api('/solicitacoes/' + id + '/avaliacao'); } catch (e) { a = null; }
      var corpo;
      if (a && a.nota) {
        corpo = '<p><b class="aval-estrelas" aria-label="Nota ' + a.nota + ' de 5">' + estrelas(a.nota) + '</b> <span class="muted">' + a.nota + ' de 5 · ' + CA.dia(a.data) + '</span></p>' +
          (a.comentario ? '<p class="pre-wrap">' + esc(a.comentario) + '</p>' : '');
      } else if (opcoes.dono) {
        corpo = '<p class="muted">Sua ocorrência foi encerrada. Conte como foi o atendimento: isso ajuda a prefeitura a melhorar.</p><button class="btn primary" id="av-abrir">Avaliar o atendimento</button>';
      } else {
        corpo = '<p class="muted">O morador ainda não avaliou este atendimento.</p>';
      }
      el.innerHTML = '<h3>Avaliação do atendimento</h3>' + corpo;
      var b = el.querySelector('#av-abrir');
      if (b) b.addEventListener('click', async function () {
        var v = await CA.formModal({ titulo: 'Avaliar o atendimento', texto: 'A avaliação só pode ser feita uma vez.', campos: [
          { id: 'nota', label: 'Nota', tipo: 'select', valor: '5', opcoes: NOTAS.map(function (n) { return { v: n[0], t: n[1] }; }) },
          { id: 'comentario', label: 'Comentário (opcional)', tipo: 'textarea', valor: '' }],
          validar: function (x) { return x.comentario.length > 500 ? 'O comentário deve ter no máximo 500 caracteres.' : ''; } });
        if (!v) return;
        try { await CA.api('/solicitacoes/' + id + '/avaliacao', { method: 'POST', body: { nota: Number(v.nota), comentario: v.comentario || null } }); await desenhar(); CA.toast('Obrigado pela avaliação.', 'ok'); }
        catch (e) { CA.toast(CA.erroTexto(e), 'erro'); }
      });
    }
    await desenhar();
  }

  window.OcorrenciaExtra = { montar: montar, avaliacao: avaliacao };
})();

/* Formulario de cadastro/edicao de obra, usado por obras.html e obra.html. Depende do core.js (window.CA). */
(function () {
  const CA = window.CA;
  const num = t => (t === '' || t == null) ? null : Number(String(t).replace(',', '.'));

  // Abre o formulario e devolve o corpo pronto para a API (ou null se cancelar). "o" = obra existente (edicao) ou null (nova).
  async function formObra(o) {
    const [bairros, secretarias, equipes] = await Promise.all([
      CA.api('/bairros'), CA.api('/secretarias'), CA.api('/equipes').catch(function () { return []; })]);
    const op = (lista, vazio) => [{ v: '', t: vazio }].concat(lista.filter(x => x.ativo !== false && x.ativa !== false).map(x => ({ v: String(x.id), t: x.nome })));
    const nova = !o;
    const campos = [
      { id: 'titulo', label: 'Título da obra', valor: o ? o.titulo : '', req: true, ph: 'Ex.: Recapeamento da Av. Central' },
      { id: 'descricao', label: 'Descrição', tipo: 'textarea', valor: o ? o.descricao : '' }
    ];
    if (nova) {
      campos.push({ id: 'statusInicial', label: 'Situação inicial', tipo: 'select', valor: 'PLANEJADA',
        opcoes: [{ v: 'PLANEJADA', t: 'Planejada' }, { v: 'EM_ANDAMENTO', t: 'Em andamento' }] });
    }
    campos.push(
      { id: 'bairroId', label: 'Bairro', tipo: 'select', valor: o && o.bairroId != null ? String(o.bairroId) : '', opcoes: op(bairros, 'Não informar') },
      { id: 'endereco', label: 'Endereço ou trecho', valor: o ? o.endereco : '' },
      { id: 'latitude', label: 'Latitude', valor: o && o.latitude != null ? o.latitude : '', ph: 'Ex.: -23.55' },
      { id: 'longitude', label: 'Longitude', valor: o && o.longitude != null ? o.longitude : '', ph: 'Ex.: -46.63' },
      { id: 'secretariaId', label: 'Secretaria responsável', tipo: 'select', valor: o && o.secretariaId != null ? String(o.secretariaId) : '', opcoes: op(secretarias, 'Não informar') },
      { id: 'equipeId', label: 'Equipe', tipo: 'select', valor: o && o.equipeId != null ? String(o.equipeId) : '', opcoes: op(equipes, 'Não informar') },
      { id: 'dataInicio', label: 'Data de início', tipo: 'date', valor: o && o.dataInicio ? o.dataInicio : '' },
      { id: 'previsaoConclusao', label: 'Previsão de conclusão', tipo: 'date', valor: o && o.previsaoConclusao ? o.previsaoConclusao : '' },
      { id: 'publica', label: 'Visível aos moradores', tipo: 'select', valor: o && !o.publica ? 'nao' : 'sim', opcoes: [{ v: 'sim', t: 'Sim, é pública' }, { v: 'nao', t: 'Não, só a equipe vê' }] }
    );
    const v = await CA.formModal({ titulo: nova ? 'Nova obra' : 'Editar obra', campos: campos,
      validar: function (v) {
        if (v.titulo.length < 3 || v.titulo.length > 150) return 'O título deve ter entre 3 e 150 caracteres.';
        const la = num(v.latitude), lo = num(v.longitude);
        if ((la === null) !== (lo === null)) return 'Informe latitude e longitude juntas, ou nenhuma das duas.';
        if (la !== null && (isNaN(la) || la < -90 || la > 90)) return 'Latitude inválida (entre -90 e 90).';
        if (lo !== null && (isNaN(lo) || lo < -180 || lo > 180)) return 'Longitude inválida (entre -180 e 180).';
        if (v.dataInicio && v.previsaoConclusao && v.previsaoConclusao < v.dataInicio) return 'A previsão de conclusão não pode ser anterior ao início.';
        return '';
      } });
    if (!v) return null;
    const corpo = {
      titulo: v.titulo, descricao: v.descricao, bairroId: v.bairroId ? Number(v.bairroId) : null, endereco: v.endereco,
      latitude: num(v.latitude), longitude: num(v.longitude), secretariaId: v.secretariaId ? Number(v.secretariaId) : null,
      equipeId: v.equipeId ? Number(v.equipeId) : null, dataInicio: v.dataInicio || null, previsaoConclusao: v.previsaoConclusao || null,
      publica: v.publica !== 'nao'
    };
    if (nova) corpo.statusInicial = v.statusInicial;
    return corpo;
  }

  window.ObrasUI = { formObra: formObra };
})();

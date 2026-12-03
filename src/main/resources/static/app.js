/* SGMD - integração do frontend com a API Spring Boot */
(() => {
  "use strict";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const estado = {
    usuario: null,
    categorias: [],
    materiais: [],
    solicitacoes: [],
    selecionada: null,
  };

  class ApiError extends Error {
    constructor(message, status, campos, dados) {
      super(message);
      this.status = status;
      this.campos = campos || {};
      this.dados = dados;
    }
  }

  const paginaAtual = () => {
    const arquivo = window.location.pathname.split("/").pop();
    return arquivo || "index.html";
  };

  const perfil = () => estado.usuario?.perfil || "";
  const podeGerenciarMateriais = () => ["ADMIN", "GESTOR", "ALMOXARIFE"].includes(perfil());
  const podeMovimentarEstoque = () => ["ADMIN", "ALMOXARIFE"].includes(perfil());
  const podeAprovar = () => ["ADMIN", "GESTOR"].includes(perfil());
  const podeDistribuir = () => ["ADMIN", "ALMOXARIFE"].includes(perfil());
  const podeVerRelatorios = () => ["ADMIN", "GESTOR", "ALMOXARIFE"].includes(perfil());
  const podeVerAuditoria = () => ["ADMIN", "GESTOR"].includes(perfil());

  const ROTULOS_PERFIL = {
    ADMIN: "Administrador",
    GESTOR: "Gestor",
    ALMOXARIFE: "Almoxarife",
    REQUISITANTE: "Requisitante",
  };

  const ROTULOS_STATUS = {
    PENDENTE: { classe: "pending", texto: "Aguardando análise" },
    APROVADA: { classe: "aprovada", texto: "Aprovada" },
    REJEITADA: { classe: "rejeitada", texto: "Rejeitada" },
    ENTREGUE: { classe: "entregue", texto: "Entregue" },
  };

  async function api(caminho, opcoes = {}) {
    const config = {
      credentials: "same-origin",
      ...opcoes,
      headers: { ...(opcoes.headers || {}) },
    };
    if (config.body && typeof config.body !== "string") {
      config.headers["Content-Type"] = "application/json";
      config.body = JSON.stringify(config.body);
      config.method = config.method || "POST";
    }

    const resposta = await fetch(caminho, config);
    const texto = await resposta.text();
    let dados = null;
    if (texto) {
      try {
        dados = JSON.parse(texto);
      } catch {
        dados = null;
      }
    }

    if (!resposta.ok) {
      const mensagem = dados?.mensagem || "Não foi possível concluir a operação.";
      if (resposta.status === 401 && !opcoes.ignorarRedirecionamento
          && paginaAtual() !== "index.html") {
        window.location.replace("index.html");
      }
      throw new ApiError(mensagem, resposta.status, dados?.campos, dados);
    }
    return dados;
  }

  function esc(valor) {
    if (valor === null || valor === undefined) return "";
    return String(valor)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#039;");
  }

  function formatarData(valor) {
    if (!valor) return "—";
    const data = new Date(valor);
    if (Number.isNaN(data.getTime())) return "—";
    return data.toLocaleDateString("pt-BR");
  }

  function formatarDataHora(valor) {
    if (!valor) return "—";
    const data = new Date(valor);
    if (Number.isNaN(data.getTime())) return "—";
    return data.toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });
  }

  function iniciais(nome) {
    if (!nome) return "?";
    const partes = nome.trim().split(/\s+/);
    const primeira = partes[0]?.[0] || "";
    const ultima = partes.length > 1 ? partes[partes.length - 1][0] : "";
    return (primeira + ultima).toUpperCase();
  }

  function pillStatus(status) {
    const config = ROTULOS_STATUS[status] || { classe: "", texto: status || "—" };
    return `<span class="pill ${config.classe}">${esc(config.texto)}</span>`;
  }

  function pillSituacao(situacao) {
    if (situacao === "FALTA") return '<span class="pill rejeitada">Em falta</span>';
    if (situacao === "ABAIXO") return '<span class="pill pending">Abaixo do mínimo</span>';
    return '<span class="pill entregue">Em estoque</span>';
  }

  function opcao(valor, rotulo, selecionado = false) {
    return `<option value="${esc(valor)}" ${selecionado ? "selected" : ""}>${esc(rotulo)}</option>`;
  }

  function toast(mensagem, tipo = "sucesso") {
    let container = $(".toast-container");
    if (!container) {
      container = document.createElement("div");
      container.className = "toast-container";
      document.body.appendChild(container);
    }
    const item = document.createElement("div");
    item.className = `toast ${tipo === "erro" ? "error" : ""}`;
    item.textContent = mensagem;
    container.appendChild(item);
    setTimeout(() => item.remove(), 4200);
  }

  function vazio(mensagem) {
    return `<div class="empty">${esc(mensagem)}</div>`;
  }

  function mensagemErro(erro) {
    if (erro instanceof ApiError) {
      const campos = Object.values(erro.campos || {});
      if (campos.length) return `${erro.message} ${campos.join(" ")}`;
      return erro.message;
    }
    return erro?.message || "Falha de comunicação com o servidor.";
  }

  async function carregarBase() {
    const [categorias, materiais] = await Promise.all([
      api("/api/categorias"),
      api("/api/materiais"),
    ]);
    estado.categorias = categorias || [];
    estado.materiais = materiais || [];
  }

  function preencherCategorias(select, comTodas = true) {
    if (!select) return;
    const valorAtual = select.value;
    select.innerHTML = (comTodas ? opcao("", "Todas as categorias") : opcao("", "Selecione a categoria"))
      + estado.categorias.map((categoria) => opcao(categoria.id, categoria.nome)).join("");
    if (valorAtual) select.value = valorAtual;
  }

  function preencherMateriais(select, incluirVazios = true) {
    if (!select) return;
    const valorAtual = select.value;
    select.innerHTML = (incluirVazios ? opcao("", "Selecione o material") : "")
      + estado.materiais.map((material) =>
        `<option value="${material.id}">${esc(material.codigo)} · ${esc(material.nome)} (saldo ${material.quantidadeAtual})</option>`
      ).join("");
    if (valorAtual) select.value = valorAtual;
  }

  function configurarShell() {
    const usuario = estado.usuario;
    if (!usuario) return;

    const TITULOS = {
      "inicio.html": "Dashboard",
      "catalogo.html": "Catálogo",
      "estoque.html": "Estoque",
      "solicitacao.html": "Nova solicitação",
      "solicitacao-enviada.html": "Solicitação enviada",
      "acompanhar.html": "Acompanhar solicitações",
      "relatorios.html": "Relatórios",
      "usuario.html": "Usuário",
      "editar.html": "Editar dados",
      "auditoria.html": "Auditoria",
      "usuarios.html": "Usuários",
      "sobre.html": "Sobre nós",
    };
    if (TITULOS[paginaAtual()]) tituloTopbar(TITULOS[paginaAtual()]);

    $$(".avatar").forEach((avatar) => {
      avatar.textContent = iniciais(usuario.nome);
      avatar.title = `${usuario.nome} · ${ROTULOS_PERFIL[usuario.perfil] || usuario.perfil}`;
      if (avatar.tagName === "A") {
        avatar.href = "usuario.html";
        avatar.setAttribute("aria-label", `Perfil de ${usuario.nome}`);
      }
    });

    const nav = $(".sidebar nav");
    if (nav) {
      if (!nav.querySelector('a[href="acompanhar.html"]')) {
        const linkSolicitacao = nav.querySelector('a[href="solicitacao.html"]');
        const html = '<a href="acompanhar.html"><i class="ri-file-search-line" aria-hidden="true"></i> Acompanhar</a>';
        if (linkSolicitacao) {
          linkSolicitacao.insertAdjacentHTML("afterend", html);
        } else {
          nav.insertAdjacentHTML("beforeend", html);
        }
      }
      if (podeVerAuditoria() && !nav.querySelector('a[href="auditoria.html"]')) {
        nav.insertAdjacentHTML("beforeend",
          '<a href="auditoria.html"><i class="ri-shield-check-line" aria-hidden="true"></i> Auditoria</a>');
      }
      if (perfil() === "ADMIN" && !nav.querySelector('a[href="usuarios.html"]')) {
        nav.insertAdjacentHTML("beforeend",
          '<a href="usuarios.html"><i class="ri-group-line" aria-hidden="true"></i> Usuários</a>');
      }

      const linksOcultos = [];
      if (perfil() === "REQUISITANTE") {
        linksOcultos.push("estoque.html", "relatorios.html");
      }
      if (perfil() === "ALMOXARIFE") {
        linksOcultos.push("solicitacao.html");
      }
      linksOcultos.forEach((href) => nav.querySelector(`a[href="${href}"]`)?.remove());

      const arquivo = paginaAtual();
      $$("a", nav).forEach((link) => {
        link.classList.remove("active");
        link.removeAttribute("aria-current");
        const destino = link.getAttribute("href");
        if (destino === arquivo || (arquivo === "editar.html" && destino === "usuario.html")) {
          link.classList.add("active");
          link.setAttribute("aria-current", "page");
        }
      });
    }

    $$(".signout").forEach((link) => {
      link.addEventListener("click", async (evento) => {
        evento.preventDefault();
        try {
          await api("/api/auth/logout", { method: "POST" });
        } catch {
          /* a sessão pode já ter expirado */
        }
        window.location.replace("index.html");
      });
    });
  }

  function tituloTopbar(texto) {
    const span = $(".topbar > span");
    if (span) span.textContent = texto;
  }

  /* ---------------- Dashboard ---------------- */

  function renderizarCalendario() {
    const alvo = $("#calendario");
    if (!alvo) return;
    const hoje = new Date();
    const ano = hoje.getFullYear();
    const mes = hoje.getMonth();
    const nomes = ["Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"];
    const primeiroDia = new Date(ano, mes, 1);
    const deslocamento = (primeiroDia.getDay() + 6) % 7;
    const totalDias = new Date(ano, mes + 1, 0).getDate();
    const titulo = $("#calendario-mes");
    if (titulo) {
      const nomeMes = hoje.toLocaleDateString("pt-BR", { month: "long", year: "numeric" });
      titulo.textContent = nomeMes.charAt(0).toUpperCase() + nomeMes.slice(1);
    }
    let html = nomes.map((nome) => `<span class="day-label">${nome}</span>`).join("");
    html += "<span></span>".repeat(deslocamento);
    for (let dia = 1; dia <= totalDias; dia++) {
      html += `<span class="${dia === hoje.getDate() ? "today" : ""}">${dia}</span>`;
    }
    alvo.innerHTML = html;
  }

  async function paginaInicio() {
    renderizarCalendario();
    if (perfil() === "REQUISITANTE") {
      $('a.tile[href="estoque.html"]')?.remove();
      $('a.tile[href="relatorios.html"]')?.remove();
    }
    const dados = await api("/api/relatorios/dashboard");
    const ind = dados.indicadores;

    const resumo = {
      "#tile-catalogo": `${ind.totalMateriais} materiais cadastrados`,
      "#tile-estoque": `${ind.itensEmFalta} em falta · ${ind.itensAbaixoMinimo} abaixo do mínimo`,
      "#tile-solicitacao": `${ind.requisicoesPendentes} aguardando análise`,
      "#tile-relatorios": `${ind.requisicoesEntregues} entregas registradas`,
    };
    Object.entries(resumo).forEach(([seletor, texto]) => {
      const elemento = $(seletor);
      if (elemento) elemento.textContent = texto;
    });

    const alertas = $("#alertas");
    if (alertas) {
      alertas.innerHTML = dados.alertas.length
        ? dados.alertas.map((material) => `
          <div class="row-between list-row">
            <div>
              <strong>${esc(material.nome)}</strong>
              <p class="muted">Saldo ${material.quantidadeAtual} ${esc(material.unidadeMedida)} · mínimo ${material.estoqueMinimo}</p>
            </div>
            <span class="pill ${material.quantidadeAtual === 0 ? "rejeitada" : "pending"}">
              ${material.quantidadeAtual === 0 ? "Repor" : `Repor ${Math.max(0, material.estoqueMinimo - material.quantidadeAtual)}`}
            </span>
          </div>`).join("")
        : vazio("Nenhum material abaixo do estoque mínimo.");
    }

    const recentes = $("#proximas");
    if (recentes) {
      recentes.innerHTML = dados.recentes.length
        ? dados.recentes.map((req) => `
          <div class="row-between list-row">
            <div>
              <strong>${esc(req.protocolo)}</strong>
              <p class="muted">${esc(req.turmaDestino)} · ${formatarData(req.criadoEm)}</p>
            </div>
            ${pillStatus(req.status)}
          </div>`).join("")
        : vazio("Nenhuma solicitação registrada.");
    }

    const movimentacoes = $("#movimentacoes-recentes");
    if (movimentacoes) {
      movimentacoes.innerHTML = dados.movimentacoesRecentes.length
        ? dados.movimentacoesRecentes.map((mov) => `
          <div class="row-between list-row">
            <div>
              <strong>${esc(mov.materialNome)}</strong>
              <p class="muted">${esc(mov.tipo)} de ${mov.quantidade} ${esc(mov.unidadeMedida)} · ${formatarDataHora(mov.dataHora)}</p>
            </div>
            <span class="muted">${esc(mov.usuario)}</span>
          </div>`).join("")
        : vazio("Nenhuma movimentação recente.");
    }
  }

  /* ---------------- Catálogo ---------------- */

  function abrirFormularioMaterial(material = null) {
    const painel = $("#material-form-panel");
    const form = $("#material-form");
    if (!painel || !form) return;
    painel.classList.remove("hidden");
    form.reset();
    $("#material-form-titulo").textContent = material ? "Editar material" : "Novo material";
    $("#material-id").value = material?.id || "";
    if (material) {
      form.codigo.value = material.codigo;
      form.nome.value = material.nome;
      form.categoriaId.value = material.categoriaId;
      form.unidadeMedida.value = material.unidadeMedida;
      form.estoqueMinimo.value = material.estoqueMinimo;
      form.localArmazenamento.value = material.localArmazenamento || "";
      form.descricao.value = material.descricao || "";
    }
    painel.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  async function carregarMateriais() {
    const q = $("#filtro-q")?.value || "";
    const categoriaId = $("#filtro-categoria")?.value || "";
    const situacao = $("#filtro-situacao")?.value || "";
    const parametros = new URLSearchParams();
    if (q) parametros.set("q", q);
    if (categoriaId) parametros.set("categoriaId", categoriaId);
    if (situacao) parametros.set("situacao", situacao);

    const materiais = await api(`/api/materiais?${parametros.toString()}`);
    estado.materiais = materiais;
    const corpo = $("#materiais-corpo");
    if (!corpo) return;
    corpo.innerHTML = materiais.length
      ? materiais.map((material) => `
        <tr>
          <td>${esc(material.codigo)}</td>
          <td>
            <strong>${esc(material.nome)}</strong>
            <div class="muted small-text">${esc(material.unidadeMedida)} · mín. ${material.estoqueMinimo}</div>
          </td>
          <td>${esc(material.categoria)}</td>
          <td>${material.quantidadeAtual}</td>
          <td>${pillSituacao(material.situacao)}</td>
          <td class="table-actions">
            ${podeGerenciarMateriais() ? `
              <button class="btn secondary small" type="button" data-editar="${material.id}">Editar</button>
              <button class="btn remove small" type="button" data-desativar="${material.id}">Desativar</button>` : ""}
          </td>
        </tr>`).join("")
      : `<tr><td colspan="6">${vazio("Nenhum material encontrado.")}</td></tr>`;
  }

  async function paginaCatalogo() {
    await carregarBase();
    preencherCategorias($("#filtro-categoria"));
    preencherCategorias($("#material-form select[name='categoriaId']"), false);

    const novo = $("#novo-material");
    if (podeGerenciarMateriais() && novo) {
      novo.classList.remove("hidden");
      novo.addEventListener("click", () => abrirFormularioMaterial());
    }

    await carregarMateriais();

    $("#filtro-q")?.addEventListener("input", debounce(carregarMateriais, 300));
    $("#filtro-categoria")?.addEventListener("change", carregarMateriais);
    $("#filtro-situacao")?.addEventListener("change", carregarMateriais);

    $("#cancelar-material")?.addEventListener("click", () => {
      $("#material-form-panel")?.classList.add("hidden");
    });

    $("#material-form")?.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      const form = evento.currentTarget;
      const id = $("#material-id").value;
      const payload = {
        codigo: form.codigo.value.trim(),
        nome: form.nome.value.trim(),
        descricao: form.descricao.value.trim() || null,
        categoriaId: Number(form.categoriaId.value),
        unidadeMedida: form.unidadeMedida.value.trim(),
        estoqueMinimo: Number(form.estoqueMinimo.value),
        localArmazenamento: form.localArmazenamento.value.trim() || null,
      };
      try {
        if (id) {
          await api(`/api/materiais/${id}`, { method: "PUT", body: payload });
          toast("Material atualizado com sucesso.");
        } else {
          await api("/api/materiais", { body: payload });
          toast("Material cadastrado com sucesso.");
        }
        form.reset();
        $("#material-id").value = "";
        $("#material-form-panel")?.classList.add("hidden");
        await carregarMateriais();
      } catch (erro) {
        toast(mensagemErro(erro), "erro");
      }
    });

    $("#materiais-corpo")?.addEventListener("click", async (evento) => {
      const botaoEditar = evento.target.closest("[data-editar]");
      const botaoDesativar = evento.target.closest("[data-desativar]");
      if (botaoEditar) {
        const material = estado.materiais.find((item) => String(item.id) === botaoEditar.dataset.editar);
        if (material) abrirFormularioMaterial(material);
      }
      if (botaoDesativar) {
        if (!window.confirm("Deseja desativar este material? Ele deixará de aparecer no catálogo.")) return;
        try {
          await api(`/api/materiais/${botaoDesativar.dataset.desativar}`, { method: "DELETE" });
          toast("Material desativado.");
          await carregarMateriais();
        } catch (erro) {
          toast(mensagemErro(erro), "erro");
        }
      }
    });
  }

  /* ---------------- Estoque ---------------- */

  async function carregarEstoque() {
    const parametros = new URLSearchParams();
    const q = $("#filtro-q")?.value;
    const categoriaId = $("#filtro-categoria")?.value;
    const situacao = $("#filtro-situacao")?.value;
    if (q) parametros.set("q", q);
    if (categoriaId) parametros.set("categoriaId", categoriaId);
    if (situacao) parametros.set("situacao", situacao);

    const resumo = await api(`/api/estoque?${parametros.toString()}`);
    $("#stat-saldo").textContent = resumo.totalUnidades;
    $("#stat-falta").textContent = resumo.itensEmFalta;
    $("#stat-repor").textContent = resumo.unidadesARepor;

    const corpo = $("#estoque-corpo");
    if (corpo) {
      corpo.innerHTML = resumo.materiais.length
        ? resumo.materiais.map((material) => `
          <tr>
            <td>${esc(material.codigo)}</td>
            <td><strong>${esc(material.nome)}</strong><div class="muted small-text">${esc(material.localArmazenamento || "Sem local definido")}</div></td>
            <td>${esc(material.categoria)}</td>
            <td>${material.quantidadeAtual} ${esc(material.unidadeMedida)}</td>
            <td>${material.estoqueMinimo}</td>
            <td>${pillSituacao(material.situacao)}</td>
          </tr>`).join("")
        : `<tr><td colspan="6">${vazio("Nenhum material encontrado.")}</td></tr>`;
    }

    const alertas = $("#alertas-estoque");
    if (alertas) {
      const criticos = resumo.materiais.filter((material) => material.quantidadeAtual <= material.estoqueMinimo);
      alertas.innerHTML = criticos.length
        ? criticos.map((material) => `
          <div class="row-between list-row">
            <div>
              <strong>${esc(material.nome)}</strong>
              <p class="muted">Saldo ${material.quantidadeAtual} · mínimo ${material.estoqueMinimo}</p>
            </div>
            <span class="pill ${material.quantidadeAtual === 0 ? "rejeitada" : "pending"}">
              ${material.quantidadeAtual === 0 ? "Em falta" : "Repor"}
            </span>
          </div>`).join("")
        : vazio("Nenhum alerta de reposição.");
    }
  }

  async function carregarMovimentacoes() {
    const corpo = $("#movimentacoes-corpo");
    if (!corpo) return;
    try {
      const movimentacoes = await api("/api/estoque/movimentacoes");
      corpo.innerHTML = movimentacoes.length
        ? movimentacoes.map((mov) => `
          <tr>
            <td>${formatarDataHora(mov.dataHora)}</td>
            <td>${esc(mov.tipo)}</td>
            <td>${esc(mov.materialNome)}</td>
            <td>${mov.quantidade}</td>
            <td>${mov.saldoAnterior} → ${mov.saldoPosterior}</td>
            <td>${esc(mov.origem || "—")}</td>
            <td>${esc(mov.usuario)}</td>
          </tr>`).join("")
        : `<tr><td colspan="7">${vazio("Nenhuma movimentação registrada.")}</td></tr>`;
    } catch {
      corpo.innerHTML = `<tr><td colspan="7">${vazio("Sem permissão para consultar movimentações.")}</td></tr>`;
    }
  }

  async function paginaEstoque() {
    await carregarBase();
    preencherCategorias($("#filtro-categoria"));
    preencherMateriais($("#entrada-form select[name='materialId']"));
    preencherMateriais($("#saida-form select[name='materialId']"));

    if (!podeMovimentarEstoque()) {
      $("#painel-entrada")?.classList.add("hidden");
      $("#painel-saida")?.classList.add("hidden");
    }

    await Promise.all([carregarEstoque(), carregarMovimentacoes()]);

    $("#filtro-q")?.addEventListener("input", debounce(carregarEstoque, 300));
    $("#filtro-categoria")?.addEventListener("change", carregarEstoque);
    $("#filtro-situacao")?.addEventListener("change", carregarEstoque);

    $("#entrada-form")?.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      const form = evento.currentTarget;
      try {
        await api("/api/estoque/entradas", {
          body: {
            materialId: Number(form.materialId.value),
            quantidade: Number(form.quantidade.value),
            lote: form.lote.value.trim() || null,
            origem: form.origem.value.trim(),
            documentoFiscal: form.documentoFiscal.value.trim() || null,
            observacao: form.observacao.value.trim() || null,
          },
        });
        toast("Entrada registrada com sucesso.");
        form.reset();
        await Promise.all([carregarBase().then(() => {
          preencherMateriais($("#entrada-form select[name='materialId']"));
          preencherMateriais($("#saida-form select[name='materialId']"));
        }), carregarEstoque(), carregarMovimentacoes()]);
      } catch (erro) {
        toast(mensagemErro(erro), "erro");
      }
    });

    $("#saida-form")?.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      const form = evento.currentTarget;
      const tipo = form.tipo.value;
      const caminho = tipo === "PERDA" ? "/api/estoque/perdas" : "/api/estoque/saidas";
      try {
        await api(caminho, {
          body: {
            materialId: Number(form.materialId.value),
            quantidade: Number(form.quantidade.value),
            motivo: form.motivo.value.trim(),
            observacao: form.observacao.value.trim() || null,
          },
        });
        toast(tipo === "PERDA" ? "Perda registrada." : "Saída registrada.");
        form.reset();
        await Promise.all([carregarBase().then(() => {
          preencherMateriais($("#entrada-form select[name='materialId']"));
          preencherMateriais($("#saida-form select[name='materialId']"));
        }), carregarEstoque(), carregarMovimentacoes()]);
      } catch (erro) {
        toast(mensagemErro(erro), "erro");
      }
    });
  }

  /* ---------------- Solicitação ---------------- */

  function renderizarItensSolicitacao() {
    const lista = $("#itens-solicitacao");
    if (!lista) return;
    lista.innerHTML = estado.itensSolicitacao?.length
      ? estado.itensSolicitacao.map((item, indice) => `
        <div class="row-between list-row">
          <div>
            <strong>${esc(item.nome)}</strong>
            <div class="muted small-text">${esc(item.codigo)} · saldo ${item.saldo} ${esc(item.unidade)}</div>
          </div>
          <div class="actions">
            <label class="quantity">
              <span class="sr-only">Quantidade de ${esc(item.nome)}</span>
              <input type="number" min="1" max="${item.saldo}" value="${item.quantidade}" data-quantidade="${indice}">
            </label>
            <button class="btn remove small" type="button" data-remover="${indice}">Remover</button>
          </div>
        </div>`).join("")
      : vazio("Nenhum item adicionado ao pedido.");

    const totalItens = estado.itensSolicitacao?.length || 0;
    const totalUnidades = (estado.itensSolicitacao || []).reduce((total, item) => total + item.quantidade, 0);
    const resumo = $("#resumo-itens");
    if (resumo) resumo.textContent = `${totalItens} ${totalItens === 1 ? "material" : "materiais"} · ${totalUnidades} ${totalUnidades === 1 ? "unidade" : "unidades"}`;
  }

  function paginaSolicitacao() {
    estado.itensSolicitacao = [];

    return carregarBase().then(() => {
      preencherMateriais($("#material-select"));

      $("#adicionar-item")?.addEventListener("click", () => {
        const materialId = Number($("#material-select").value);
        const quantidade = Number($("#quantidade").value);
        if (!materialId || !quantidade || quantidade < 1) {
          toast("Selecione um material e informe a quantidade.", "erro");
          return;
        }
        const material = estado.materiais.find((item) => item.id === materialId);
        if (!material) return;
        if (quantidade > material.quantidadeAtual) {
          toast(`Saldo insuficiente. Disponível: ${material.quantidadeAtual}.`, "erro");
          return;
        }
        const existente = estado.itensSolicitacao.find((item) => item.materialId === materialId);
        if (existente) {
          toast("Este material já está no pedido. Ajuste a quantidade na lista.", "erro");
          return;
        }
        estado.itensSolicitacao.push({
          materialId,
          codigo: material.codigo,
          nome: material.nome,
          unidade: material.unidadeMedida,
          saldo: material.quantidadeAtual,
          quantidade,
        });
        renderizarItensSolicitacao();
        $("#quantidade").value = 1;
      });

      $("#itens-solicitacao")?.addEventListener("click", (evento) => {
        const remover = evento.target.closest("[data-remover]");
        if (!remover) return;
        estado.itensSolicitacao.splice(Number(remover.dataset.remover), 1);
        renderizarItensSolicitacao();
      });

      $("#itens-solicitacao")?.addEventListener("change", (evento) => {
        const input = evento.target.closest("[data-quantidade]");
        if (!input) return;
        const item = estado.itensSolicitacao[Number(input.dataset.quantidade)];
        const valor = Math.max(1, Math.min(Number(input.value), item.saldo));
        item.quantidade = valor;
        input.value = valor;
        renderizarItensSolicitacao();
      });

      renderizarItensSolicitacao();

      $("#solicitacao-form")?.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        if (!estado.itensSolicitacao.length) {
          toast("Adicione ao menos um material ao pedido.", "erro");
          return;
        }
        const form = evento.currentTarget;
        try {
          const requisicao = await api("/api/requisicoes", {
            body: {
              turmaDestino: form.turmaDestino.value.trim(),
              finalidade: form.finalidade.value.trim(),
              observacao: form.observacao.value.trim() || null,
              itens: estado.itensSolicitacao.map((item) => ({
                materialId: item.materialId,
                quantidade: item.quantidade,
              })),
            },
          });
          window.location.href = `solicitacao-enviada.html?protocolo=${encodeURIComponent(requisicao.protocolo)}`;
        } catch (erro) {
          toast(mensagemErro(erro), "erro");
        }
      });
    });
  }

  /* ---------------- Acompanhamento ---------------- */

  async function carregarSolicitacoes() {
    const status = $("#filtro-status")?.value || "";
    const resposta = await api(`/api/requisicoes${status ? `?status=${encodeURIComponent(status)}` : ""}`);
    estado.solicitacoes = resposta;

    const busca = ($("#filtro-busca")?.value || "").toLowerCase().trim();
    const filtradas = resposta.filter((req) => {
      if (!busca) return true;
      return req.protocolo.toLowerCase().includes(busca)
        || req.turmaDestino.toLowerCase().includes(busca)
        || req.itens.some((item) => item.nome.toLowerCase().includes(busca));
    });

    const corpo = $("#solicitacoes-corpo");
    if (corpo) {
      corpo.innerHTML = filtradas.length
        ? filtradas.map((req) => `
          <tr class="${estado.selecionada?.id === req.id ? "selected" : ""}">
            <td><a href="#detalhe" data-selecionar="${req.id}">${esc(req.protocolo)}</a></td>
            <td>${formatarData(req.criadoEm)}</td>
            <td>${pillStatus(req.status)}</td>
            <td>${esc(req.turmaDestino)}</td>
            <td><button class="btn secondary small" type="button" data-selecionar="${req.id}">Ver detalhes</button></td>
          </tr>`).join("")
        : `<tr><td colspan="5">${vazio("Nenhuma solicitação encontrada.")}</td></tr>`;
    }

    const protocoloAlvo = new URLSearchParams(window.location.search).get("protocolo");
    const alvo = filtradas.find((req) => req.protocolo === protocoloAlvo)
      || filtradas.find((req) => estado.selecionada && req.id === estado.selecionada.id)
      || filtradas[0];
    if (alvo) {
      estado.selecionada = alvo;
      renderizarDetalhe(alvo);
    } else {
      $("#detalhe").innerHTML = '<section class="panel"><div class="empty">Selecione uma solicitação.</div></section>';
      estado.selecionada = null;
    }
  }

  function renderizarDetalhe(req) {
    const container = $("#detalhe");
    if (!container) return;

    const itens = req.itens.map((item) => `
      <div class="row-between list-row">
        <div>
          <strong>${esc(item.nome)}</strong>
          <div class="muted small-text">${esc(item.codigo)} · ${esc(item.unidadeMedida)}</div>
        </div>
        <span>${item.quantidadeSolicitada}${item.quantidadeEntregue ? ` · entregue ${item.quantidadeEntregue}` : ""}</span>
      </div>`).join("");

    const distribuicao = req.distribuicao ? `
      <div class="notice">
        <strong>Entrega registrada</strong><br>
        Recebedor: ${esc(req.distribuicao.recebedorNome)} · ${esc(req.distribuicao.recebedorDocumento)}<br>
        Responsável: ${esc(req.distribuicao.entreguePor)} · ${formatarDataHora(req.distribuicao.dataHora)}
      </div>` : "";

    let acoes = "";
    if (req.status === "PENDENTE" && podeAprovar()) {
      acoes = `
        <div class="actions">
          <button class="btn" type="button" data-aprovar="${req.id}">Aprovar</button>
          <button class="btn remove" type="button" data-rejeitar="${req.id}">Rejeitar</button>
        </div>`;
    }

    let formularioEntrega = "";
    if (req.status === "APROVADA" && podeDistribuir()) {
      formularioEntrega = `
        <section class="panel stack">
          <h3>Registrar entrega</h3>
          <div class="fields">
            <label>Quem recebeu<input name="recebedorNome" required maxlength="120" placeholder="Nome do recebedor"></label>
            <label>CPF ou matrícula<input name="recebedorDocumento" required maxlength="20" placeholder="Documento do recebedor"></label>
          </div>
          <div class="stack compact">
            ${req.itens.map((item) => `
              <label class="inline row-between">
                <span>${esc(item.nome)} (solicitado: ${item.quantidadeSolicitada})</span>
                <input type="number" min="0" max="${item.quantidadeSolicitada}" value="${item.quantidadeSolicitada}" data-entrega="${item.id}" class="entrega-input">
              </label>`).join("")}
          </div>
          <label>Observação<input name="observacao" maxlength="255" placeholder="Ex.: retirada no almoxarifado"></label>
          <div><button class="btn" type="button" data-distribuir="${req.id}">Confirmar entrega</button></div>
        </section>`;
    }

    container.innerHTML = `
      <section class="panel order-detail" id="pedido-${req.id}">
        <div class="row-between">
          <h2>Pedido ${esc(req.protocolo)}</h2>
          ${pillStatus(req.status)}
        </div>
        <p>
          <strong>${esc(req.turmaDestino)}</strong><br>
          ${esc(req.finalidade)}
          ${req.observacao ? `<br><span class="muted">${esc(req.observacao)}</span>` : ""}
        </p>
        <p class="muted small-text">
          Solicitante: ${esc(req.solicitante)} · ${formatarDataHora(req.criadoEm)}
          ${req.analisadoPor ? `<br>Analisado por ${esc(req.analisadoPor)} em ${formatarDataHora(req.analisadoEm)}` : ""}
        </p>
        <h3>Materiais solicitados</h3>
        ${itens}
        ${req.motivoRejeicao ? `<div class="notice error"><strong>Motivo da rejeição:</strong> ${esc(req.motivoRejeicao)}</div>` : ""}
        ${distribuicao}
        ${acoes}
        ${formularioEntrega}
      </section>`;
  }

  async function paginaAcompanhar() {
    await carregarSolicitacoes();

    $("#filtro-busca")?.addEventListener("input", debounce(carregarSolicitacoes, 300));
    $("#filtro-status")?.addEventListener("change", carregarSolicitacoes);

    $("#solicitacoes-corpo")?.addEventListener("click", (evento) => {
      const botao = evento.target.closest("[data-selecionar]");
      if (!botao) return;
      evento.preventDefault();
      const req = estado.solicitacoes.find((item) => String(item.id) === botao.dataset.selecionar);
      if (req) {
        estado.selecionada = req;
        renderizarDetalhe(req);
        $$("#solicitacoes-corpo tr").forEach((tr) => tr.classList.remove("selected"));
        botao.closest("tr")?.classList.add("selected");
      }
    });

    $("#detalhe")?.addEventListener("click", async (evento) => {
      const aprovar = evento.target.closest("[data-aprovar]");
      const rejeitar = evento.target.closest("[data-rejeitar]");
      const distribuir = evento.target.closest("[data-distribuir]");

      if (aprovar) {
        try {
          await api(`/api/requisicoes/${aprovar.dataset.aprovar}/aprovar`, { method: "POST" });
          toast("Requisição aprovada.");
          estado.selecionada = null;
          await carregarSolicitacoes();
        } catch (erro) {
          toast(mensagemErro(erro), "erro");
        }
      }

      if (rejeitar) {
        const motivo = window.prompt("Informe o motivo da rejeição:");
        if (!motivo?.trim()) return;
        try {
          await api(`/api/requisicoes/${rejeitar.dataset.rejeitar}/rejeitar`, {
            body: { motivo: motivo.trim() },
          });
          toast("Requisição rejeitada.");
          estado.selecionada = null;
          await carregarSolicitacoes();
        } catch (erro) {
          toast(mensagemErro(erro), "erro");
        }
      }

      if (distribuir) {
        const req = estado.solicitacoes.find((item) => String(item.id) === distribuir.dataset.distribuir);
        const painel = distribuir.closest(".panel");
        const recebedorNome = painel.querySelector("[name='recebedorNome']").value.trim();
        const recebedorDocumento = painel.querySelector("[name='recebedorDocumento']").value.trim();
        const observacao = painel.querySelector("[name='observacao']").value.trim();
        if (!recebedorNome || !recebedorDocumento) {
          toast("Informe quem recebeu e o documento.", "erro");
          return;
        }
        const itens = $$("[data-entrega]", painel).map((input) => ({
          itemId: Number(input.dataset.entrega),
          quantidade: Number(input.value),
        }));
        try {
          await api(`/api/requisicoes/${req.id}/distribuir`, {
            body: { recebedorNome, recebedorDocumento, observacao: observacao || null, itens },
          });
          toast("Entrega registrada e estoque atualizado.");
          estado.selecionada = null;
          await carregarSolicitacoes();
        } catch (erro) {
          toast(mensagemErro(erro), "erro");
        }
      }
    });
  }

  /* ---------------- Relatórios ---------------- */

  function renderizarTabelaRelatorio(linhas, colunas, dados) {
    const alvo = $("#relatorio-conteudo");
    if (!alvo) return;
    if (!linhas.length) {
      alvo.innerHTML = vazio("Nenhum dado encontrado para os filtros informados.");
      return;
    }
    alvo.innerHTML = `
      <div class="table-wrap">
        <table>
          <thead><tr>${colunas.map((coluna) => `<th scope="col">${esc(coluna.titulo)}</th>`).join("")}</tr></thead>
          <tbody>
            ${linhas.map((linha) => `<tr>${colunas.map((coluna) => `<td>${coluna.render(linha)}</td>`).join("")}</tr>`).join("")}
          </tbody>
        </table>
      </div>
      <p class="muted small-text">${esc(dados)}</p>`;
  }

  async function gerarRelatorio() {
    const form = $("#relatorio-form");
    const tipo = form.tipo.value;
    const inicio = form.inicio.value;
    const fim = form.fim.value;
    const categoriaId = form.categoriaId.value;
    const parametros = new URLSearchParams();
    if (inicio) parametros.set("inicio", inicio);
    if (fim) parametros.set("fim", fim);
    if (categoriaId) parametros.set("categoriaId", categoriaId);

    const titulo = $("#relatorio-titulo");
    if (titulo) titulo.textContent = form.tipo.options[form.tipo.selectedIndex].text;

    try {
      if (tipo === "estoque" || tipo === "falta" || tipo === "abaixo-minimo") {
        const caminho = tipo === "estoque" ? "/api/relatorios/estoque" : `/api/relatorios/${tipo}`;
        const resposta = await api(`${caminho}?${parametros.toString()}`);
        const materiais = tipo === "estoque" ? resposta.materiais : resposta;
        renderizarTabelaRelatorio(materiais, [
          { titulo: "Código", render: (m) => esc(m.codigo) },
          { titulo: "Material", render: (m) => `<strong>${esc(m.nome)}</strong>` },
          { titulo: "Categoria", render: (m) => esc(m.categoria) },
          { titulo: "Saldo", render: (m) => `${m.quantidadeAtual} ${esc(m.unidadeMedida)}` },
          { titulo: "Mínimo", render: (m) => m.estoqueMinimo },
          { titulo: "Situação", render: (m) => pillSituacao(m.situacao) },
        ], `${materiais.length} materiais encontrados.`);
        return;
      }

      if (tipo === "turmas") {
        const resposta = await api(`/api/relatorios/consumo-turma?${parametros.toString()}`);
        renderizarTabelaRelatorio(resposta.itens, [
          { titulo: "Turma", render: (l) => `<strong>${esc(l.turma)}</strong>` },
          { titulo: "Requisições", render: (l) => l.requisicoes },
          { titulo: "Quantidade consumida", render: (l) => l.quantidade },
        ], `Total consumido: ${resposta.totalUnidades} unidades.`);
        return;
      }

      if (tipo === "mais-utilizados") {
        const resposta = await api(`/api/relatorios/mais-utilizados?${parametros.toString()}`);
        renderizarTabelaRelatorio(resposta.itens, [
          { titulo: "Código", render: (l) => esc(l.codigo) },
          { titulo: "Material", render: (l) => `<strong>${esc(l.nome)}</strong>` },
          { titulo: "Unidade", render: (l) => esc(l.unidadeMedida) },
          { titulo: "Quantidade consumida", render: (l) => l.quantidade },
        ], "Top 10 materiais por consumo no período.");
        return;
      }

      const caminho = tipo === "consumo" ? "/api/relatorios/consumo" : "/api/relatorios/movimentacoes";
      const resposta = await api(`${caminho}?${parametros.toString()}`);
      renderizarTabelaRelatorio(resposta.itens, [
        { titulo: "Código", render: (l) => esc(l.codigo) },
        { titulo: "Material", render: (l) => `<strong>${esc(l.nome)}</strong>` },
        { titulo: "Categoria", render: (l) => esc(l.categoria) },
        { titulo: "Entradas", render: (l) => l.entradas },
        { titulo: "Saídas", render: (l) => l.saidas },
        { titulo: "Perdas", render: (l) => l.perdas },
        { titulo: "Saldo", render: (l) => l.saldoAtual },
      ], `Entradas: ${resposta.totalEntradas} · Saídas: ${resposta.totalSaidas} · Perdas: ${resposta.totalPerdas}`);
    } catch (erro) {
      toast(mensagemErro(erro), "erro");
    }
  }

  async function paginaRelatorios() {
    await carregarBase();
    const form = $("#relatorio-form");
    if (!form) return;
    preencherCategorias(form.categoriaId);
    const hoje = new Date();
    form.inicio.value = new Date(hoje.getFullYear(), hoje.getMonth(), 1).toISOString().slice(0, 10);
    form.fim.value = hoje.toISOString().slice(0, 10);

    form.addEventListener("submit", (evento) => {
      evento.preventDefault();
      gerarRelatorio();
    });

    $("#gerar-pdf")?.addEventListener("click", () => {
      const parametros = new URLSearchParams({
        tipo: form.tipo.value,
        inicio: form.inicio.value,
        fim: form.fim.value,
      });
      if (form.categoriaId.value) parametros.set("categoriaId", form.categoriaId.value);
      window.open(`/api/relatorios/pdf?${parametros.toString()}`, "_blank");
    });

    await gerarRelatorio();
  }

  /* ---------------- Perfil ---------------- */

  function paginaUsuario() {
    const usuario = estado.usuario;
    $("#perfil-nome").textContent = usuario.nome;
    $("#perfil-avatar").textContent = iniciais(usuario.nome);
    $("#perfil-dados").innerHTML = [
      ["Nome", usuario.nome],
      ["Matrícula", usuario.matricula || "—"],
      ["E-mail", usuario.email],
      ["CPF", usuario.cpf || "—"],
      ["Cargo", usuario.cargo || "—"],
      ["Perfil", ROTULOS_PERFIL[usuario.perfil] || usuario.perfil],
      ["Escola", usuario.escola],
    ].map(([rotulo, valor]) => `<div><dt>${esc(rotulo)}</dt><dd>${esc(valor)}</dd></div>`).join("");
  }

  function paginaEditar() {
    const form = $("#perfil-form");
    const usuario = estado.usuario;
    if (!form) return;
    form.nome.value = usuario.nome;
    form.cpf.value = usuario.cpf || "";
    form.matricula.value = usuario.matricula || "";
    form.cargo.value = usuario.cargo || "";
    $("#editar-email").textContent = usuario.email;

    form.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      try {
        await api("/api/usuarios/me", {
          method: "PUT",
          body: {
            nome: form.nome.value.trim(),
            cpf: form.cpf.value.trim() || null,
            matricula: form.matricula.value.trim() || null,
            cargo: form.cargo.value.trim() || null,
          },
        });
        toast("Dados atualizados com sucesso.");
        setTimeout(() => window.location.href = "usuario.html", 600);
      } catch (erro) {
        toast(mensagemErro(erro), "erro");
      }
    });
  }

  /* ---------------- Auditoria ---------------- */

  async function carregarAuditorias() {
    const auditorias = await api("/api/auditorias");
    const corpo = $("#auditoria-corpo");
    const busca = ($("#filtro-auditoria")?.value || "").toLowerCase();
    const filtradas = auditorias.filter((item) => {
      if (!busca) return true;
      return [item.usuario, item.operacao, item.entidade, item.detalhes]
        .some((valor) => String(valor || "").toLowerCase().includes(busca));
    });
    corpo.innerHTML = filtradas.length
      ? filtradas.map((item) => `
        <tr>
          <td>${formatarDataHora(item.dataHora)}</td>
          <td>${esc(item.usuario)}</td>
          <td><span class="pill">${esc(item.operacao)}</span></td>
          <td>${esc(item.entidade)}${item.entidadeId ? ` #${item.entidadeId}` : ""}</td>
          <td>${esc(item.detalhes || "—")}</td>
        </tr>`).join("")
      : `<tr><td colspan="5">${vazio("Nenhum registro de auditoria encontrado.")}</td></tr>`;
  }

  async function paginaAuditoria() {
    await carregarAuditorias();
    $("#filtro-auditoria")?.addEventListener("input", debounce(carregarAuditorias, 250));
  }

  /* ---------------- Usuários ---------------- */

  async function carregarUsuarios() {
    const usuarios = await api("/api/usuarios");
    const corpo = $("#usuarios-corpo");
    corpo.innerHTML = usuarios.length
      ? usuarios.map((usuario) => `
        <tr>
          <td><strong>${esc(usuario.nome)}</strong><div class="muted small-text">${esc(usuario.email)}</div></td>
          <td>${esc(ROTULOS_PERFIL[usuario.perfil] || usuario.perfil)}</td>
          <td>${esc(usuario.matricula || "—")}</td>
          <td>${esc(usuario.cpf || "—")}</td>
          <td><span class="pill ${usuario.ativo ? "entregue" : "rejeitada"}">${usuario.ativo ? "Ativo" : "Inativo"}</span></td>
          <td>
            <button class="btn secondary small" type="button" data-status="${usuario.id}" data-ativo="${usuario.ativo}">
              ${usuario.ativo ? "Desativar" : "Ativar"}
            </button>
          </td>
        </tr>`).join("")
      : `<tr><td colspan="6">${vazio("Nenhum usuário cadastrado.")}</td></tr>`;
  }

  async function paginaUsuarios() {
    await carregarUsuarios();

    $("#usuario-form")?.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      const form = evento.currentTarget;
      try {
        await api("/api/usuarios", {
          body: {
            nome: form.nome.value.trim(),
            email: form.email.value.trim(),
            senha: form.senha.value,
            cpf: form.cpf.value.trim() || null,
            matricula: form.matricula.value.trim() || null,
            cargo: form.cargo.value.trim() || null,
            perfil: form.perfil.value,
          },
        });
        toast("Usuário cadastrado com sucesso.");
        form.reset();
        await carregarUsuarios();
      } catch (erro) {
        toast(mensagemErro(erro), "erro");
      }
    });

    $("#usuarios-corpo")?.addEventListener("click", async (evento) => {
      const botao = evento.target.closest("[data-status]");
      if (!botao) return;
      const novoStatus = botao.dataset.ativo !== "true";
      try {
        await api(`/api/usuarios/${botao.dataset.status}/status?ativo=${novoStatus}`, { method: "PATCH" });
        toast(novoStatus ? "Usuário ativado." : "Usuário desativado.");
        await carregarUsuarios();
      } catch (erro) {
        toast(mensagemErro(erro), "erro");
      }
    });
  }

  /* ---------------- Confirmação de solicitação ---------------- */

  async function paginaSolicitacaoEnviada() {
    const protocolo = new URLSearchParams(window.location.search).get("protocolo");
    $("#protocolo-enviado").textContent = protocolo || "—";
    try {
      const requisicoes = await api("/api/requisicoes");
      const req = requisicoes.find((item) => item.protocolo === protocolo) || requisicoes[0];
      if (req) {
        $("#protocolo-enviado").textContent = req.protocolo;
        $("#status-enviado").innerHTML = pillStatus(req.status);
        $("#detalhe-enviado").textContent = `${req.turmaDestino} · ${req.itens.length} ${req.itens.length === 1 ? "material" : "materiais"} · ${formatarDataHora(req.criadoEm)}`;
      }
    } catch {
      /* a página continua exibindo o protocolo da URL */
    }
  }

  /* ---------------- Login ---------------- */

  async function paginaLogin() {
    try {
      await api("/api/auth/me", { ignorarRedirecionamento: true });
      window.location.replace("inicio.html");
      return;
    } catch {
      /* não autenticado: permanece na tela de login */
    }

    const form = $("#login-form");
    const erro = $("#login-error");
    if (!form) return;

    form.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      const botao = form.querySelector("button[type='submit']");
      if (erro) erro.hidden = true;
      botao.disabled = true;
      botao.textContent = "Entrando...";
      try {
        await api("/api/auth/login", {
          body: {
            email: form.email.value.trim(),
            password: form.password.value,
          },
          ignorarRedirecionamento: true,
        });
        window.location.href = "inicio.html";
      } catch (falha) {
        const mensagem = mensagemErro(falha);
        if (erro) {
          erro.textContent = mensagem;
          erro.hidden = false;
        }
        toast(mensagem, "erro");
      } finally {
        botao.disabled = false;
        botao.textContent = "Entrar";
      }
    });
  }

  /* ---------------- Utilitários ---------------- */

  function debounce(fn, atraso) {
    let timer;
    return (...args) => {
      clearTimeout(timer);
      timer = setTimeout(() => fn(...args), atraso);
    };
  }

  const paginas = {
    "inicio.html": paginaInicio,
    "catalogo.html": paginaCatalogo,
    "estoque.html": paginaEstoque,
    "solicitacao.html": paginaSolicitacao,
    "solicitacao-enviada.html": paginaSolicitacaoEnviada,
    "acompanhar.html": paginaAcompanhar,
    "relatorios.html": paginaRelatorios,
    "usuario.html": paginaUsuario,
    "editar.html": paginaEditar,
    "auditoria.html": paginaAuditoria,
    "usuarios.html": paginaUsuarios,
  };

  async function iniciar() {
    const pagina = paginaAtual();

    if (pagina === "index.html" || pagina === "") {
      return paginaLogin();
    }

    if (pagina === "recuperar.html") {
      return;
    }

    if (pagina === "sobre.html") {
      try {
        estado.usuario = await api("/api/auth/me", { ignorarRedirecionamento: true });
        configurarShell();
      } catch {
        /* página pública */
      }
      return;
    }

    try {
      estado.usuario = await api("/api/auth/me");
    } catch (erro) {
      if (erro.status === 401) {
        window.location.replace("index.html");
        return;
      }
      toast(mensagemErro(erro), "erro");
      return;
    }

    configurarShell();
    const executar = paginas[pagina];
    if (!executar) return;
    try {
      await executar();
    } catch (erro) {
      console.error(erro);
      toast(mensagemErro(erro), "erro");
    }
  }

  document.addEventListener("DOMContentLoaded", iniciar);
})();
